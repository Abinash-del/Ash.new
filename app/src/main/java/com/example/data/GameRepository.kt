package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing cloud save data.")
    }

    private fun verifyOwner(expectedUserId: String): String {
        val uid = requireUserId()
        check(uid == expectedUserId) { "Signed-in account changed; refusing cross-user operation." }
        return uid
    }

    // ---------------- Real-time Observers ----------------

    fun observeProfile(userId: String): Flow<TrainerProfile?> = flow {
        val uid = verifyOwner(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            TrainerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.GET, path, uid)
                }
        )
    }

    fun observeCreatures(userId: String): Flow<List<CaughtCreature>> = flow {
        val uid = verifyOwner(userId)
        val path = "users/$uid/creatures"
        emitAll(
            db.collection("users").document(uid).collection("creatures")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CaughtCreature::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareByDescending<CaughtCreature> { it.inTeam }.thenByDescending { it.level })
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observePokedex(userId: String): Flow<List<PokedexEntry>> = flow {
        val uid = verifyOwner(userId)
        val path = "users/$uid/pokedex"
        emitAll(
            db.collection("users").document(uid).collection("pokedex")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PokedexEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.speciesId }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeQuests(userId: String): Flow<List<QuestProgress>> = flow {
        val uid = verifyOwner(userId)
        val path = "users/$uid/quests"
        emitAll(
            db.collection("users").document(uid).collection("quests")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        QuestProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("visibility", "PUBLIC")
                .orderBy("trainerLevel", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, uid)
                }
        )
    }

    private fun rethrowOrLog(error: Throwable, op: OperationType, path: String, uid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    // ---------------- Profile Mutations ----------------

    suspend fun createInitialProfile(
        userId: String,
        displayName: String,
        starterSpecies: PokemonSpecies,
        starterDocId: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = verifyOwner(userId)
            val safeName = displayName.trim().ifBlank { "Ranger" }.take(32)
            val profilePayload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "trainerLevel" to 1L,
                "xp" to 0L,
                "coins" to 500L,
                "starterId" to starterSpecies.id.toLong(),
                "pokeBalls" to 24L,
                "greatBalls" to 8L,
                "ultraBalls" to 3L,
                "masterBalls" to 1L,
                "hairStyle" to 0L,
                "outfitColor" to 0L,
                "capColor" to 0L,
                "throwStyle" to 0L,
                "activePartnerId" to starterDocId,
                "megaIslandUnlocked" to false,
                "battleWins" to 0L,
                "duelWins" to 0L,
                "totalCatches" to 1L,
                "totalShinies" to 0L,
                "megaStones" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).set(profilePayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(userId: String, fields: Map<String, Any>): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = verifyOwner(userId)
            val clean = fields.toMutableMap().apply {
                remove("id")
                remove("userId")
                remove("createdAt")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(clean).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---------------- Creature Mutations ----------------

    suspend fun addCreature(
        userId: String,
        docId: String,
        species: PokemonSpecies,
        level: Int,
        shiny: Boolean,
        inTeam: Boolean,
        biomeCaught: String
    ): Result<String> {
        val path = "users/$userId/creatures/$docId"
        return try {
            val uid = verifyOwner(userId)
            val scale = 1f + (level - 1) * 0.06f
            val shinyBonus = if (shiny) 1.08f else 1f
            val payload = mapOf(
                "userId" to uid,
                "speciesId" to species.id.toLong(),
                "nickname" to species.name.take(30),
                "level" to level.coerceIn(1, 100).toLong(),
                "xp" to 0L,
                "friendship" to 70L,
                "shiny" to shiny,
                "inTeam" to inTeam,
                "megaUnlocked" to false,
                "maxHp" to (species.baseHp * scale * shinyBonus).toLong().coerceIn(1L, 9999L),
                "attackStat" to (species.baseAttack * scale * shinyBonus).toLong().coerceIn(1L, 999L),
                "defenseStat" to (species.baseDefense * scale * shinyBonus).toLong().coerceIn(1L, 999L),
                "speedStat" to (species.baseSpeed * scale * shinyBonus).toLong().coerceIn(1L, 999L),
                "wins" to 0L,
                "biomeCaught" to biomeCaught.take(40).ifBlank { "Viridian Forest" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("creatures").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCreatureFields(
        userId: String,
        creatureId: String,
        fields: Map<String, Any>
    ): Result<Unit> {
        val path = "users/$userId/creatures/$creatureId"
        return try {
            val uid = verifyOwner(userId)
            require(creatureId.isNotBlank()) { "Creature ID required" }
            val clean = fields.toMutableMap().apply {
                remove("id")
                remove("userId")
                remove("shiny")
                remove("biomeCaught")
                remove("createdAt")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).collection("creatures").document(creatureId)
                .update(clean).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---------------- Pokedex Mutations ----------------

    suspend fun upsertPokedex(
        userId: String,
        speciesId: Int,
        existing: PokedexEntry?,
        seen: Boolean,
        caught: Boolean,
        shinySeen: Boolean,
        shinyCaught: Boolean,
        megaSeen: Boolean,
        incrementCatch: Boolean
    ): Result<Unit> {
        val docId = speciesId.toString()
        val path = "users/$userId/pokedex/$docId"
        return try {
            val uid = verifyOwner(userId)
            val docRef = db.collection("users").document(uid).collection("pokedex").document(docId)
            if (existing == null) {
                val payload = mapOf(
                    "userId" to uid,
                    "speciesId" to speciesId.toLong(),
                    "seen" to (seen || caught),
                    "caught" to caught,
                    "shinySeen" to (shinySeen || shinyCaught),
                    "shinyCaught" to shinyCaught,
                    "megaSeen" to megaSeen,
                    "catchCount" to if (incrementCatch) 1L else 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updateMap = mapOf(
                    "seen" to (existing.seen || seen || caught),
                    "caught" to (existing.caught || caught),
                    "shinySeen" to (existing.shinySeen || shinySeen || shinyCaught),
                    "shinyCaught" to (existing.shinyCaught || shinyCaught),
                    "megaSeen" to (existing.megaSeen || megaSeen),
                    "catchCount" to (existing.catchCount + if (incrementCatch) 1L else 0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---------------- Quest Mutations ----------------

    suspend fun upsertQuest(
        userId: String,
        questDef: QuestDef,
        existing: QuestProgress?,
        newProgress: Int,
        claimed: Boolean? = null
    ): Result<Unit> {
        val path = "users/$userId/quests/${questDef.key}"
        return try {
            val uid = verifyOwner(userId)
            val clamped = newProgress.coerceIn(0, questDef.target)
            val completed = clamped >= questDef.target
            val docRef = db.collection("users").document(uid).collection("quests").document(questDef.key)
            if (existing == null) {
                val payload = mapOf(
                    "userId" to uid,
                    "questKey" to questDef.key,
                    "progress" to clamped.toLong(),
                    "target" to questDef.target.toLong(),
                    "completed" to completed,
                    "claimed" to (claimed ?: false),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "progress" to clamped.toLong(),
                    "target" to questDef.target.toLong(),
                    "completed" to (existing.completed || completed),
                    "claimed" to (claimed ?: existing.claimed),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---------------- Leaderboard Sync ----------------

    suspend fun syncLeaderboard(
        userId: String,
        trainerName: String,
        trainerLevel: Int,
        battleWins: Int,
        duelWins: Int,
        pokedexCount: Int,
        shinyCount: Int,
        isUpdate: Boolean
    ): Result<Unit> {
        val path = "leaderboard/$userId"
        return try {
            val uid = verifyOwner(userId)
            val payload = mapOf(
                "userId" to uid,
                "visibility" to "PUBLIC",
                "trainerName" to trainerName.trim().ifBlank { "Ranger" }.take(32),
                "trainerLevel" to trainerLevel.coerceIn(1, 50).toLong(),
                "battleWins" to battleWins.coerceIn(0, 100000).toLong(),
                "duelWins" to duelWins.coerceIn(0, 100000).toLong(),
                "pokedexCount" to pokedexCount.coerceIn(0, 1025).toLong(),
                "shinyCount" to shinyCount.coerceIn(0, 10000).toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val docRef = db.collection("leaderboard").document(uid)
            if (isUpdate) {
                docRef.set(payload).await()
            } else {
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---------------- Live Cloud Trading Board ----------------

    fun observeTradeListings(): Flow<List<TradeListing>> = flow {
        val uid = requireUserId()
        val path = "tradeListings"
        emitAll(
            db.collection("tradeListings")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TradeListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, uid)
                }
        )
    }

    suspend fun createTradeListing(
        tradeId: String,
        sellerName: String,
        creature: CaughtCreature,
        wantedType: PokemonType
    ): Result<Unit> {
        val path = "tradeListings/$tradeId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "sellerUid" to uid,
                "sellerName" to sellerName.trim().ifBlank { "Ranger" }.take(32),
                "offeredSpeciesId" to creature.speciesId.coerceIn(1L, 1025L),
                "offeredLevel" to creature.level.coerceIn(1L, 100L),
                "offeredShiny" to creature.shiny,
                "wantedType" to wantedType.name,
                "status" to "OPEN",
                "buyerUid" to "",
                "buyerName" to "",
                "buyerSpeciesId" to 0L,
                "buyerLevel" to 0L,
                "buyerShiny" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("tradeListings").document(tradeId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptTradeListing(
        tradeId: String,
        buyerName: String,
        offerCreature: CaughtCreature
    ): Result<Unit> {
        val path = "tradeListings/$tradeId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "status" to "ACCEPTED",
                "buyerUid" to uid,
                "buyerName" to buyerName.trim().ifBlank { "Ranger" }.take(32),
                "buyerSpeciesId" to offerCreature.speciesId.coerceIn(1L, 1025L),
                "buyerLevel" to offerCreature.level.coerceIn(1L, 100L),
                "buyerShiny" to offerCreature.shiny,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("tradeListings").document(tradeId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTradeStatus(tradeId: String, newStatus: String): Result<Unit> {
        val path = "tradeListings/$tradeId"
        return try {
            requireUserId()
            db.collection("tradeListings").document(tradeId)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCreature(userId: String, creatureId: String): Result<Unit> {
        val path = "users/$userId/creatures/$creatureId"
        return try {
            val uid = verifyOwner(userId)
            db.collection("users").document(uid).collection("creatures").document(creatureId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---------------- Co-Op Island Presence ----------------

    fun observeCoopPresence(): Flow<List<CoopPresence>> = flow {
        val uid = requireUserId()
        val path = "coopPresence"
        emitAll(
            db.collection("coopPresence")
                .whereEqualTo("visibility", "PUBLIC")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CoopPresence::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, uid)
                }
        )
    }

    suspend fun syncCoopPresence(
        userId: String,
        trainerName: String,
        trainerLevel: Int,
        biome: Biome,
        weather: Weather,
        eventClears: Int
    ): Result<Unit> {
        val path = "coopPresence/$userId"
        return try {
            val uid = verifyOwner(userId)
            val payload = mapOf(
                "userId" to uid,
                "visibility" to "PUBLIC",
                "trainerName" to trainerName.trim().ifBlank { "Ranger" }.take(32),
                "trainerLevel" to trainerLevel.coerceIn(1, 50).toLong(),
                "currentBiomeId" to biome.id,
                "currentWeather" to weather.name,
                "eventClears" to eventClears.coerceIn(0, 100000).toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("coopPresence").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}

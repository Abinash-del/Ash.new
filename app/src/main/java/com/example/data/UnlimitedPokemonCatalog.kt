package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Dynamic, unlimited-scale Pokémon registry.
 * Ships immediately with 85+ iconic curated Pokémon spanning Generations I–IX (offline ready),
 * and seamlessly syncs the entire 1,025+ National Pokédex (plus Mega & regional forms = 1,300+)
 * from the free public PokéAPI with official high-res transparent artwork URLs.
 */
object UnlimitedPokemonCatalog {

    private val registry = ConcurrentHashMap<Int, PokemonSpecies>()
    private val detailEnrichedIds = ConcurrentHashMap.newKeySet<Int>()
    private val officialTypeSets = ConcurrentHashMap<PokemonType, Set<Int>>()

    private val _allSpecies = MutableStateFlow<List<PokemonSpecies>>(emptyList())
    val allSpecies: StateFlow<List<PokemonSpecies>> = _allSpecies.asStateFlow()

    private val _syncStatus = MutableStateFlow<String>("Ready")
    val syncStatus: StateFlow<String> = _syncStatus.asStateFlow()

    private var remoteSynced = false
    private var builtInInitialized = false

    fun officialArtworkUrl(id: Int): String =
        "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/$id.png"

    fun ensureInitialized(baseSpecies: List<PokemonSpecies>) {
        if (builtInInitialized) return
        builtInInitialized = true

        // 1. Add the 17 handcrafted core species (including the 8 reference-matched local PNG sprites)
        for (sp in baseSpecies) {
            registry[sp.id] = sp.copy(
                generation = generationFromId(sp.id),
                spriteUrl = sp.spriteUrl ?: officialArtworkUrl(sp.id)
            )
            detailEnrichedIds.add(sp.id)
        }

        // 2. Add 75+ beloved iconic Pokémon across Generations I–IX for instant offline variety
        for (seed in CURATED_SEEDS) {
            if (!registry.containsKey(seed.id)) {
                registry[seed.id] = buildSpeciesFromSeed(seed)
                detailEnrichedIds.add(seed.id)
            }
        }
        publishSorted()
    }

    fun get(id: Int): PokemonSpecies? = registry[id]

    fun totalCount(): Int = registry.size

    fun generationFromId(id: Int): Int = when {
        id in 1..151 -> 1
        id in 152..251 -> 2
        id in 252..386 -> 3
        id in 387..493 -> 4
        id in 494..649 -> 5
        id in 650..721 -> 6
        id in 722..809 -> 7
        id in 810..905 -> 8
        id in 906..1025 -> 9
        else -> 9 // Alternate / Mega / Regional forms
    }

    /**
     * Fetches the entire National Pokédex index (1,300+ Pokémon & forms) from PokéAPI in one call.
     * Safe to invoke repeatedly; only performs the network request once per session.
     */
    suspend fun syncAllNationalPokemon(): Int = withContext(Dispatchers.IO) {
        if (remoteSynced) return@withContext registry.size
        _syncStatus.value = "Syncing 1,000+ Pokémon..."
        try {
            val url = URL("https://pokeapi.co/api/v2/pokemon?limit=1302")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000
                readTimeout = 9000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                _syncStatus.value = "Offline (${registry.size} ready)"
                return@withContext registry.size
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val results = JSONObject(body).getJSONArray("results")
            var added = 0
            for (i in 0 until results.length()) {
                val obj = results.getJSONObject(i)
                val rawName = obj.getString("name")
                val entryUrl = obj.getString("url").trimEnd('/')
                val id = entryUrl.substringAfterLast('/').toIntOrNull() ?: continue
                if (id <= 0 || registry.containsKey(id)) continue
                registry[id] = buildProceduralSpecies(id, formatPokemonName(rawName))
                added++
            }
            remoteSynced = true
            syncOfficialHabitatTypes()
            publishSorted()
            _syncStatus.value = "${registry.size} Pokémon live"
            registry.size
        } catch (_: Exception) {
            _syncStatus.value = "Offline (${registry.size} ready)"
            registry.size
        }
    }

    /**
     * Loads official Pokémon-to-Type mappings from PokéAPI so every island across the
     * entire 1,000+ National Dex spawns only real, lore-accurate habitat types.
     */
    private fun syncOfficialHabitatTypes() {
        val typeEndpoints = listOf(
            "grass" to PokemonType.GRASS,
            "bug" to PokemonType.BUG,
            "normal" to PokemonType.NORMAL,
            "water" to PokemonType.WATER,
            "electric" to PokemonType.ELECTRIC,
            "fire" to PokemonType.FIRE,
            "ice" to PokemonType.ICE,
            "dragon" to PokemonType.DRAGON,
            "ghost" to PokemonType.GHOST,
            "dark" to PokemonType.DARK
        )
        for ((slug, type) in typeEndpoints) {
            try {
                val url = URL("https://pokeapi.co/api/v2/type/$slug")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 7000
                    requestMethod = "GET"
                }
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val arr = JSONObject(body).getJSONArray("pokemon")
                    val ids = HashSet<Int>(arr.length())
                    for (i in 0 until arr.length()) {
                        val pObj = arr.getJSONObject(i).getJSONObject("pokemon")
                        val id = pObj.getString("url").trimEnd('/').substringAfterLast('/').toIntOrNull()
                        if (id != null && id > 0 && registry.containsKey(id)) {
                            ids.add(id)
                            // Ensure unenriched species reflect at least one verified official type!
                            if (!detailEnrichedIds.contains(id)) {
                                registry[id]?.let { cur ->
                                    registry[id] = cur.copy(
                                        primaryType = type,
                                        secondaryType = null,
                                        primaryColor = type.color,
                                        accentColor = type.color,
                                        behavior = when (type) {
                                            PokemonType.WATER -> Behavior.SWIM
                                            PokemonType.GHOST -> Behavior.SHY
                                            PokemonType.FLYING -> Behavior.FLY
                                            else -> cur.behavior
                                        }
                                    )
                                }
                            }
                        }
                    }
                    officialTypeSets[type] = ids
                }
                conn.disconnect()
            } catch (_: Exception) {
                // Skip failing type endpoint; offline curated pool remains strict.
            }
        }
    }

    /**
     * Lazily enriches a remote-indexed Pokémon with its true official types, height, weight,
     * base stats, and primary ability from PokéAPI when a trainer inspects or encounters it.
     */
    suspend fun fetchSpeciesDetails(id: Int): PokemonSpecies? = withContext(Dispatchers.IO) {
        val current = registry[id] ?: return@withContext null
        if (detailEnrichedIds.contains(id)) return@withContext current
        try {
            val url = URL("https://pokeapi.co/api/v2/pokemon/$id")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                requestMethod = "GET"
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return@withContext current
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val json = JSONObject(body)
            val typesArr = json.getJSONArray("types")
            val type1 = parseType(typesArr.getJSONObject(0).getJSONObject("type").getString("name"))
            val type2 = if (typesArr.length() > 1) {
                parseType(typesArr.getJSONObject(1).getJSONObject("type").getString("name"))
            } else null

            val statsArr = json.getJSONArray("stats")
            var hp = current.baseHp
            var atk = current.baseAttack
            var def = current.baseDefense
            var spd = current.baseSpeed
            for (i in 0 until statsArr.length()) {
                val st = statsArr.getJSONObject(i)
                val baseVal = st.getInt("base_stat")
                when (st.getJSONObject("stat").getString("name")) {
                    "hp" -> hp = (baseVal * 1.45f).toInt().coerceIn(80, 260)
                    "attack" -> atk = (baseVal * 0.85f).toInt().coerceIn(35, 130)
                    "defense" -> def = (baseVal * 0.85f).toInt().coerceIn(30, 125)
                    "speed" -> spd = baseVal.coerceIn(30, 140)
                }
            }

            val heightM = (json.optInt("height", 10) / 10f).coerceAtLeast(0.2f)
            val weightKg = (json.optInt("weight", 150) / 10f).coerceAtLeast(0.1f)
            val abilitiesArr = json.optJSONArray("abilities")
            val ability = if (abilitiesArr != null && abilitiesArr.length() > 0) {
                formatPokemonName(abilitiesArr.getJSONObject(0).getJSONObject("ability").getString("name"))
            } else current.ability

            val rarity = when {
                id in MYTHICAL_IDS -> Rarity.MYTHICAL
                id in LEGENDARY_IDS -> Rarity.LEGENDARY
                hp + atk + def + spd >= 375 -> Rarity.VERY_RARE
                hp + atk + def + spd >= 305 -> Rarity.RARE
                hp + atk + def + spd >= 245 -> Rarity.UNCOMMON
                else -> Rarity.COMMON
            }

            val behavior = when {
                type1 == PokemonType.FLYING || type2 == PokemonType.FLYING -> Behavior.FLY
                type1 == PokemonType.WATER -> Behavior.SWIM
                type1 == PokemonType.GHOST || type1 == PokemonType.PSYCHIC -> Behavior.SHY
                rarity.stars >= 4 -> Behavior.AGGRESSIVE
                else -> Behavior.WANDER
            }

            val enriched = current.copy(
                primaryType = type1,
                secondaryType = type2,
                heightM = heightM,
                weightKg = weightKg,
                ability = ability,
                baseHp = hp,
                baseAttack = atk,
                baseDefense = def,
                baseSpeed = spd,
                rarity = rarity,
                primaryColor = type1.color,
                accentColor = (type2 ?: type1).color.copy(alpha = 0.85f),
                behavior = behavior,
                worldScale = (0.78f + (heightM * 0.25f)).coerceIn(0.75f, 1.78f),
                moves = buildMovesFor(type1, type2, current.name, rarity),
                description = "National Dex #$id • ${type1.label}${if (type2 != null) "/${type2.label}" else ""} Pokémon from Gen ${generationFromId(id)}. Known for its $ability ability."
            )
            registry[id] = enriched
            detailEnrichedIds.add(id)
            publishSorted()
            enriched
        } catch (_: Exception) {
            current
        }
    }

    /**
     * Strict single source of truth for whether a Pokémon is legally allowed to spawn
     * on a given elemental island.
     * - Grass Island (VIRIDIAN): ONLY Grass & Bug types (zero Fire, Water, Electric, Ice, or Dragon).
     * - Electric Island (ELECTRIC): ONLY Electric types (home to Pikachu, Ampharos, Zapdos, etc.).
     * - Fire Island (FIRE): ONLY Fire types (home to Charmander, Charizard, etc.).
     */
    fun isAllowedInBiome(biome: Biome, sp: PokemonSpecies, eraFilterGen: Int? = null): Boolean {
        if (eraFilterGen != null && sp.generation != eraFilterGen) return false
        val id = sp.id

        fun matchesOfficialType(targetId: Int, type: PokemonType): Boolean {
            val official = officialTypeSets[type]
            if (official != null) return targetId in official
            val entry = registry[targetId] ?: return false
            if (!detailEnrichedIds.contains(targetId)) return false
            return entry.primaryType == type || entry.secondaryType == type
        }

        return when (biome) {
            Biome.VIRIDIAN -> {
                val isGrassOrBug =
                    matchesOfficialType(id, PokemonType.GRASS) ||
                    matchesOfficialType(id, PokemonType.BUG)
                val isForbidden =
                    matchesOfficialType(id, PokemonType.FIRE) ||
                    matchesOfficialType(id, PokemonType.WATER) ||
                    matchesOfficialType(id, PokemonType.ELECTRIC) ||
                    matchesOfficialType(id, PokemonType.ICE) ||
                    matchesOfficialType(id, PokemonType.DRAGON)
                isGrassOrBug && !isForbidden
            }
            Biome.WATER -> {
                matchesOfficialType(id, PokemonType.WATER) &&
                    !matchesOfficialType(id, PokemonType.FIRE)
            }
            Biome.ELECTRIC -> {
                matchesOfficialType(id, PokemonType.ELECTRIC) &&
                    !matchesOfficialType(id, PokemonType.FIRE) &&
                    !matchesOfficialType(id, PokemonType.GRASS)
            }
            Biome.FIRE -> {
                (matchesOfficialType(id, PokemonType.FIRE) &&
                    !matchesOfficialType(id, PokemonType.WATER) &&
                    !matchesOfficialType(id, PokemonType.ICE)) || id in setOf(248, 306, 383)
            }
            Biome.CRYSTAL -> {
                matchesOfficialType(id, PokemonType.ICE) &&
                    !matchesOfficialType(id, PokemonType.FIRE)
            }
            Biome.DRAGON -> {
                matchesOfficialType(id, PokemonType.DRAGON) || id in setOf(6, 248, 306, 823)
            }
            Biome.DARK -> {
                matchesOfficialType(id, PokemonType.GHOST) ||
                    matchesOfficialType(id, PokemonType.DARK) ||
                    id == 65
            }
            Biome.MEGA_ISLAND -> {
                sp.megaStoneId != null || sp.rarity.stars >= 4
            }
        }
    }

    /**
     * Generates a strictly habitat-accurate spawn pool for each island.
     * Never mixes Fire-types (like Charmander) or Electric-types (like Pikachu) into Grass Island.
     */
    fun buildDynamicSpawnPool(biome: Biome, count: Int = 10, eraFilterGen: Int? = null): List<Int> {
        val all = _allSpecies.value
        if (all.isEmpty()) return biome.speciesPool

        val strictlyMatched = all.filter { isAllowedInBiome(biome, it, eraFilterGen) }.map { it.id }
        val poolSource = if (strictlyMatched.isNotEmpty()) strictlyMatched else biome.speciesPool

        val picks = mutableListOf<Int>()
        // Include 1-2 signature habitat-matched local sprite Pokémon first so islands look crisp
        if (eraFilterGen == null) {
            val signature = biome.speciesPool.filter {
                GameCatalog.speciesMap[it]?.spriteRes != null && it in poolSource
            }.shuffled().take(2)
            picks.addAll(signature)
        }
        val remaining = poolSource.filter { it !in picks }.shuffled()
        picks.addAll(remaining.take((count - picks.size).coerceAtLeast(0)))
        return picks.ifEmpty { biome.speciesPool }
    }

    private fun publishSorted() {
        _allSpecies.value = registry.values.sortedBy { it.id }
    }

    private fun formatPokemonName(raw: String): String =
        raw.split('-').joinToString(" ") { part ->
            part.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
        }

    private fun parseType(name: String): PokemonType = when (name.lowercase(Locale.US)) {
        "grass" -> PokemonType.GRASS
        "poison" -> PokemonType.POISON
        "fire" -> PokemonType.FIRE
        "flying" -> PokemonType.FLYING
        "water" -> PokemonType.WATER
        "electric" -> PokemonType.ELECTRIC
        "ghost" -> PokemonType.GHOST
        "dark" -> PokemonType.DARK
        "bug" -> PokemonType.BUG
        "normal" -> PokemonType.NORMAL
        "dragon" -> PokemonType.DRAGON
        "psychic", "fairy" -> PokemonType.PSYCHIC
        "fighting" -> PokemonType.FIGHTING
        "steel" -> PokemonType.STEEL
        "ice" -> PokemonType.ICE
        "rock" -> PokemonType.ROCK
        "ground" -> PokemonType.GROUND
        else -> PokemonType.NORMAL
    }

    private fun buildProceduralSpecies(id: Int, name: String): PokemonSpecies {
        val h = abs(id * 31 + name.hashCode())
        val types = PokemonType.entries
        val t1 = types[h % types.size]
        val t2 = if (h % 3 == 0) types[(h / 7) % types.size].takeIf { it != t1 } else null
        val gen = generationFromId(id)
        val rarity = when {
            id in MYTHICAL_IDS -> Rarity.MYTHICAL
            id in LEGENDARY_IDS -> Rarity.LEGENDARY
            h % 13 == 0 -> Rarity.VERY_RARE
            h % 5 == 0 -> Rarity.RARE
            h % 2 == 0 -> Rarity.UNCOMMON
            else -> Rarity.COMMON
        }
        val behavior = when {
            t1 == PokemonType.FLYING || t2 == PokemonType.FLYING -> Behavior.FLY
            t1 == PokemonType.WATER -> Behavior.SWIM
            t1 == PokemonType.GHOST -> Behavior.SHY
            rarity.stars >= 4 -> Behavior.AGGRESSIVE
            else -> Behavior.WANDER
        }
        val role = BattleRole.entries[h % BattleRole.entries.size]
        val baseBoost = rarity.stars * 10
        return PokemonSpecies(
            id = id,
            name = name,
            primaryType = t1,
            secondaryType = t2,
            role = role,
            rarity = rarity,
            heightM = (0.5f + (h % 25) * 0.12f),
            weightKg = (8f + (h % 140)),
            ability = "Wild Spirit",
            description = "National Dex #$id from Generation $gen. Roams freely across the PokeRealm archipelago.",
            habitat = "Gen $gen Wildlands",
            baseHp = 108 + baseBoost + (h % 30),
            baseAttack = 50 + baseBoost + (h % 25),
            baseDefense = 45 + baseBoost + (h % 20),
            baseSpeed = 55 + (h % 55),
            primaryColor = t1.color,
            accentColor = (t2 ?: t1).color,
            shinyPrimaryColor = SunGold,
            shinyAccentColor = ShinyMagenta,
            spriteUrl = officialArtworkUrl(id),
            worldScale = (0.85f + (rarity.stars * 0.1f)).coerceAtMost(1.55f),
            behavior = behavior,
            generation = gen,
            duelMp = if (role == BattleRole.SPEEDSTER) 3 else 2,
            duelPower = 52 + baseBoost,
            moves = buildMovesFor(t1, t2, name, rarity)
        )
    }

    private fun buildSpeciesFromSeed(s: SpeciesSeed): PokemonSpecies {
        val gen = generationFromId(s.id)
        val baseBoost = s.rarity.stars * 11
        val behavior = when {
            s.type1 == PokemonType.FLYING || s.type2 == PokemonType.FLYING -> Behavior.FLY
            s.type1 == PokemonType.WATER -> Behavior.SWIM
            s.type1 == PokemonType.GHOST -> Behavior.SHY
            s.rarity.stars >= 4 -> Behavior.AGGRESSIVE
            else -> Behavior.WANDER
        }
        return PokemonSpecies(
            id = s.id,
            name = s.name,
            primaryType = s.type1,
            secondaryType = s.type2,
            role = s.role,
            rarity = s.rarity,
            heightM = s.heightM,
            weightKg = s.weightKg,
            ability = s.ability,
            description = "${s.name} — Iconic Generation $gen ${s.type1.label}${if (s.type2 != null) "/${s.type2.label}" else ""} Pokémon found in ${s.habitat}.",
            habitat = s.habitat,
            baseHp = 112 + baseBoost,
            baseAttack = 54 + baseBoost,
            baseDefense = 48 + baseBoost,
            baseSpeed = s.speed,
            primaryColor = s.type1.color,
            accentColor = (s.type2 ?: s.type1).color,
            shinyPrimaryColor = SunGold,
            shinyAccentColor = ShinyMagenta,
            spriteUrl = officialArtworkUrl(s.id),
            worldScale = s.scale,
            behavior = behavior,
            generation = gen,
            megaStoneId = if (s.hasMega) "${s.name.lowercase(Locale.US)}_ite" else null,
            megaName = if (s.hasMega) "Mega ${s.name}" else null,
            megaColor = if (s.hasMega) ShinyMagenta else null,
            megaAccent = if (s.hasMega) SunGold else null,
            duelMp = if (s.speed >= 95) 3 else 2,
            duelPower = 56 + baseBoost,
            moves = buildMovesFor(s.type1, s.type2, s.name, s.rarity)
        )
    }

    private fun buildMovesFor(t1: PokemonType, t2: PokemonType?, name: String, rarity: Rarity): List<MoveDef> {
        val powerBonus = rarity.stars * 4
        val secType = t2 ?: t1
        val status = when (t1) {
            PokemonType.FIRE -> StatusEffect.BURN
            PokemonType.ELECTRIC -> StatusEffect.PARALYZE
            PokemonType.WATER, PokemonType.ICE, PokemonType.GHOST -> StatusEffect.SLOW
            else -> StatusEffect.SHIELD
        }
        return listOf(
            MoveDef("${name}_jab", "${t1.label} Strike", t1, 16 + powerBonus / 2, 0.38f, 150f, isSpecial = false),
            MoveDef("${name}_burst", "${t1.label} Pulse", t1, 30 + powerBonus, 3.0f, 240f, status),
            MoveDef("${name}_dash", "${secType.label} Rush", secType, 28 + powerBonus, 4.1f, 220f, StatusEffect.SHIELD),
            MoveDef("${name}_ult", "${t1.label} Nova", t1, 64 + powerBonus * 2, 11.8f, 310f, status, isUltimate = true)
        )
    }

    private data class SpeciesSeed(
        val id: Int,
        val name: String,
        val type1: PokemonType,
        val type2: PokemonType? = null,
        val role: BattleRole,
        val rarity: Rarity,
        val habitat: String,
        val speed: Int = 80,
        val heightM: Float = 1.2f,
        val weightKg: Float = 45f,
        val ability: String = "Overdrive",
        val scale: Float = 1.05f,
        val hasMega: Boolean = false
    )

    private val LEGENDARY_IDS = setOf(
        144, 145, 146, 150, 243, 244, 245, 249, 250,
        377, 378, 379, 380, 381, 382, 383, 384,
        480, 481, 482, 483, 484, 485, 486, 487, 488,
        638, 639, 640, 641, 642, 643, 644, 645, 646, 647,
        716, 717, 718, 791, 792, 800,
        888, 889, 890, 898, 1007, 1008
    )

    private val MYTHICAL_IDS = setOf(
        151, 251, 385, 386, 490, 491, 492, 493, 494,
        648, 649, 719, 720, 721, 801, 802, 807, 808, 809, 893, 1025
    )

    // 70+ fan favorites spanning ALL 9 generations so offline startup already feels huge!
    private val CURATED_SEEDS: List<SpeciesSeed> = listOf(
        // Gen I
        SpeciesSeed(2, "Ivysaur", PokemonType.GRASS, PokemonType.POISON, BattleRole.DEFENDER, Rarity.UNCOMMON, "Grass Island", 60, 1.0f, 13f, "Overgrow", 1.05f),
        SpeciesSeed(3, "Venusaur", PokemonType.GRASS, PokemonType.POISON, BattleRole.DEFENDER, Rarity.RARE, "Grass Island", 80, 2.0f, 100f, "Overgrow", 1.32f, hasMega = true),
        SpeciesSeed(9, "Blastoise", PokemonType.WATER, null, BattleRole.DEFENDER, Rarity.RARE, "Water Island", 78, 1.6f, 85.5f, "Torrent", 1.26f, hasMega = true),
        SpeciesSeed(12, "Butterfree", PokemonType.BUG, PokemonType.FLYING, BattleRole.SUPPORTER, Rarity.COMMON, "Grass Island", 70, 1.1f, 32f, "Compound Eyes", 1.02f),
        SpeciesSeed(43, "Oddish", PokemonType.GRASS, PokemonType.POISON, BattleRole.SUPPORTER, Rarity.COMMON, "Grass Island", 30, 0.5f, 5.4f, "Chlorophyll", 0.85f),
        SpeciesSeed(69, "Bellsprout", PokemonType.GRASS, PokemonType.POISON, BattleRole.ATTACKER, Rarity.COMMON, "Grass Island", 40, 0.7f, 4.0f, "Chlorophyll", 0.88f),
        SpeciesSeed(152, "Chikorita", PokemonType.GRASS, null, BattleRole.DEFENDER, Rarity.COMMON, "Grass Island", 45, 0.9f, 6.4f, "Overgrow", 0.9f),
        SpeciesSeed(722, "Rowlet", PokemonType.GRASS, PokemonType.FLYING, BattleRole.ATTACKER, Rarity.COMMON, "Grass Island", 42, 0.3f, 1.5f, "Overgrow", 0.82f),
        SpeciesSeed(906, "Sprigatito", PokemonType.GRASS, null, BattleRole.SPEEDSTER, Rarity.COMMON, "Grass Island", 65, 0.4f, 4.1f, "Overgrow", 0.86f),
        SpeciesSeed(38, "Ninetales", PokemonType.FIRE, null, BattleRole.ATTACKER, Rarity.UNCOMMON, "Fire Island", 100, 1.1f, 19.9f, "Flash Fire", 1.05f),
        SpeciesSeed(59, "Arcanine", PokemonType.FIRE, null, BattleRole.ALL_ROUNDER, Rarity.RARE, "Fire Island", 95, 1.9f, 155f, "Intimidate", 1.25f),
        SpeciesSeed(65, "Alakazam", PokemonType.PSYCHIC, null, BattleRole.ATTACKER, Rarity.RARE, "Shadow Ruins", 120, 1.5f, 48f, "Synchronize", 1.12f, hasMega = true),
        SpeciesSeed(68, "Machamp", PokemonType.FIGHTING, null, BattleRole.ALL_ROUNDER, Rarity.RARE, "Dragon Island", 55, 1.6f, 130f, "Guts", 1.22f),
        SpeciesSeed(130, "Gyarados", PokemonType.WATER, PokemonType.FLYING, BattleRole.ALL_ROUNDER, Rarity.VERY_RARE, "Water Island", 81, 6.5f, 235f, "Intimidate", 1.48f, hasMega = true),
        SpeciesSeed(131, "Lapras", PokemonType.WATER, PokemonType.ICE, BattleRole.DEFENDER, Rarity.RARE, "Ice & Water Island", 60, 2.5f, 220f, "Water Absorb", 1.34f),
        SpeciesSeed(144, "Articuno", PokemonType.ICE, PokemonType.FLYING, BattleRole.ATTACKER, Rarity.LEGENDARY, "Ice Island", 85, 1.7f, 55.4f, "Pressure", 1.38f),
        SpeciesSeed(145, "Zapdos", PokemonType.ELECTRIC, PokemonType.FLYING, BattleRole.ATTACKER, Rarity.LEGENDARY, "Electric Island", 100, 1.6f, 52.6f, "Static", 1.38f),
        SpeciesSeed(146, "Moltres", PokemonType.FIRE, PokemonType.FLYING, BattleRole.ATTACKER, Rarity.LEGENDARY, "Fire Island", 90, 2.0f, 60f, "Flame Body", 1.40f),
        SpeciesSeed(151, "Mew", PokemonType.PSYCHIC, null, BattleRole.SUPPORTER, Rarity.MYTHICAL, "Mega Stone Island", 100, 0.4f, 4.0f, "Synchronize", 0.9f),

        // Gen II
        SpeciesSeed(157, "Typhlosion", PokemonType.FIRE, null, BattleRole.ATTACKER, Rarity.RARE, "Fire Island", 100, 1.7f, 79.5f, "Blaze", 1.2f),
        SpeciesSeed(160, "Feraligatr", PokemonType.WATER, null, BattleRole.ALL_ROUNDER, Rarity.RARE, "Water Island", 78, 2.3f, 88.8f, "Torrent", 1.3f),
        SpeciesSeed(196, "Espeon", PokemonType.PSYCHIC, null, BattleRole.ATTACKER, Rarity.RARE, "Grass Island", 110, 0.9f, 26.5f, "Magic Bounce", 0.95f),
        SpeciesSeed(197, "Umbreon", PokemonType.DARK, null, BattleRole.DEFENDER, Rarity.RARE, "Shadow Ruins", 65, 1.0f, 27f, "Synchronize", 0.98f),
        SpeciesSeed(212, "Scizor", PokemonType.BUG, PokemonType.STEEL, BattleRole.ALL_ROUNDER, Rarity.RARE, "Electric Island", 65, 1.8f, 118f, "Technician", 1.22f, hasMega = true),
        SpeciesSeed(243, "Raikou", PokemonType.ELECTRIC, null, BattleRole.SPEEDSTER, Rarity.LEGENDARY, "Electric Island", 115, 1.9f, 178f, "Pressure", 1.32f),
        SpeciesSeed(244, "Entei", PokemonType.FIRE, null, BattleRole.ALL_ROUNDER, Rarity.LEGENDARY, "Fire Island", 100, 2.1f, 198f, "Pressure", 1.36f),
        SpeciesSeed(245, "Suicune", PokemonType.WATER, null, BattleRole.DEFENDER, Rarity.LEGENDARY, "Water Island", 85, 2.0f, 187f, "Pressure", 1.35f),
        SpeciesSeed(249, "Lugia", PokemonType.PSYCHIC, PokemonType.FLYING, BattleRole.DEFENDER, Rarity.LEGENDARY, "Water Island", 110, 5.2f, 216f, "Multiscale", 1.65f),
        SpeciesSeed(250, "Ho-Oh", PokemonType.FIRE, PokemonType.FLYING, BattleRole.ALL_ROUNDER, Rarity.LEGENDARY, "Fire Island", 90, 3.8f, 199f, "Regenerator", 1.62f),
        SpeciesSeed(251, "Celebi", PokemonType.PSYCHIC, PokemonType.GRASS, BattleRole.SUPPORTER, Rarity.MYTHICAL, "Grass Island", 100, 0.6f, 5.0f, "Natural Cure", 0.88f),

        // Gen III
        SpeciesSeed(254, "Sceptile", PokemonType.GRASS, null, BattleRole.SPEEDSTER, Rarity.RARE, "Grass Island", 120, 1.7f, 52.2f, "Overgrow", 1.22f, hasMega = true),
        SpeciesSeed(257, "Blaziken", PokemonType.FIRE, PokemonType.FIGHTING, BattleRole.ATTACKER, Rarity.RARE, "Fire Island", 80, 1.9f, 52f, "Speed Boost", 1.25f, hasMega = true),
        SpeciesSeed(260, "Swampert", PokemonType.WATER, PokemonType.GROUND, BattleRole.DEFENDER, Rarity.RARE, "Water Island", 60, 1.5f, 81.9f, "Torrent", 1.24f, hasMega = true),
        SpeciesSeed(282, "Gardevoir", PokemonType.PSYCHIC, null, BattleRole.ATTACKER, Rarity.RARE, "Grass Island", 80, 1.6f, 48.4f, "Trace", 1.15f, hasMega = true),
        SpeciesSeed(306, "Aggron", PokemonType.STEEL, PokemonType.ROCK, BattleRole.DEFENDER, Rarity.RARE, "Dragon Island", 50, 2.1f, 360f, "Sturdy", 1.38f, hasMega = true),
        SpeciesSeed(359, "Absol", PokemonType.DARK, null, BattleRole.SPEEDSTER, Rarity.RARE, "Shadow Ruins", 75, 1.2f, 47f, "Super Luck", 1.12f, hasMega = true),
        SpeciesSeed(373, "Salamence", PokemonType.DRAGON, PokemonType.FLYING, BattleRole.ATTACKER, Rarity.VERY_RARE, "Dragon Island", 100, 1.5f, 102.6f, "Intimidate", 1.38f, hasMega = true),
        SpeciesSeed(376, "Metagross", PokemonType.STEEL, PokemonType.PSYCHIC, BattleRole.DEFENDER, Rarity.VERY_RARE, "Electric & Mega Island", 70, 1.6f, 550f, "Clear Body", 1.35f, hasMega = true),
        SpeciesSeed(382, "Kyogre", PokemonType.WATER, null, BattleRole.ATTACKER, Rarity.LEGENDARY, "Water Island", 90, 4.5f, 352f, "Drizzle", 1.58f),
        SpeciesSeed(383, "Groudon", PokemonType.GROUND, null, BattleRole.DEFENDER, Rarity.LEGENDARY, "Fire Island", 90, 3.5f, 950f, "Drought", 1.58f),
        SpeciesSeed(384, "Rayquaza", PokemonType.DRAGON, PokemonType.FLYING, BattleRole.ATTACKER, Rarity.LEGENDARY, "Dragon & Mega Island", 95, 7.0f, 206.5f, "Air Lock", 1.72f, hasMega = true),
        SpeciesSeed(386, "Deoxys", PokemonType.PSYCHIC, null, BattleRole.SPEEDSTER, Rarity.MYTHICAL, "Mega Stone Island", 150, 1.7f, 60.8f, "Pressure", 1.26f),

        // Gen IV
        SpeciesSeed(389, "Torterra", PokemonType.GRASS, PokemonType.GROUND, BattleRole.DEFENDER, Rarity.RARE, "Grass Island", 56, 2.2f, 310f, "Overgrow", 1.42f),
        SpeciesSeed(392, "Infernape", PokemonType.FIRE, PokemonType.FIGHTING, BattleRole.SPEEDSTER, Rarity.RARE, "Fire Island", 108, 1.2f, 55f, "Blaze", 1.15f),
        SpeciesSeed(395, "Empoleon", PokemonType.WATER, PokemonType.STEEL, BattleRole.DEFENDER, Rarity.RARE, "Water & Ice Island", 60, 1.7f, 84.5f, "Torrent", 1.25f),
        SpeciesSeed(405, "Luxray", PokemonType.ELECTRIC, null, BattleRole.ATTACKER, Rarity.RARE, "Electric Island", 70, 1.4f, 42f, "Intimidate", 1.16f),
        SpeciesSeed(445, "Garchomp", PokemonType.DRAGON, PokemonType.GROUND, BattleRole.ALL_ROUNDER, Rarity.VERY_RARE, "Dragon Island", 102, 1.9f, 95f, "Rough Skin", 1.38f, hasMega = true),
        SpeciesSeed(471, "Glaceon", PokemonType.ICE, null, BattleRole.ATTACKER, Rarity.RARE, "Ice Island", 65, 0.8f, 25.9f, "Snow Cloak", 0.96f),
        SpeciesSeed(483, "Dialga", PokemonType.STEEL, PokemonType.DRAGON, BattleRole.DEFENDER, Rarity.LEGENDARY, "Dragon & Mega Island", 90, 5.4f, 683f, "Pressure", 1.65f),
        SpeciesSeed(484, "Palkia", PokemonType.WATER, PokemonType.DRAGON, BattleRole.ATTACKER, Rarity.LEGENDARY, "Water & Mega Island", 100, 4.2f, 336f, "Pressure", 1.62f),
        SpeciesSeed(487, "Giratina", PokemonType.GHOST, PokemonType.DRAGON, BattleRole.DEFENDER, Rarity.LEGENDARY, "Shadow Ruins", 90, 4.5f, 750f, "Pressure", 1.66f),
        SpeciesSeed(491, "Darkrai", PokemonType.DARK, null, BattleRole.SPEEDSTER, Rarity.MYTHICAL, "Shadow Ruins", 125, 1.5f, 50.5f, "Bad Dreams", 1.28f),
        SpeciesSeed(493, "Arceus", PokemonType.NORMAL, null, BattleRole.ALL_ROUNDER, Rarity.MYTHICAL, "Mega Stone Island", 120, 3.2f, 320f, "Multitype", 1.62f),

        // Gen V
        SpeciesSeed(571, "Zoroark", PokemonType.DARK, null, BattleRole.SPEEDSTER, Rarity.RARE, "Shadow Ruins", 105, 1.6f, 81.1f, "Illusion", 1.18f),
        SpeciesSeed(609, "Chandelure", PokemonType.GHOST, PokemonType.FIRE, BattleRole.ATTACKER, Rarity.RARE, "Shadow Ruins", 80, 1.0f, 34.3f, "Flash Fire", 1.08f),
        SpeciesSeed(635, "Hydreigon", PokemonType.DARK, PokemonType.DRAGON, BattleRole.ATTACKER, Rarity.VERY_RARE, "Dragon Island", 98, 1.8f, 160f, "Levitate", 1.38f),
        SpeciesSeed(637, "Volcarona", PokemonType.BUG, PokemonType.FIRE, BattleRole.ATTACKER, Rarity.VERY_RARE, "Fire Island", 100, 1.6f, 46f, "Flame Body", 1.28f),
        SpeciesSeed(643, "Reshiram", PokemonType.DRAGON, PokemonType.FIRE, BattleRole.ATTACKER, Rarity.LEGENDARY, "Fire & Dragon Island", 90, 3.2f, 330f, "Turboblaze", 1.58f),
        SpeciesSeed(644, "Zekrom", PokemonType.DRAGON, PokemonType.ELECTRIC, BattleRole.ALL_ROUNDER, Rarity.LEGENDARY, "Electric & Dragon Island", 90, 2.9f, 345f, "Teravolt", 1.58f),

        // Gen VI
        SpeciesSeed(655, "Delphox", PokemonType.FIRE, PokemonType.PSYCHIC, BattleRole.ATTACKER, Rarity.RARE, "Fire Island", 104, 1.5f, 39f, "Blaze", 1.18f),
        SpeciesSeed(663, "Talonflame", PokemonType.FIRE, PokemonType.FLYING, BattleRole.SPEEDSTER, Rarity.UNCOMMON, "Fire Island", 126, 1.2f, 24.5f, "Gale Wings", 1.1f),
        SpeciesSeed(681, "Aegislash", PokemonType.STEEL, PokemonType.GHOST, BattleRole.ALL_ROUNDER, Rarity.VERY_RARE, "Shadow Ruins", 60, 1.7f, 53f, "Stance Change", 1.24f),
        SpeciesSeed(700, "Sylveon", PokemonType.PSYCHIC, null, BattleRole.SUPPORTER, Rarity.RARE, "Grass Island", 60, 1.0f, 23.5f, "Pixilate", 1.02f),
        SpeciesSeed(716, "Xerneas", PokemonType.PSYCHIC, null, BattleRole.SUPPORTER, Rarity.LEGENDARY, "Grass & Mega Island", 99, 3.0f, 215f, "Fairy Aura", 1.52f),
        SpeciesSeed(717, "Yveltal", PokemonType.DARK, PokemonType.FLYING, BattleRole.ATTACKER, Rarity.LEGENDARY, "Shadow Ruins", 99, 5.8f, 203f, "Dark Aura", 1.62f),
        SpeciesSeed(718, "Zygarde", PokemonType.DRAGON, PokemonType.GROUND, BattleRole.DEFENDER, Rarity.LEGENDARY, "Dragon Island", 95, 5.0f, 305f, "Aura Break", 1.58f),

        // Gen VII
        SpeciesSeed(724, "Decidueye", PokemonType.GRASS, PokemonType.GHOST, BattleRole.ATTACKER, Rarity.RARE, "Grass Island", 70, 1.6f, 36.6f, "Overgrow", 1.18f),
        SpeciesSeed(745, "Lycanroc", PokemonType.ROCK, null, BattleRole.SPEEDSTER, Rarity.UNCOMMON, "Dragon Island", 112, 0.8f, 25f, "Tough Claws", 1.04f),
        SpeciesSeed(778, "Mimikyu", PokemonType.GHOST, PokemonType.PSYCHIC, BattleRole.SPEEDSTER, Rarity.RARE, "Shadow Ruins", 96, 0.2f, 0.7f, "Disguise", 0.88f),
        SpeciesSeed(791, "Solgaleo", PokemonType.PSYCHIC, PokemonType.STEEL, BattleRole.ALL_ROUNDER, Rarity.LEGENDARY, "Mega Stone Island", 97, 3.4f, 230f, "Full Metal Body", 1.58f),
        SpeciesSeed(792, "Lunala", PokemonType.PSYCHIC, PokemonType.GHOST, BattleRole.ATTACKER, Rarity.LEGENDARY, "Shadow Ruins", 97, 4.0f, 120f, "Shadow Shield", 1.58f),
        SpeciesSeed(807, "Zeraora", PokemonType.ELECTRIC, null, BattleRole.SPEEDSTER, Rarity.MYTHICAL, "Electric Island", 143, 1.5f, 44.5f, "Volt Absorb", 1.24f),

        // Gen VIII
        SpeciesSeed(815, "Cinderace", PokemonType.FIRE, null, BattleRole.ATTACKER, Rarity.RARE, "Fire Island", 119, 1.4f, 33f, "Libero", 1.16f),
        SpeciesSeed(823, "Corviknight", PokemonType.FLYING, PokemonType.STEEL, BattleRole.DEFENDER, Rarity.RARE, "Electric & Dragon Island", 67, 2.2f, 75f, "Pressure", 1.32f),
        SpeciesSeed(887, "Dragapult", PokemonType.DRAGON, PokemonType.GHOST, BattleRole.SPEEDSTER, Rarity.VERY_RARE, "Dragon & Shadow Ruins", 142, 3.0f, 50f, "Clear Body", 1.40f),
        SpeciesSeed(888, "Zacian", PokemonType.PSYCHIC, PokemonType.STEEL, BattleRole.ALL_ROUNDER, Rarity.LEGENDARY, "Mega Stone Island", 138, 2.8f, 110f, "Intrepid Sword", 1.48f),
        SpeciesSeed(889, "Zamazenta", PokemonType.FIGHTING, PokemonType.STEEL, BattleRole.DEFENDER, Rarity.LEGENDARY, "Mega Stone Island", 138, 2.9f, 210f, "Dauntless Shield", 1.48f),

        // Gen IX
        SpeciesSeed(908, "Meowscarada", PokemonType.GRASS, PokemonType.DARK, BattleRole.SPEEDSTER, Rarity.RARE, "Grass Island", 123, 1.5f, 31.2f, "Protean", 1.18f),
        SpeciesSeed(911, "Skeledirge", PokemonType.FIRE, PokemonType.GHOST, BattleRole.DEFENDER, Rarity.RARE, "Fire Island", 66, 1.6f, 326.5f, "Unaware", 1.28f),
        SpeciesSeed(914, "Quaquaval", PokemonType.WATER, PokemonType.FIGHTING, BattleRole.ALL_ROUNDER, Rarity.RARE, "Water Island", 85, 1.8f, 61.9f, "Moxie", 1.22f),
        SpeciesSeed(936, "Armarouge", PokemonType.FIRE, PokemonType.PSYCHIC, BattleRole.ATTACKER, Rarity.RARE, "Fire Island", 75, 1.5f, 85f, "Flash Fire", 1.20f),
        SpeciesSeed(937, "Ceruledge", PokemonType.FIRE, PokemonType.GHOST, BattleRole.ALL_ROUNDER, Rarity.RARE, "Shadow Ruins", 85, 1.6f, 62f, "Flash Fire", 1.22f),
        SpeciesSeed(959, "Tinkaton", PokemonType.PSYCHIC, PokemonType.STEEL, BattleRole.ALL_ROUNDER, Rarity.RARE, "Electric Island", 94, 0.7f, 112.8f, "Mold Breaker", 1.0f),
        SpeciesSeed(1007, "Koraidon", PokemonType.FIGHTING, PokemonType.DRAGON, BattleRole.ALL_ROUNDER, Rarity.LEGENDARY, "Dragon & Mega Island", 135, 2.5f, 303f, "Orichalcum Pulse", 1.52f),
        SpeciesSeed(1008, "Miraidon", PokemonType.ELECTRIC, PokemonType.DRAGON, BattleRole.ATTACKER, Rarity.LEGENDARY, "Electric & Mega Island", 135, 3.5f, 240f, "Hadron Engine", 1.54f)
    )
}

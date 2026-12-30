package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.*
import com.example.graphics.gl.WorldTerrain
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class ToastEvent(
    val id: Long,
    val title: String,
    val subtitle: String,
    val isGold: Boolean = false
)

class GameViewModel(
    private val repository: GameRepository,
    val currentUserId: String,
    val defaultTrainerName: String,
    private val appearanceStore: TrainerAppearanceStore? = null
) : ViewModel() {

    val sound = SoundEngine()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _graphicsQuality = MutableStateFlow(GraphicsQuality.HIGH)
    val graphicsQuality: StateFlow<GraphicsQuality> = _graphicsQuality.asStateFlow()

    private val _appearance = MutableStateFlow(appearanceStore?.load(currentUserId) ?: TrainerAppearance())
    val appearance: StateFlow<TrainerAppearance> = _appearance.asStateFlow()

    // Live unlimited Pokémon catalog flows
    val allSpecies: StateFlow<List<PokemonSpecies>> = UnlimitedPokemonCatalog.allSpecies
    val dexSyncStatus: StateFlow<String> = UnlimitedPokemonCatalog.syncStatus

    // Firestore-backed reactive state
    val profileState: StateFlow<UiState<TrainerProfile?>> = repository.observeProfile(currentUserId)
        .map<TrainerProfile?, UiState<TrainerProfile?>> { UiState.Success(it) }
        .catch { error -> emit(handleFlowError(error, "profile")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val creaturesState: StateFlow<UiState<List<CaughtCreature>>> = repository.observeCreatures(currentUserId)
        .map<List<CaughtCreature>, UiState<List<CaughtCreature>>> { UiState.Success(it) }
        .catch { error -> emit(handleFlowError(error, "creatures")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val pokedexState: StateFlow<UiState<List<PokedexEntry>>> = repository.observePokedex(currentUserId)
        .map<List<PokedexEntry>, UiState<List<PokedexEntry>>> { UiState.Success(it) }
        .catch { error -> emit(handleFlowError(error, "pokedex")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val questsState: StateFlow<UiState<List<QuestProgress>>> = repository.observeQuests(currentUserId)
        .map<List<QuestProgress>, UiState<List<QuestProgress>>> { UiState.Success(it) }
        .catch { error -> emit(handleFlowError(error, "quests")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = repository.observeLeaderboard()
        .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
        .catch { error -> emit(handleFlowError(error, "leaderboard")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val tradeListingsState: StateFlow<UiState<List<TradeListing>>> = repository.observeTradeListings()
        .map<List<TradeListing>, UiState<List<TradeListing>>> { UiState.Success(it) }
        .catch { error -> emit(handleFlowError(error, "trade listings")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val coopPresenceState: StateFlow<UiState<List<CoopPresence>>> = repository.observeCoopPresence()
        .map<List<CoopPresence>, UiState<List<CoopPresence>>> { UiState.Success(it) }
        .catch { error -> emit(handleFlowError(error, "coop presence")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private fun handleFlowError(error: Throwable, stream: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Error observing $stream", root)
        return UiState.Error(root.message ?: "Unable to sync $stream data.")
    }

    // Navigation & overlays
    private val _activeTab = MutableStateFlow(GameTab.EXPLORE)
    val activeTab: StateFlow<GameTab> = _activeTab.asStateFlow()

    private val _activeModal = MutableStateFlow<GameModal>(GameModal.None)
    val activeModal: StateFlow<GameModal> = _activeModal.asStateFlow()

    private val _toast = MutableStateFlow<ToastEvent?>(null)
    val toast: StateFlow<ToastEvent?> = _toast.asStateFlow()

    // Live 3D Open-World Island State
    private val _currentBiome = MutableStateFlow(Biome.VIRIDIAN)
    val currentBiome: StateFlow<Biome> = _currentBiome.asStateFlow()

    private val _weather = MutableStateFlow(Weather.SUNNY)
    val weather: StateFlow<Weather> = _weather.asStateFlow()

    private val _weatherCycleIndex = MutableStateFlow(0)
    val weatherCycleIndex: StateFlow<Int> = _weatherCycleIndex.asStateFlow()

    private val _underwater = MutableStateFlow(false)
    val underwater: StateFlow<Boolean> = _underwater.asStateFlow()

    private val _inCave = MutableStateFlow(false)
    val inCave: StateFlow<Boolean> = _inCave.asStateFlow()

    private val _useArticulatedRigs = MutableStateFlow(false)
    val useArticulatedRigs: StateFlow<Boolean> = _useArticulatedRigs.asStateFlow()

    private val _eggs = MutableStateFlow<List<ElementalEgg>>(emptyList())
    val eggs: StateFlow<List<ElementalEgg>> = _eggs.asStateFlow()

    private val _tournamentProgress = MutableStateFlow<Map<String, Int>>(emptyMap())
    val tournamentProgress: StateFlow<Map<String, Int>> = _tournamentProgress.asStateFlow()

    private val _coopEventClears = MutableStateFlow(0)
    val coopEventClears: StateFlow<Int> = _coopEventClears.asStateFlow()

    private val collectedStumpKeys = mutableSetOf<String>()

    private val _timeOfDay = MutableStateFlow(TimeOfDay.DAY)
    val timeOfDay: StateFlow<TimeOfDay> = _timeOfDay.asStateFlow()

    // 3D trainer world coordinates (x, z horizontal; y vertical elevation)
    private val _trainerX = MutableStateFlow(0f)
    val trainerX: StateFlow<Float> = _trainerX.asStateFlow()

    private val _trainerZ = MutableStateFlow(6f)
    val trainerZ: StateFlow<Float> = _trainerZ.asStateFlow()

    private val _trainerY = MutableStateFlow(WorldTerrain.heightAt(Biome.VIRIDIAN, 0f, 6f))
    val trainerY: StateFlow<Float> = _trainerY.asStateFlow()

    private val _trainerYawDeg = MutableStateFlow(180f)
    val trainerYawDeg: StateFlow<Float> = _trainerYawDeg.asStateFlow()

    private val _trainerAction = MutableStateFlow(TrainerActionState.IDLE)
    val trainerAction: StateFlow<TrainerActionState> = _trainerAction.asStateFlow()

    // Following Partner 3D coordinates
    private val _partnerX = MutableStateFlow(1.8f)
    val partnerX: StateFlow<Float> = _partnerX.asStateFlow()

    private val _partnerZ = MutableStateFlow(7.6f)
    val partnerZ: StateFlow<Float> = _partnerZ.asStateFlow()

    // 360-degree Third-Person Orbit Camera
    private val _cameraYawDeg = MutableStateFlow(0f)
    val cameraYawDeg: StateFlow<Float> = _cameraYawDeg.asStateFlow()

    private val _cameraPitchDeg = MutableStateFlow(22f)
    val cameraPitchDeg: StateFlow<Float> = _cameraPitchDeg.asStateFlow()

    private val _cameraDistance = MutableStateFlow(12.2f)
    val cameraDistance: StateFlow<Float> = _cameraDistance.asStateFlow()

    private val _radarPulse = MutableStateFlow(0f)
    val radarPulse: StateFlow<Float> = _radarPulse.asStateFlow()

    private val _spawns = MutableStateFlow<List<WildSpawn>>(emptyList())
    val spawns: StateFlow<List<WildSpawn>> = _spawns.asStateFlow()

    private val _treasures = MutableStateFlow<List<DungeonTreasure>>(GameCatalog.dungeonTreasuresFor(Biome.VIRIDIAN))
    val treasures: StateFlow<List<DungeonTreasure>> = _treasures.asStateFlow()

    private val _openedTreasureIds = MutableStateFlow<Set<String>>(emptySet())
    val openedTreasureIds: StateFlow<Set<String>> = _openedTreasureIds.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _sneakMode = MutableStateFlow(false)
    val sneakMode: StateFlow<Boolean> = _sneakMode.asStateFlow()

    private val _speedBoostActive = MutableStateFlow(false)
    val speedBoostActive: StateFlow<Boolean> = _speedBoostActive.asStateFlow()

    private val _thrownBall = MutableStateFlow(ThrownBall3D())
    val thrownBall: StateFlow<ThrownBall3D> = _thrownBall.asStateFlow()

    private val _dustPuffs = MutableStateFlow<List<DustPuff3D>>(emptyList())
    val dustPuffs: StateFlow<List<DustPuff3D>> = _dustPuffs.asStateFlow()

    private val _impactFlashes = MutableStateFlow<List<ImpactFlash3D>>(emptyList())
    val impactFlashes: StateFlow<List<ImpactFlash3D>> = _impactFlashes.asStateFlow()

    private val _speedFluxPads = MutableStateFlow(WorldTerrain.speedFluxPadsFor(Biome.VIRIDIAN))
    val speedFluxPads: StateFlow<List<SpeedFluxPad>> = _speedFluxPads.asStateFlow()

    private var propsCache: List<WorldTerrain.WorldProp> = WorldTerrain.propsFor(Biome.VIRIDIAN)

    // Unified camera-relative input state (Touch joystick + PC keyboard)
    @Volatile private var inputRight: Float = 0f
    @Volatile private var inputForward: Float = 0f
    @Volatile private var isRunning: Boolean = false
    private var verticalVel: Float = 0f
    private var airOffset: Float = 0f
    private var speedBoostTimer: Float = 0f
    private var throwAnimTimer: Float = 0f
    private var nextFxId: Long = 1L
    private var worldTickCount = 0

    init {
        UnlimitedPokemonCatalog.ensureInitialized(GameCatalog.speciesList)
        populateBiomeSpawns(Biome.VIRIDIAN, guaranteeShiny = true)
        startWorldLoop()
        viewModelScope.launch {
            delay(2200L)
            syncPresenceNow()
        }
        viewModelScope.launch {
            val total = UnlimitedPokemonCatalog.syncAllNationalPokemon()
            val biome = _currentBiome.value
            val hasInvalid = _spawns.value.any {
                !UnlimitedPokemonCatalog.isAllowedInBiome(biome, GameCatalog.getSpecies(it.speciesId))
            }
            if (hasInvalid || (total > 100 && _spawns.value.size < 10)) {
                populateBiomeSpawns(biome, guaranteeShiny = true)
            }
        }
    }

    private fun startWorldLoop() {
        viewModelScope.launch {
            while (true) {
                delay(40L) // 25 Hz deterministic physics & AI loop
                val dt = 0.04f
                worldTickCount++

                val biome = _currentBiome.value
                val inWorld = _activeModal.value is GameModal.None && _activeTab.value == GameTab.EXPLORE

                // 3D Camera-relative movement
                val mag = hypot(inputRight, inputForward)
                var action = TrainerActionState.IDLE
                var curX = _trainerX.value
                var curZ = _trainerZ.value

                // Boost pad check & decay
                if (speedBoostTimer > 0f) {
                    speedBoostTimer = (speedBoostTimer - dt).coerceAtLeast(0f)
                }
                if (throwAnimTimer > 0f) {
                    throwAnimTimer = (throwAnimTimer - dt).coerceAtLeast(0f)
                }
                val nearPad = _speedFluxPads.value.any { hypot(curX - it.x, curZ - it.z) < 2.25f }
                if (nearPad && speedBoostTimer < 1.2f) {
                    speedBoostTimer = 2.8f
                    sound.playSpecialZap()
                    _impactFlashes.value = (_impactFlashes.value + ImpactFlash3D(nextFxId++, curX, _trainerY.value + 0.15f, curZ, 0f, com.example.ui.theme.ArcaneCyan)).takeLast(6)
                }
                _speedBoostActive.value = speedBoostTimer > 0f

                if (inWorld && mag > 0.08f) {
                    val nr = inputRight / mag
                    val nf = inputForward / mag
                    val yawRad = Math.toRadians(_cameraYawDeg.value.toDouble()).toFloat()
                    val fwdX = -sin(yawRad)
                    val fwdZ = -cos(yawRad)
                    val rightX = cos(yawRad)
                    val rightZ = -sin(yawRad)

                    val worldDirX = fwdX * nf + rightX * nr
                    val worldDirZ = fwdZ * nf + rightZ * nr

                    val inWater = WorldTerrain.isWater(biome, curX, curZ)
                    val slope = WorldTerrain.slopeAt(biome, curX, curZ)
                    val climbing = !inWater && slope > 0.72f
                    val boostMult = if (speedBoostTimer > 0f) 1.55f else 1.0f

                    val speed = when {
                        inWater -> 5.8f * boostMult
                        climbing -> 4.9f * boostMult
                        _sneakMode.value -> 3.6f
                        isRunning -> 11.4f * boostMult
                        else -> 7.4f * boostMult
                    }
                    val targetX = curX + worldDirX * speed * dt
                    val targetZ = curZ + worldDirZ * speed * dt
                    val (resolvedX, resolvedZ) = WorldTerrain.resolveCollision(biome, targetX, targetZ, propsCache)
                    val stepDist = hypot(resolvedX - curX, resolvedZ - curZ)
                    curX = resolvedX
                    curZ = resolvedZ
                    _trainerX.value = curX
                    _trainerZ.value = curZ
                    _trainerYawDeg.value = Math.toDegrees(atan2(worldDirX.toDouble(), worldDirZ.toDouble())).toFloat()
                    if (stepDist > 0.01f && _eggs.value.isNotEmpty()) {
                        advanceEggSteps(stepDist)
                    }

                    // Leave crisp UNITE speed dust puffs while sprinting or boosted
                    if ((isRunning || speedBoostTimer > 0f) && worldTickCount % 4 == 0) {
                        val puffColor = if (speedBoostTimer > 0f) com.example.ui.theme.ArcaneCyan else com.example.ui.theme.TextSecondary
                        _dustPuffs.value = (_dustPuffs.value + DustPuff3D(nextFxId++, curX, _trainerY.value + 0.12f, curZ, 0f, puffColor, if (speedBoostTimer > 0f) 0.58f else 0.38f)).takeLast(28)
                    }

                    action = when {
                        throwAnimTimer > 0f -> TrainerActionState.THROW
                        airOffset > 0.1f -> TrainerActionState.JUMP
                        inWater -> TrainerActionState.SWIM
                        climbing -> TrainerActionState.CLIMB
                        _sneakMode.value -> TrainerActionState.SNEAK
                        isRunning || speedBoostTimer > 0f -> TrainerActionState.RUN
                        else -> TrainerActionState.WALK
                    }
                } else {
                    val inWater = WorldTerrain.isWater(biome, curX, curZ)
                    action = when {
                        throwAnimTimer > 0f -> TrainerActionState.THROW
                        airOffset > 0.1f -> TrainerActionState.JUMP
                        inWater -> TrainerActionState.SWIM
                        _sneakMode.value -> TrainerActionState.SNEAK
                        else -> TrainerActionState.IDLE
                    }
                }

                // Vertical Jump & Terrain Height Physics
                if (airOffset > 0f || verticalVel > 0f) {
                    airOffset += verticalVel * dt
                    verticalVel -= 22f * dt
                    if (airOffset <= 0f) {
                        airOffset = 0f
                        verticalVel = 0f
                    }
                }
                val groundY = WorldTerrain.heightAt(biome, curX, curZ).coerceAtLeast(WorldTerrain.WATER_LEVEL)
                _trainerY.value = groundY + airOffset
                _trainerAction.value = action
                _underwater.value = WorldTerrain.isUnderwater(biome, curX, curZ)
                _inCave.value = WorldTerrain.isInCaveZone(biome, curX, curZ)

                // Smoothly follow trainer with active Pokémon partner
                val pdx = curX - _partnerX.value
                val pdz = curZ - _partnerZ.value
                val pDist = hypot(pdx, pdz)
                if (pDist > 2.4f) {
                    val followSpd = ((pDist - 2.2f) * 4.4f).coerceAtMost(12f)
                    _partnerX.value += (pdx / pDist) * followSpd * dt
                    _partnerZ.value += (pdz / pDist) * followSpd * dt
                }

                // Radar Pulse decay
                if (_radarPulse.value > 0f) {
                    val np = _radarPulse.value + dt * 0.9f
                    _radarPulse.value = if (np >= 1f) 0f else np
                }

                // Advance dust puffs & impact flashes
                if (_dustPuffs.value.isNotEmpty()) {
                    _dustPuffs.value = _dustPuffs.value.map { it.copy(age = it.age + dt * 2.1f) }.filter { it.age < 1f }
                }
                if (_impactFlashes.value.isNotEmpty()) {
                    _impactFlashes.value = _impactFlashes.value.map { it.copy(age = it.age + dt * 2.8f) }.filter { it.age < 1f }
                }

                // Advance homing 3D Poké Ball projectile in the open world!
                val tb = _thrownBall.value
                if (tb.active) {
                    val targetSp = _spawns.value.firstOrNull { it.spawnId == tb.targetSpawnId }
                    val tx = targetSp?.x ?: tb.targetX
                    val tz = targetSp?.y ?: tb.targetZ
                    val ty = WorldTerrain.heightAt(biome, tx, tz).coerceAtLeast(WorldTerrain.WATER_LEVEL) + 1.0f
                    val nextProg = tb.progress + dt * 2.45f
                    if (nextProg >= 1f) {
                        _thrownBall.value = ThrownBall3D()
                        _impactFlashes.value = (_impactFlashes.value + ImpactFlash3D(nextFxId++, tx, ty, tz, 0f, com.example.ui.theme.SunGold)).takeLast(8)
                        sound.playCatchFanfare()
                        if (targetSp != null) {
                            openCatchForSpawn(targetSp)
                        }
                    } else {
                        _thrownBall.value = tb.copy(targetX = tx, targetY = ty, targetZ = tz, progress = nextProg)
                    }
                }

                // Autonomous 3D wild Pokémon FLEEING & roaming AI!
                if (_activeModal.value is GameModal.None) {
                    val sneakFactor = if (_sneakMode.value) 0.45f else 1.0f
                    val newPuffs = mutableListOf<DustPuff3D>()
                    _spawns.value = _spawns.value.map { sp ->
                        var timer = sp.stateTimer - dt
                        var vx = sp.vx
                        var vz = sp.vy
                        val distToTrainer = hypot(curX - sp.x, curZ - sp.y)
                        val detectRange = (if (sp.behavior == Behavior.SHY) 13.0f else if (sp.behavior == Behavior.SLEEP) 7.0f else 10.5f) * sneakFactor
                        val shouldFlee = !sp.isBoss && distToTrainer < detectRange && distToTrainer > 0.25f
                        val wasFleeing = sp.fleeing
                        var alertFlash = (sp.alertFlashTimer - dt).coerceAtLeast(0f)

                        if (shouldFlee) {
                            if (!wasFleeing) alertFlash = 1.0f
                            // Sprint actively AWAY from the trainer with slight lateral weave!
                            val awayX = (sp.x - curX) / distToTrainer
                            val awayZ = (sp.y - curZ) / distToTrainer
                            val weave = sin(worldTickCount * 0.22f + sp.phaseOffset) * 0.34f
                            val fleeDirX = awayX - awayZ * weave
                            val fleeDirZ = awayZ + awayX * weave
                            val fLen = hypot(fleeDirX, fleeDirZ).coerceAtLeast(0.01f)
                            val weatherSpeed = GameCatalog.weatherEffect(_weather.value).fleeSpeedMultiplier
                            val fleeSpd = when (sp.behavior) {
                                Behavior.FLY -> 7.8f
                                Behavior.SHY -> 8.2f
                                Behavior.SLEEP -> 4.6f // wakes up & lumbers away!
                                else -> 6.8f
                            } * weatherSpeed
                            vx = (fleeDirX / fLen) * fleeSpd
                            vz = (fleeDirZ / fLen) * fleeSpd

                            if (worldTickCount % 6 == 0) {
                                val gy = WorldTerrain.heightAt(biome, sp.x, sp.y).coerceAtLeast(WorldTerrain.WATER_LEVEL)
                                newPuffs.add(DustPuff3D(nextFxId++, sp.x, gy + 0.14f, sp.y, 0f, com.example.ui.theme.TextPrimary, 0.50f))
                            }
                        } else if (timer <= 0f) {
                            if (sp.behavior == Behavior.SLEEP) {
                                vx = 0f; vz = 0f
                            } else if (Random.nextFloat() < 0.20f) {
                                vx = 0f; vz = 0f
                            } else {
                                val ang = Random.nextFloat() * 6.28f
                                val spd = if (sp.behavior == Behavior.FLY) 3.4f else 2.2f
                                vx = cos(ang) * spd
                                vz = sin(ang) * spd
                            }
                            timer = 2.0f + Random.nextFloat() * 2.4f
                        }

                        var nx = sp.x + vx * dt
                        var nz = sp.y + vz * dt
                        // Smart island-edge steering so fleeing Pokémon loop tangentially instead of getting stuck
                        val distFromCenter = hypot(nx, nz)
                        if (distFromCenter > WorldTerrain.WORLD_BOUND - 4.5f) {
                            val tangentX = -sp.y / distFromCenter.coerceAtLeast(0.1f)
                            val tangentZ = sp.x / distFromCenter.coerceAtLeast(0.1f)
                            val magV = hypot(vx, vz).coerceAtLeast(2.2f)
                            vx = tangentX * magV
                            vz = tangentZ * magV
                            nx = sp.x + vx * dt
                            nz = sp.y + vz * dt
                        }
                        if (sp.behavior != Behavior.FLY && sp.behavior != Behavior.SWIM && WorldTerrain.isWater(biome, nx, nz)) {
                            vx = -vz
                            vz = sp.vx
                            nx = sp.x
                            nz = sp.y
                        }
                        val (rx, rz) = WorldTerrain.resolveCollision(biome, nx, nz, propsCache, 0.7f)
                        sp.copy(
                            x = rx,
                            y = rz,
                            vx = vx,
                            vy = vz,
                            facingRight = if (vx > 0.1f) true else if (vx < -0.1f) false else sp.facingRight,
                            alerted = shouldFlee || distToTrainer < detectRange * 1.15f,
                            fleeing = shouldFlee,
                            alertFlashTimer = alertFlash,
                            stateTimer = timer
                        )
                    }
                    if (newPuffs.isNotEmpty()) {
                        _dustPuffs.value = (_dustPuffs.value + newPuffs).takeLast(32)
                    }
                }

                // Dynamic day/night progression every ~55s
                if (worldTickCount % 1375 == 0) {
                    cycleTimeOfDay()
                }
                // Dynamic island-specific weather auto-cycle every ~75s
                if (worldTickCount % 1875 == 0) {
                    autoCycleIslandWeather()
                }
            }
        }
    }

    /** Right = +1 right on screen, Forward = +1 into screen (joystick up / W key). */
    fun setMoveInput(right: Float, forward: Float, running: Boolean = false) {
        inputRight = right.coerceIn(-1f, 1f)
        inputForward = forward.coerceIn(-1f, 1f)
        isRunning = running
    }

    fun orbitCamera(deltaYawDeg: Float, deltaPitchDeg: Float) {
        _cameraYawDeg.value = (_cameraYawDeg.value + deltaYawDeg) % 360f
        _cameraPitchDeg.value = (_cameraPitchDeg.value + deltaPitchDeg).coerceIn(12f, 58f)
    }

    fun zoomCamera(deltaDist: Float) {
        _cameraDistance.value = (_cameraDistance.value + deltaDist).coerceIn(6.2f, 20f)
    }

    fun triggerJump() {
        if (airOffset <= 0.05f) {
            verticalVel = 9.4f
            airOffset = 0.08f
            sound.playBounce()
        }
    }

    fun toggleSneakMode() {
        _sneakMode.value = !_sneakMode.value
        sound.playSelect()
        showToast(
            if (_sneakMode.value) "Stealth Mode ON" else "Stealth Mode OFF",
            if (_sneakMode.value) "Creep closer before wild Pokémon flee!" else "Normal running speed restored"
        )
    }

    fun refreshWildSpawns() {
        populateBiomeSpawns(_currentBiome.value, guaranteeShiny = false)
        _radarPulse.value = 0.01f
        sound.playShinySparkle()
        showToast(
            "New Encounters Appeared!",
            "Discovered fresh Pokémon from ${UnlimitedPokemonCatalog.totalCount()}+ National Dex!"
        )
    }

    fun enrichSpeciesDetails(speciesId: Int) {
        viewModelScope.launch {
            UnlimitedPokemonCatalog.fetchSpeciesDetails(speciesId)
        }
    }

    fun cycleGraphicsQuality() {
        val values = GraphicsQuality.entries
        _graphicsQuality.value = values[(values.indexOf(_graphicsQuality.value) + 1) % values.size]
        sound.playSelect()
        showToast("Graphics Quality", "Set to ${_graphicsQuality.value.label}")
    }

    fun triggerRadarScan() {
        _radarPulse.value = 0.01f
        sound.playSpecialZap()
        val hasShiny = _spawns.value.any { it.shiny }
        if (hasShiny) {
            val shinySp = _spawns.value.first { it.shiny }
            val name = GameCatalog.getSpecies(shinySp.speciesId).name
            showToast("Shiny Signal Detected!", "A shimmering $name is roaming this island!", isGold = true)
            sound.playShinySparkle()
        } else {
            val rareSp = _spawns.value.maxByOrNull { GameCatalog.getSpecies(it.speciesId).rarity.stars }
            val name = rareSp?.let { GameCatalog.getSpecies(it.speciesId).name } ?: "Pokémon"
            showToast("Radar Pulse Complete", "${_spawns.value.size} wild signatures nearby. Strongest: $name")
        }
    }

    fun cycleWeather() {
        val cycle = GameCatalog.weatherCycleFor(_currentBiome.value)
        val curIdx = cycle.indexOf(_weather.value).coerceAtLeast(0)
        val nextWeather = cycle[(curIdx + 1) % cycle.size]
        _weather.value = nextWeather
        sound.playSelect()
        val fx = GameCatalog.weatherEffect(nextWeather)
        showToast("Weather: ${nextWeather.label}", fx.summary)
        populateBiomeSpawns(_currentBiome.value, guaranteeShiny = false)
        syncPresenceNow()
    }

    private fun autoCycleIslandWeather() {
        val nextCycleIdx = _weatherCycleIndex.value + 1
        _weatherCycleIndex.value = nextCycleIdx
        val nextWeather = GameCatalog.forecastWeatherAt(_currentBiome.value, nextCycleIdx)
        if (nextWeather != _weather.value) {
            _weather.value = nextWeather
            val fx = GameCatalog.weatherEffect(nextWeather)
            showToast("${_currentBiome.value.title}: ${nextWeather.label}", fx.summary)
            syncPresenceNow()
        }
    }

    fun toggleArticulatedRigs() {
        _useArticulatedRigs.value = !_useArticulatedRigs.value
        sound.playSelect()
        showToast(
            if (_useArticulatedRigs.value) "3D Creature Rigs ON" else "HD Artwork Sprites ON",
            if (_useArticulatedRigs.value) "Showing articulated 3D Pokémon models" else "Showing painted official sprites"
        )
    }

    fun cycleTimeOfDay() {
        val values = TimeOfDay.entries
        _timeOfDay.value = values[(values.indexOf(_timeOfDay.value) + 1) % values.size]
    }

    fun toggleMute() {
        val next = !_isMuted.value
        _isMuted.value = next
        sound.isMuted = next
    }

    fun selectTab(tab: GameTab) {
        _activeTab.value = tab
        sound.playSelect()
    }

    fun openModal(modal: GameModal) {
        _activeModal.value = modal
    }

    fun closeModal() {
        _activeModal.value = GameModal.None
    }

    fun showToast(title: String, subtitle: String, isGold: Boolean = false) {
        val id = System.currentTimeMillis()
        _toast.value = ToastEvent(id, title, subtitle, isGold)
        viewModelScope.launch {
            delay(3400L)
            if (_toast.value?.id == id) {
                _toast.value = null
            }
        }
    }

    // ---------------- Islands, Treasures & Wild Spawns ----------------

    fun enterBiome(biome: Biome) {
        val profile = (profileState.value as? UiState.Success)?.data
        val trainerLevel = profile?.trainerLevel?.toInt() ?: 1
        if (trainerLevel < biome.minTrainerLevel) {
            showToast("Island Locked", "Reach Trainer Lv ${biome.minTrainerLevel} to sail to ${biome.title}")
            return
        }
        _currentBiome.value = biome
        val islandWeather = GameCatalog.forecastWeatherAt(biome, _weatherCycleIndex.value)
        _weather.value = islandWeather
        propsCache = WorldTerrain.propsFor(biome)
        _speedFluxPads.value = WorldTerrain.speedFluxPadsFor(biome)
        _treasures.value = GameCatalog.dungeonTreasuresFor(biome)
        _trainerX.value = 0f
        _trainerZ.value = 6f
        _trainerY.value = WorldTerrain.heightAt(biome, 0f, 6f).coerceAtLeast(WorldTerrain.WATER_LEVEL)
        _underwater.value = false
        _inCave.value = false
        _partnerX.value = 1.8f
        _partnerZ.value = 7.6f
        _thrownBall.value = ThrownBall3D()
        airOffset = 0f
        verticalVel = 0f
        populateBiomeSpawns(biome, guaranteeShiny = biome.isIsland)
        _activeModal.value = GameModal.None
        _activeTab.value = GameTab.EXPLORE
        syncPresenceNow()
        sound.playMegaIslandFanfare()
        showToast("Arrived at ${biome.title}", "${islandWeather.label} • ${biome.subtitle}", isGold = biome.isIsland)
    }

    fun populateBiomeSpawns(biome: Biome, guaranteeShiny: Boolean = false) {
        val count = 10
        val pool = UnlimitedPokemonCatalog.buildDynamicSpawnPool(biome, count = count)
            .filter { UnlimitedPokemonCatalog.isAllowedInBiome(biome, GameCatalog.getSpecies(it)) }
            .ifEmpty { biome.speciesPool }
        val baseLevel = biome.minTrainerLevel.coerceAtLeast(3)
        val newSpawns = ArrayList<WildSpawn>(count)
        for (idx in 0 until count) {
            val candidateId = pool[idx % pool.size]
            val candidateSp = GameCatalog.getSpecies(candidateId)
            val speciesId = if (UnlimitedPokemonCatalog.isAllowedInBiome(biome, candidateSp)) {
                candidateId
            } else {
                biome.speciesPool[idx % biome.speciesPool.size]
            }
            val species = GameCatalog.getSpecies(speciesId)
            val wFx = GameCatalog.weatherEffect(_weather.value)
            val shinyChance = (0.14f + wFx.shinyBonusPercent / 100f).coerceAtMost(0.32f)
            val isShiny = (guaranteeShiny && idx == 0) || (Random.nextFloat() < shinyChance)
            val ang = (idx.toFloat() / count) * 6.28318f + 0.3f
            val dist = if (idx < 3) 7.5f + idx * 2.2f else 12f + Random.nextFloat() * 14f
            var sx = cos(ang) * dist
            var sz = sin(ang) * dist - 1.5f
            if (species.behavior != Behavior.FLY && species.behavior != Behavior.SWIM && WorldTerrain.isWater(biome, sx, sz)) {
                sx *= 0.55f
                sz *= 0.55f
            }
            newSpawns.add(
                WildSpawn(
                    spawnId = UUID.randomUUID().toString(),
                    speciesId = speciesId,
                    x = sx,
                    y = sz,
                    level = (baseLevel + Random.nextInt(0, 8)).coerceAtMost(50),
                    shiny = isShiny,
                    behavior = species.behavior,
                    phaseOffset = Random.nextFloat() * 6.28f,
                    isBoss = biome.isIsland && idx == count - 1
                )
            )
        }
        _spawns.value = newSpawns
    }

    fun interactWithNearestWorldObject() {
        val tx = _trainerX.value
        val tz = _trainerZ.value

        // Check nearby Dungeon Treasure first!
        val chest = _treasures.value
            .filter { it.id !in _openedTreasureIds.value }
            .minByOrNull { hypot(it.x - tx, it.z - tz) }
        if (chest != null && hypot(chest.x - tx, chest.z - tz) < 4.5f) {
            if (chest.isPuzzle) {
                _activeModal.value = GameModal.DungeonPuzzle(chest)
                sound.playSelect()
            } else {
                claimTreasure(chest)
            }
            return
        }

        // Check nearby Elemental Egg Discovery Stump!
        val stumps = GameCatalog.eggStumpCoordsFor(_currentBiome.value)
        stumps.forEachIndexed { idx, (ex, ez) ->
            val key = "${_currentBiome.value.id}_stump_$idx"
            if (key !in collectedStumpKeys && hypot(ex - tx, ez - tz) < 4.2f) {
                if (_eggs.value.size >= 3) {
                    showToast("Incubator Full", "Walk to hatch one of your 3 Elemental Eggs first!")
                    return
                }
                collectedStumpKeys.add(key)
                val pool = _currentBiome.value.speciesPool
                val spId = pool[Random.nextInt(pool.size)]
                val sp = GameCatalog.getSpecies(spId)
                _eggs.value = _eggs.value + ElementalEgg(
                    id = key,
                    biome = _currentBiome.value,
                    speciesId = spId,
                    stepsWalked = 0f,
                    targetSteps = 45f,
                    eggColor = sp.primaryColor,
                    spotColor = sp.accentColor
                )
                sound.playShinySparkle()
                showToast("Elemental Egg Found!", "Walk 45m around the islands to hatch it!", isGold = true)
                return
            }
        }

        // Launch a homing 3D arcing Poké Ball at the nearest fleeing Pokémon!
        throwWorldPokeBall()
    }

    fun throwWorldPokeBall(specificSpawn: WildSpawn? = null) {
        if (_thrownBall.value.active) return
        val tx = _trainerX.value
        val tz = _trainerZ.value
        val target = specificSpawn ?: _spawns.value.minByOrNull { hypot(it.x - tx, it.y - tz) } ?: run {
            populateBiomeSpawns(_currentBiome.value)
            return
        }
        val dist = hypot(target.x - tx, target.y - tz)
        if (dist > 17.5f) {
            showToast("Too Far Away!", "Sprint or hit a cyan Speed-Flux pad to chase ${GameCatalog.getSpecies(target.speciesId).name}!")
            return
        }
        // Face target & toss spinning 3D Poké Ball!
        _trainerYawDeg.value = Math.toDegrees(atan2((target.x - tx).toDouble(), (target.y - tz).toDouble())).toFloat()
        throwAnimTimer = 0.45f
        val ty = WorldTerrain.heightAt(_currentBiome.value, target.x, target.y).coerceAtLeast(WorldTerrain.WATER_LEVEL) + 1.0f
        _thrownBall.value = ThrownBall3D(
            active = true,
            startX = tx,
            startY = _trainerY.value + 1.45f,
            startZ = tz,
            targetSpawnId = target.spawnId,
            targetX = target.x,
            targetY = ty,
            targetZ = target.y,
            progress = 0f,
            ballType = BallType.POKE_BALL
        )
        sound.playThrow()
    }

    fun claimTreasure(treasure: DungeonTreasure) {
        if (treasure.id in _openedTreasureIds.value) return
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        _openedTreasureIds.value = _openedTreasureIds.value + treasure.id
        _activeModal.value = GameModal.None
        viewModelScope.launch {
            val newStones = if (treasure.stoneRewardId != null && treasure.stoneRewardId !in profile.megaStones) {
                profile.megaStones + treasure.stoneRewardId
            } else profile.megaStones
            repository.updateProfileFields(
                currentUserId,
                mapOf("greatBalls" to (profile.greatBalls + treasure.rewardBalls).coerceAtMost(9999))
            )
            grantTrainerRewards(
                profile = profile,
                xpGain = treasure.rewardXp,
                coinGain = treasure.rewardCoins,
                updatedStones = newStones
            )
            sound.playMegaIslandFanfare()
            val stoneNote = if (treasure.stoneRewardId != null) " • Mega Stone Found!" else ""
            showToast("Treasure Unlocked!", "+${treasure.rewardCoins}c • +${treasure.rewardBalls} Great Balls$stoneNote", isGold = true)
        }
    }

    fun openCatchForSpawn(spawn: WildSpawn) {
        val species = GameCatalog.getSpecies(spawn.speciesId)
        markSpeciesSeen(species.id, spawn.shiny)
        if (spawn.isBoss) {
            _activeModal.value = GameModal.RealTimeBattle(
                enemySpeciesId = species.id,
                enemyLevel = spawn.level + 6,
                enemyShiny = spawn.shiny,
                isBossRaid = true,
                rewardStoneId = species.megaStoneId ?: "tyranitarite",
                weather = _weather.value
            )
            sound.playMegaEvolution()
        } else {
            if (spawn.shiny) sound.playShinySparkle() else sound.playSelect()
            _activeModal.value = GameModal.WildCatch(spawn)
        }
    }

    fun challengeNearestWildBattle() {
        val tx = _trainerX.value
        val tz = _trainerZ.value
        val target = _spawns.value.minByOrNull { hypot(it.x - tx, it.y - tz) }
        val sp = target?.let { GameCatalog.getSpecies(it.speciesId) } ?: GameCatalog.getSpecies(448)
        _activeModal.value = GameModal.RealTimeBattle(
            enemySpeciesId = sp.id,
            enemyLevel = target?.level ?: 8,
            enemyShiny = target?.shiny ?: false,
            isWildWeakening = target != null,
            linkedSpawn = target,
            weather = _weather.value
        )
        sound.playAttackHit(true)
    }

    fun challengeCloudTrainer(entry: LeaderboardEntry) {
        val samplePool = listOf(448, 248, 181, 646, 647, 143)
        val enemyId = samplePool[entry.trainerName.hashCode().and(0x7FFFFFFF) % samplePool.size]
        _activeModal.value = GameModal.RealTimeBattle(
            enemySpeciesId = enemyId,
            enemyLevel = entry.trainerLevel.toInt().coerceIn(5, 50),
            enemyShiny = entry.shinyCount > 0,
            opponentLabel = "Trainer ${entry.trainerName}",
            weather = _weather.value
        )
        sound.playMegaEvolution()
    }

    fun startTournamentRound(cup: TournamentCupDef) {
        val cleared = _tournamentProgress.value[cup.id] ?: 0
        if (cleared >= cup.rounds.size) {
            showToast("Cup Champion!", "You already conquered ${cup.title} — replay from Round 1!", isGold = true)
            _tournamentProgress.value = _tournamentProgress.value + (cup.id to 0)
        }
        val roundIdx = (_tournamentProgress.value[cup.id] ?: 0).coerceIn(0, cup.rounds.lastIndex)
        val round = cup.rounds[roundIdx]
        val profile = (profileState.value as? UiState.Success)?.data
        val trainerLv = profile?.trainerLevel?.toInt() ?: 1
        _activeModal.value = GameModal.RealTimeBattle(
            enemySpeciesId = round.enemySpeciesId,
            enemyLevel = (trainerLv + round.levelOffset).coerceIn(4, 55),
            enemyShiny = round.roundNumber == 3,
            isBossRaid = round.roundNumber == 3,
            rewardStoneId = if (round.roundNumber == 3) cup.stoneRewardId else null,
            opponentLabel = "${cup.title} • R${round.roundNumber} ${round.opponentName}",
            tournamentCupId = cup.id,
            tournamentRound = round.roundNumber,
            weather = round.weather
        )
        sound.playMegaEvolution()
    }

    // ---------------- Starter & Progression Actions ----------------

    fun chooseStarter(species: PokemonSpecies) {
        if (_isSaving.value) return
        _isSaving.value = true
        viewModelScope.launch {
            val starterDocId = "starter_${species.id}"
            val pRes = repository.createInitialProfile(
                userId = currentUserId,
                displayName = defaultTrainerName,
                starterSpecies = species,
                starterDocId = starterDocId
            )
            if (pRes.isSuccess) {
                repository.addCreature(
                    userId = currentUserId,
                    docId = starterDocId,
                    species = species,
                    level = 5,
                    shiny = false,
                    inTeam = true,
                    biomeCaught = "Grass Island"
                )
                repository.upsertPokedex(
                    userId = currentUserId,
                    speciesId = species.id,
                    existing = null,
                    seen = true,
                    caught = true,
                    shinySeen = false,
                    shinyCaught = false,
                    megaSeen = false,
                    incrementCatch = true
                )
                syncLeaderboardNow(trainerLevel = 1, battleWins = 0, duelWins = 0, pokedexCount = 1, shinyCount = 0)
                sound.playCatchFanfare()
                showToast("Partner Joined!", "${species.name} is ready to explore 3D Grass Island!", isGold = true)
                _activeModal.value = GameModal.None
            } else {
                showToast("Cloud Save Issue", "Could not create trainer profile. Please retry.")
            }
            _isSaving.value = false
        }
    }

    private fun markSpeciesSeen(speciesId: Int, shiny: Boolean) {
        viewModelScope.launch {
            val existing = (pokedexState.value as? UiState.Success)?.data?.firstOrNull { it.speciesId.toInt() == speciesId }
            repository.upsertPokedex(
                userId = currentUserId,
                speciesId = speciesId,
                existing = existing,
                seen = true,
                caught = existing?.caught ?: false,
                shinySeen = shiny,
                shinyCaught = existing?.shinyCaught ?: false,
                megaSeen = existing?.megaSeen ?: false,
                incrementCatch = false
            )
        }
    }

    fun consumeBall(ballType: BallType) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val field = when (ballType) {
            BallType.POKE_BALL -> "pokeBalls" to (profile.pokeBalls - 1).coerceAtLeast(0)
            BallType.GREAT_BALL -> "greatBalls" to (profile.greatBalls - 1).coerceAtLeast(0)
            BallType.ULTRA_BALL -> "ultraBalls" to (profile.ultraBalls - 1).coerceAtLeast(0)
            BallType.MASTER_BALL -> "masterBalls" to (profile.masterBalls - 1).coerceAtLeast(0)
        }
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf(field.first to field.second))
        }
    }

    fun completeCatch(spawn: WildSpawn) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val creatures = (creaturesState.value as? UiState.Success)?.data.orEmpty()
        val species = GameCatalog.getSpecies(spawn.speciesId)
        val existingDex = (pokedexState.value as? UiState.Success)?.data?.firstOrNull { it.speciesId.toInt() == species.id }
        val inTeam = creatures.count { it.inTeam } < 6
        val docId = "mon_${species.id}_${System.currentTimeMillis() % 100000}"

        _spawns.value = _spawns.value.filterNot { it.spawnId == spawn.spawnId }
        if (_spawns.value.size < 5) populateBiomeSpawns(_currentBiome.value)

        val xpGain = species.rarity.xpReward + (if (spawn.shiny) 500 else 0) + (if (existingDex?.caught != true) 160 else 0)
        val coinGain = 60 + species.rarity.stars * 25 + (if (spawn.shiny) 200 else 0)

        // Show detailed post-catch info card!
        _activeModal.value = GameModal.CatchSummary(
            species = species,
            level = spawn.level,
            shiny = spawn.shiny,
            xpGain = xpGain,
            coinGain = coinGain,
            addedToTeam = inTeam
        )

        viewModelScope.launch {
            repository.addCreature(
                userId = currentUserId,
                docId = docId,
                species = species,
                level = spawn.level,
                shiny = spawn.shiny,
                inTeam = inTeam,
                biomeCaught = _currentBiome.value.title
            )
            repository.upsertPokedex(
                userId = currentUserId,
                speciesId = species.id,
                existing = existingDex,
                seen = true,
                caught = true,
                shinySeen = spawn.shiny,
                shinyCaught = spawn.shiny,
                megaSeen = false,
                incrementCatch = true
            )
            grantTrainerRewards(
                profile = profile,
                xpGain = xpGain,
                coinGain = coinGain,
                extraCatches = 1,
                extraShinies = if (spawn.shiny) 1 else 0
            )
            advanceQuest("catch_3", 1)
            if (spawn.shiny) advanceQuest("shiny_1", 1)
        }
    }

    fun startBattleFromCatch(spawn: WildSpawn) {
        _activeModal.value = GameModal.RealTimeBattle(
            enemySpeciesId = spawn.speciesId,
            enemyLevel = spawn.level,
            enemyShiny = spawn.shiny,
            isWildWeakening = true,
            linkedSpawn = spawn
        )
    }

    fun onRealTimeBattleWon(
        battle: GameModal.RealTimeBattle,
        usedMega: Boolean
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val partner = getActivePartner()
        val enemySpecies = GameCatalog.getSpecies(battle.enemySpeciesId)

        viewModelScope.launch {
            if (partner != null) {
                val newLevel = (partner.level + 1).coerceAtMost(100)
                repository.updateCreatureFields(
                    currentUserId,
                    partner.id,
                    mapOf(
                        "level" to newLevel,
                        "wins" to (partner.wins + 1),
                        "friendship" to (partner.friendship + 6).coerceAtMost(255),
                        "maxHp" to (partner.maxHp + 8).coerceAtMost(9999),
                        "attackStat" to (partner.attackStat + 4).coerceAtMost(999),
                        "megaUnlocked" to (partner.megaUnlocked || usedMega)
                    )
                )
            }
            if (usedMega && partner != null) {
                val dex = (pokedexState.value as? UiState.Success)?.data?.firstOrNull { it.speciesId == partner.speciesId }
                repository.upsertPokedex(
                    currentUserId, partner.speciesId.toInt(), dex,
                    seen = true, caught = true, shinySeen = false, shinyCaught = false,
                    megaSeen = true, incrementCatch = false
                )
            }
            val newStones = if (battle.rewardStoneId != null && battle.rewardStoneId !in profile.megaStones) {
                profile.megaStones + battle.rewardStoneId
            } else profile.megaStones

            val xpGain = if (battle.isBossRaid) 1600 else 280 + enemySpecies.rarity.stars * 50
            val coinGain = if (battle.isBossRaid) 700 else 130
            grantTrainerRewards(
                profile = profile,
                xpGain = xpGain,
                coinGain = coinGain,
                extraBattleWins = 1,
                updatedStones = newStones
            )
            advanceQuest("battle_2", 1)
            if (battle.isBossRaid) {
                advanceQuest("mega_guardian", 1)
                _coopEventClears.value = _coopEventClears.value + 1
                syncPresenceNow()
            }

            if (battle.tournamentCupId != null && battle.tournamentRound > 0) {
                val cup = GameCatalog.tournamentCups.firstOrNull { it.id == battle.tournamentCupId }
                val prev = _tournamentProgress.value[battle.tournamentCupId] ?: 0
                val next = maxOf(prev, battle.tournamentRound)
                _tournamentProgress.value = _tournamentProgress.value + (battle.tournamentCupId to next)
                if (cup != null && battle.tournamentRound >= cup.rounds.size) {
                    grantTrainerRewards(
                        profile = profile,
                        xpGain = cup.xpReward,
                        coinGain = cup.coinReward,
                        updatedStones = newStones
                    )
                    sound.playMegaIslandFanfare()
                    _activeModal.value = GameModal.None
                    showToast("${cup.title} Champion!", "+${cup.xpReward} XP • +${cup.coinReward} Coins!", isGold = true)
                    return@launch
                }
            }

            if (battle.isWildWeakening && battle.linkedSpawn != null) {
                _activeModal.value = GameModal.WildCatch(battle.linkedSpawn.copy(hpFraction = 0.25f))
                showToast("Weakened!", "Catch rate boosted! Throw a Poké Ball!", isGold = true)
            } else {
                _activeModal.value = GameModal.None
                val stoneMsg = if (battle.rewardStoneId != null && battle.rewardStoneId !in profile.megaStones) {
                    " • Found ${GameCatalog.megaStones.firstOrNull { it.id == battle.rewardStoneId }?.name ?: "Mega Stone"}!"
                } else ""
                showToast("Victory!", "+$xpGain XP • +$coinGain Coins$stoneMsg", isGold = battle.isBossRaid)
            }
        }
    }

    fun onDuelWon() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            grantTrainerRewards(profile = profile, xpGain = 420, coinGain = 220, extraDuelWins = 1)
            advanceQuest("duel_1", 1)
            _activeModal.value = GameModal.None
            showToast("Duel Victory!", "+420 XP • +220 Coins", isGold = true)
        }
    }

    private suspend fun grantTrainerRewards(
        profile: TrainerProfile,
        xpGain: Int,
        coinGain: Int,
        extraCatches: Int = 0,
        extraShinies: Int = 0,
        extraBattleWins: Int = 0,
        extraDuelWins: Int = 0,
        updatedStones: List<String>? = null
    ) {
        val newXp = profile.xp + xpGain
        val oldLvl = profile.trainerLevel.toInt()
        val newLvl = GameCatalog.levelFromXp(newXp).coerceAtLeast(oldLvl)
        // Mega Stone Island unlocks at Trainer Level 45!
        val crossedMega = oldLvl < 45 && newLvl >= 45 && !profile.megaIslandUnlocked

        val fields = mutableMapOf<String, Any>(
            "xp" to newXp,
            "trainerLevel" to newLvl.toLong(),
            "coins" to (profile.coins + coinGain).coerceAtMost(10_000_000L),
            "totalCatches" to (profile.totalCatches + extraCatches),
            "totalShinies" to (profile.totalShinies + extraShinies),
            "battleWins" to (profile.battleWins + extraBattleWins),
            "duelWins" to (profile.duelWins + extraDuelWins),
            "megaIslandUnlocked" to (profile.megaIslandUnlocked || newLvl >= 45)
        )
        if (updatedStones != null) {
            fields["megaStones"] = updatedStones.take(20)
        }
        if (newLvl > oldLvl) {
            fields["pokeBalls"] = (profile.pokeBalls + 5).coerceAtMost(9999)
            fields["greatBalls"] = (profile.greatBalls + 2).coerceAtMost(9999)
            if (newLvl >= 10) fields["ultraBalls"] = (profile.ultraBalls + 1).coerceAtMost(9999)
            if (newLvl == 25 || newLvl == 45 || newLvl == 50) {
                fields["masterBalls"] = (profile.masterBalls + 1).coerceAtMost(999)
            }
            sound.playLevelUp()
            showToast("LEVEL UP! Lv $newLvl", "Earned bonus Poké Balls!", isGold = true)
        }
        repository.updateProfileFields(currentUserId, fields)

        if (crossedMega) {
            sound.playMegaIslandFanfare()
            _activeModal.value = GameModal.MegaIslandCinematic
        }

        val dexCount = (pokedexState.value as? UiState.Success)?.data?.count { it.caught } ?: 1
        syncLeaderboardNow(
            trainerLevel = newLvl,
            battleWins = (profile.battleWins + extraBattleWins).toInt(),
            duelWins = (profile.duelWins + extraDuelWins).toInt(),
            pokedexCount = dexCount,
            shinyCount = (profile.totalShinies + extraShinies).toInt()
        )
    }

    private suspend fun advanceQuest(questKey: String, delta: Int) {
        val def = GameCatalog.quests.firstOrNull { it.key == questKey } ?: return
        val existing = (questsState.value as? UiState.Success)?.data?.firstOrNull { it.questKey == questKey }
        if (existing?.claimed == true) return
        val next = ((existing?.progress?.toInt() ?: 0) + delta).coerceAtMost(def.target)
        repository.upsertQuest(currentUserId, def, existing, next)
    }

    fun claimQuest(def: QuestDef) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val existing = (questsState.value as? UiState.Success)?.data?.firstOrNull { it.questKey == def.key } ?: return
        if (!existing.completed || existing.claimed) return
        viewModelScope.launch {
            repository.upsertQuest(currentUserId, def, existing, existing.progress.toInt(), claimed = true)
            val newStones = if (def.stoneRewardId != null && def.stoneRewardId !in profile.megaStones) {
                profile.megaStones + def.stoneRewardId
            } else profile.megaStones
            repository.updateProfileFields(
                currentUserId,
                mapOf("greatBalls" to (profile.greatBalls + def.ballReward).coerceAtMost(9999))
            )
            grantTrainerRewards(profile, def.xpReward, def.coinReward, updatedStones = newStones)
            sound.playCatchFanfare()
            showToast("Quest Claimed!", "+${def.xpReward} XP • +${def.coinReward} Coins", isGold = true)
        }
    }

    // ---------------- Training, Team, Evolution & Shop ----------------

    fun trainCreature(creature: CaughtCreature, mode: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val fields = when (mode) {
                "feed" -> mapOf(
                    "friendship" to (creature.friendship + 15).coerceAtMost(255),
                    "maxHp" to (creature.maxHp + 6).coerceAtMost(9999)
                )
                "play" -> mapOf(
                    "friendship" to (creature.friendship + 20).coerceAtMost(255),
                    "speedStat" to (creature.speedStat + 3).coerceAtMost(999)
                )
                else -> mapOf(
                    "attackStat" to (creature.attackStat + 5).coerceAtMost(999),
                    "defenseStat" to (creature.defenseStat + 3).coerceAtMost(999),
                    "level" to (creature.level + 1).coerceAtMost(100)
                )
            }
            repository.updateCreatureFields(currentUserId, creature.id, fields)
            advanceQuest("train_5", 1)
            grantTrainerRewards(profile, xpGain = 70, coinGain = 20)
            sound.playSelect()
            val spName = GameCatalog.getSpecies(creature.speciesId.toInt()).name
            showToast("$spName Trained!", when (mode) {
                "feed" -> "Friendship +15 & HP boosted!"
                "play" -> "Friendship +20 & Speed boosted!"
                else -> "Level Up! Attack & Defense boosted!"
            })
        }
    }

    fun evolveCreature(creature: CaughtCreature) {
        val from = GameCatalog.getSpecies(creature.speciesId.toInt())
        val targetId = from.evolveToId ?: return
        val to = GameCatalog.getSpecies(targetId)
        viewModelScope.launch {
            repository.updateCreatureFields(
                currentUserId,
                creature.id,
                mapOf(
                    "speciesId" to to.id.toLong(),
                    "nickname" to to.name,
                    "level" to (creature.level + 2).coerceAtMost(100),
                    "maxHp" to (to.baseHp * 1.45).toLong(),
                    "attackStat" to (to.baseAttack * 1.45).toLong(),
                    "defenseStat" to (to.baseDefense * 1.45).toLong(),
                    "speedStat" to (to.baseSpeed * 1.45).toLong()
                )
            )
            val existingDex = (pokedexState.value as? UiState.Success)?.data?.firstOrNull { it.speciesId == to.id.toLong() }
            repository.upsertPokedex(
                currentUserId, to.id, existingDex,
                seen = true, caught = true, shinySeen = creature.shiny, shinyCaught = creature.shiny,
                megaSeen = false, incrementCatch = true
            )
            sound.playMegaEvolution()
            _activeModal.value = GameModal.EvolutionCinematic(from, to, creature.shiny)
        }
    }

    fun toggleInTeam(creature: CaughtCreature) {
        val list = (creaturesState.value as? UiState.Success)?.data.orEmpty()
        val currentTeamCount = list.count { it.inTeam }
        if (!creature.inTeam && currentTeamCount >= 6) {
            showToast("Team Full", "Keep up to 6 partners in your active squad.")
            return
        }
        if (creature.inTeam && currentTeamCount <= 1) {
            showToast("Need 1 Partner", "At least one Pokémon must stay in your active squad.")
            return
        }
        viewModelScope.launch {
            repository.updateCreatureFields(currentUserId, creature.id, mapOf("inTeam" to !creature.inTeam))
            sound.playSelect()
        }
    }

    fun setActivePartner(creature: CaughtCreature) {
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("activePartnerId" to creature.id))
            sound.playSelect()
            val spName = GameCatalog.getSpecies(creature.speciesId.toInt()).name
            showToast("Partner Switched", "$spName is now walking beside you!")
        }
    }

    fun buyBalls(ballType: BallType, qty: Int = 5) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val totalCost = ballType.cost * qty
        if (totalCost <= 0 || profile.coins < totalCost) {
            showToast("Not Enough Coins", "Need $totalCost PokéCoins. Win battles or catch Pokémon!")
            return
        }
        val fieldKey = when (ballType) {
            BallType.POKE_BALL -> "pokeBalls" to (profile.pokeBalls + qty)
            BallType.GREAT_BALL -> "greatBalls" to (profile.greatBalls + qty)
            BallType.ULTRA_BALL -> "ultraBalls" to (profile.ultraBalls + qty)
            BallType.MASTER_BALL -> return
        }
        viewModelScope.launch {
            repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "coins" to (profile.coins - totalCost),
                    fieldKey.first to fieldKey.second.coerceAtMost(9999)
                )
            )
            sound.playCatchFanfare()
            showToast("Restocked!", "+$qty ${ballType.label}s added to bag.")
        }
    }

    fun updateTrainerLook(hair: Int? = null, outfit: Int? = null, cap: Int? = null, throwStyle: Int? = null) {
        val map = mutableMapOf<String, Any>()
        hair?.let { map["hairStyle"] = it.toLong() }
        outfit?.let { map["outfitColor"] = it.toLong() }
        cap?.let { map["capColor"] = it.toLong() }
        throwStyle?.let { map["throwStyle"] = it.toLong() }
        if (map.isEmpty()) return
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, map)
            sound.playSelect()
        }
    }

    fun updateTrainerName(newName: String) {
        val cleaned = newName.trim().take(32)
        if (cleaned.isEmpty()) {
            showToast("Invalid Name", "Trainer name cannot be empty.")
            return
        }
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val result = repository.updateProfileFields(currentUserId, mapOf("displayName" to cleaned))
            if (result.isSuccess) {
                val pokedexCount = (pokedexState.value as? UiState.Success)?.data?.count { it.caught } ?: 0
                repository.syncLeaderboard(
                    userId = currentUserId,
                    trainerName = cleaned,
                    trainerLevel = profile.trainerLevel.toInt(),
                    battleWins = profile.battleWins.toInt(),
                    duelWins = profile.duelWins.toInt(),
                    pokedexCount = pokedexCount,
                    shinyCount = profile.totalShinies.toInt(),
                    isUpdate = true
                )
                sound.playSelect()
                showToast("Trainer Name Updated", "You are now known as $cleaned!", isGold = true)
            } else {
                showToast("Rename Failed", "Could not update trainer name right now.")
            }
        }
    }

    fun updateAppearance(
        gender: TrainerGender? = null,
        skinToneIdx: Int? = null,
        eyeColorIdx: Int? = null,
        hairCutIdx: Int? = null,
        outfitStyleIdx: Int? = null
    ) {
        val next = _appearance.value.copy(
            gender = gender ?: _appearance.value.gender,
            skinToneIdx = skinToneIdx ?: _appearance.value.skinToneIdx,
            eyeColorIdx = eyeColorIdx ?: _appearance.value.eyeColorIdx,
            hairCutIdx = hairCutIdx ?: _appearance.value.hairCutIdx,
            outfitStyleIdx = outfitStyleIdx ?: _appearance.value.outfitStyleIdx
        )
        _appearance.value = next
        appearanceStore?.save(currentUserId, next)
        sound.playSelect()
    }

    fun unlockExpeditionStone(stone: MegaStoneDef) {
        _activeModal.value = GameModal.RealTimeBattle(
            enemySpeciesId = stone.speciesId,
            enemyLevel = stone.guardianLevel,
            enemyShiny = false,
            isBossRaid = true,
            rewardStoneId = stone.id,
            weather = _weather.value
        )
        sound.playMegaEvolution()
    }

    // ---------------- Elemental Egg Incubation ----------------

    private fun advanceEggSteps(deltaMeters: Float) {
        val current = _eggs.value
        val remaining = mutableListOf<ElementalEgg>()
        val hatched = mutableListOf<ElementalEgg>()
        for (egg in current) {
            val next = egg.stepsWalked + deltaMeters
            if (next >= egg.targetSteps) hatched.add(egg) else remaining.add(egg.copy(stepsWalked = next))
        }
        _eggs.value = remaining
        if (hatched.isNotEmpty()) {
            hatched.forEach { egg -> hatchEgg(egg) }
        }
    }

    private fun hatchEgg(egg: ElementalEgg) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val creatures = (creaturesState.value as? UiState.Success)?.data.orEmpty()
        val sp = GameCatalog.getSpecies(egg.speciesId)
        val shiny = Random.nextFloat() < 0.20f
        val docId = "egg_${sp.id}_${System.currentTimeMillis() % 100000}"
        val inTeam = creatures.count { it.inTeam } < 6
        viewModelScope.launch {
            repository.addCreature(
                userId = currentUserId,
                docId = docId,
                species = sp,
                level = 5,
                shiny = shiny,
                inTeam = inTeam,
                biomeCaught = "${egg.biome.title} Egg"
            )
            val existingDex = (pokedexState.value as? UiState.Success)?.data?.firstOrNull { it.speciesId.toInt() == sp.id }
            repository.upsertPokedex(
                userId = currentUserId,
                speciesId = sp.id,
                existing = existingDex,
                seen = true,
                caught = true,
                shinySeen = shiny,
                shinyCaught = shiny,
                megaSeen = false,
                incrementCatch = true
            )
            grantTrainerRewards(profile, xpGain = 260, coinGain = 150, extraCatches = 1, extraShinies = if (shiny) 1 else 0)
            sound.playCatchFanfare()
            showToast("Egg Hatched!", "${if (shiny) "Shiny " else ""}${sp.name} joined your collection!", isGold = true)
        }
    }

    // ---------------- Cloud Pokémon Trading Board & Co-Op Presence ----------------

    fun postTradeListing(creature: CaughtCreature, wantedType: PokemonType) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val creatures = (creaturesState.value as? UiState.Success)?.data.orEmpty()
        if (creatures.size <= 1 || creature.id == profile.activePartnerId) {
            showToast("Cannot Trade Partner", "Keep your active partner or catch a spare Pokémon first.")
            return
        }
        val tradeId = "trade_${currentUserId.take(6)}_${System.currentTimeMillis()}"
        viewModelScope.launch {
            val res = repository.createTradeListing(tradeId, profile.displayName, creature, wantedType)
            if (res.isSuccess) {
                repository.deleteCreature(currentUserId, creature.id)
                sound.playSelect()
                val spName = GameCatalog.getSpecies(creature.speciesId.toInt()).name
                showToast("Listed for Trade!", "$spName posted asking for ${wantedType.label}-type.", isGold = true)
            } else {
                showToast("Trade Post Failed", "Could not list trade right now.")
            }
        }
    }

    fun acceptTrade(listing: TradeListing, offerCreature: CaughtCreature) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val creatures = (creaturesState.value as? UiState.Success)?.data.orEmpty()
        if (listing.sellerUid == currentUserId) {
            showToast("Your Listing", "Wait for another Trainer to accept this offer.")
            return
        }
        if (creatures.size <= 1 || offerCreature.id == profile.activePartnerId) {
            showToast("Cannot Offer Partner", "Choose a spare Pokémon to trade.")
            return
        }
        viewModelScope.launch {
            val res = repository.acceptTradeListing(listing.id, profile.displayName, offerCreature)
            if (res.isSuccess) {
                // Buyer swaps immediately into seller's offered species
                val receivedSp = GameCatalog.getSpecies(listing.offeredSpeciesId.toInt())
                val docId = "trd_${receivedSp.id}_${System.currentTimeMillis() % 100000}"
                repository.deleteCreature(currentUserId, offerCreature.id)
                repository.addCreature(
                    userId = currentUserId,
                    docId = docId,
                    species = receivedSp,
                    level = listing.offeredLevel.toInt(),
                    shiny = listing.offeredShiny,
                    inTeam = false,
                    biomeCaught = "Guild Trade"
                )
                val existingDex = (pokedexState.value as? UiState.Success)?.data?.firstOrNull { it.speciesId == listing.offeredSpeciesId }
                repository.upsertPokedex(
                    currentUserId, receivedSp.id, existingDex,
                    seen = true, caught = true, shinySeen = listing.offeredShiny, shinyCaught = listing.offeredShiny,
                    megaSeen = false, incrementCatch = true
                )
                sound.playCatchFanfare()
                showToast("Trade Accepted!", "Received ${receivedSp.name} from ${listing.sellerName}!", isGold = true)
            } else {
                showToast("Trade Failed", "Listing may no longer be open.")
            }
        }
    }

    fun completeTrade(listing: TradeListing) {
        if (listing.sellerUid != currentUserId || listing.status != "ACCEPTED") return
        viewModelScope.launch {
            val res = repository.updateTradeStatus(listing.id, "COMPLETED")
            if (res.isSuccess) {
                val receivedSp = GameCatalog.getSpecies(listing.buyerSpeciesId.toInt())
                val docId = "trd_${receivedSp.id}_${System.currentTimeMillis() % 100000}"
                repository.addCreature(
                    userId = currentUserId,
                    docId = docId,
                    species = receivedSp,
                    level = listing.buyerLevel.toInt().coerceAtLeast(1),
                    shiny = listing.buyerShiny,
                    inTeam = false,
                    biomeCaught = "Guild Trade"
                )
                sound.playMegaIslandFanfare()
                showToast("Trade Claimed!", "Received ${receivedSp.name} from ${listing.buyerName}!", isGold = true)
            }
        }
    }

    fun cancelTrade(listing: TradeListing) {
        if (listing.sellerUid != currentUserId || listing.status != "OPEN") return
        viewModelScope.launch {
            val res = repository.updateTradeStatus(listing.id, "CANCELLED")
            if (res.isSuccess) {
                val returnedSp = GameCatalog.getSpecies(listing.offeredSpeciesId.toInt())
                val docId = "ret_${returnedSp.id}_${System.currentTimeMillis() % 100000}"
                repository.addCreature(
                    userId = currentUserId,
                    docId = docId,
                    species = returnedSp,
                    level = listing.offeredLevel.toInt().coerceAtLeast(1),
                    shiny = listing.offeredShiny,
                    inTeam = false,
                    biomeCaught = "Trade Refund"
                )
                showToast("Trade Cancelled", "${returnedSp.name} returned to your vault.")
            }
        }
    }

    fun syncPresenceNow() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.syncCoopPresence(
                userId = currentUserId,
                trainerName = profile.displayName,
                trainerLevel = profile.trainerLevel.toInt(),
                biome = _currentBiome.value,
                weather = _weather.value,
                eventClears = _coopEventClears.value
            )
        }
    }

    private fun syncLeaderboardNow(
        trainerLevel: Int,
        battleWins: Int,
        duelWins: Int,
        pokedexCount: Int,
        shinyCount: Int
    ) {
        val profile = (profileState.value as? UiState.Success)?.data
        val name = profile?.displayName ?: defaultTrainerName
        viewModelScope.launch {
            repository.syncLeaderboard(
                userId = currentUserId,
                trainerName = name,
                trainerLevel = trainerLevel,
                battleWins = battleWins,
                duelWins = duelWins,
                pokedexCount = pokedexCount,
                shinyCount = shinyCount,
                isUpdate = true
            )
        }
    }

    fun getActivePartner(): CaughtCreature? {
        val profile = (profileState.value as? UiState.Success)?.data
        val creatures = (creaturesState.value as? UiState.Success)?.data.orEmpty()
        return creatures.firstOrNull { it.id == profile?.activePartnerId }
            ?: creatures.firstOrNull { it.inTeam }
            ?: creatures.firstOrNull()
    }

    companion object {
        private const val TAG = "GameViewModel"
    }
}

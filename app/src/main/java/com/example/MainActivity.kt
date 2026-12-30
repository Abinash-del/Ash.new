package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.*
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PokeRealmTheme {
                PokeRealmRoot()
            }
        }
    }
}

@Composable
private fun PokeRealmRoot() {
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        val uid = user.uid
        val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Ranger"
        key(uid) {
            PokeRealmShell(currentUserId = uid, defaultTrainerName = displayName)
        }
    }
}

@Composable
private fun PokeRealmShell(
    currentUserId: String,
    defaultTrainerName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val viewModel: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GameViewModel(
                    repository = GameRepository(db),
                    currentUserId = currentUserId,
                    defaultTrainerName = defaultTrainerName,
                    appearanceStore = TrainerAppearanceStore(app)
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val creaturesState by viewModel.creaturesState.collectAsStateWithLifecycle()
    val pokedexState by viewModel.pokedexState.collectAsStateWithLifecycle()
    val questsState by viewModel.questsState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()

    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val activeModal by viewModel.activeModal.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val quality by viewModel.graphicsQuality.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val biome by viewModel.currentBiome.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val timeOfDay by viewModel.timeOfDay.collectAsStateWithLifecycle()
    val trainerX by viewModel.trainerX.collectAsStateWithLifecycle()
    val trainerZ by viewModel.trainerZ.collectAsStateWithLifecycle()
    val trainerY by viewModel.trainerY.collectAsStateWithLifecycle()
    val trainerYawDeg by viewModel.trainerYawDeg.collectAsStateWithLifecycle()
    val trainerAction by viewModel.trainerAction.collectAsStateWithLifecycle()
    val partnerX by viewModel.partnerX.collectAsStateWithLifecycle()
    val partnerZ by viewModel.partnerZ.collectAsStateWithLifecycle()
    val cameraYawDeg by viewModel.cameraYawDeg.collectAsStateWithLifecycle()
    val cameraPitchDeg by viewModel.cameraPitchDeg.collectAsStateWithLifecycle()
    val cameraDistance by viewModel.cameraDistance.collectAsStateWithLifecycle()
    val spawns by viewModel.spawns.collectAsStateWithLifecycle()
    val treasures by viewModel.treasures.collectAsStateWithLifecycle()
    val openedTreasureIds by viewModel.openedTreasureIds.collectAsStateWithLifecycle()
    val speedFluxPads by viewModel.speedFluxPads.collectAsStateWithLifecycle()
    val thrownBall by viewModel.thrownBall.collectAsStateWithLifecycle()
    val dustPuffs by viewModel.dustPuffs.collectAsStateWithLifecycle()
    val impactFlashes by viewModel.impactFlashes.collectAsStateWithLifecycle()
    val appearance by viewModel.appearance.collectAsStateWithLifecycle()
    val sneakMode by viewModel.sneakMode.collectAsStateWithLifecycle()
    val speedBoostActive by viewModel.speedBoostActive.collectAsStateWithLifecycle()
    val allSpecies by viewModel.allSpecies.collectAsStateWithLifecycle()
    val dexSyncStatus by viewModel.dexSyncStatus.collectAsStateWithLifecycle()
    val radarPulse by viewModel.radarPulse.collectAsStateWithLifecycle()
    val weatherCycleIndex by viewModel.weatherCycleIndex.collectAsStateWithLifecycle()
    val underwater by viewModel.underwater.collectAsStateWithLifecycle()
    val inCave by viewModel.inCave.collectAsStateWithLifecycle()
    val useArticulatedRigs by viewModel.useArticulatedRigs.collectAsStateWithLifecycle()
    val eggs by viewModel.eggs.collectAsStateWithLifecycle()
    val tournamentProgress by viewModel.tournamentProgress.collectAsStateWithLifecycle()
    val tradeListingsState by viewModel.tradeListingsState.collectAsStateWithLifecycle()
    val coopPresenceState by viewModel.coopPresenceState.collectAsStateWithLifecycle()

    val creatures = (creaturesState as? UiState.Success)?.data.orEmpty()
    val pokedex = (pokedexState as? UiState.Success)?.data.orEmpty()
    val quests = (questsState as? UiState.Success)?.data.orEmpty()
    val leaderboard = (leaderboardState as? UiState.Success)?.data.orEmpty()
    val tradeListings = (tradeListingsState as? UiState.Success)?.data.orEmpty()
    val coopPresence = (coopPresenceState as? UiState.Success)?.data.orEmpty()

    when (val ps = profileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize().background(CanopyDeep),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                    Spacer(Modifier.height(12.dp))
                    Text("Loading 3D Adventure...", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier.fillMaxSize().background(CanopyDeep).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Cloud Sync Error", style = MaterialTheme.typography.headlineMedium, color = CoralFlame)
                    Text(ps.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Button(
                        onClick = { signOutUser(context, scope) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = EmeraldOnPrimary)
                    ) {
                        Text("Switch Account")
                    }
                }
            }
        }
        is UiState.Success -> {
            val profile = ps.data
            if (profile == null) {
                StarterScreen(
                    isSaving = isSaving,
                    onConfirmStarter = { viewModel.chooseStarter(it) }
                )
            } else {
                val activePartner = remember(creatures, profile.activePartnerId) {
                    creatures.firstOrNull { it.id == profile.activePartnerId }
                        ?: creatures.firstOrNull { it.inTeam }
                        ?: creatures.firstOrNull()
                }

                Box(modifier = Modifier.fillMaxSize().background(CanopyDeep)) {
                    Scaffold(
                        containerColor = CanopyDeep,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            if (activeModal is GameModal.None || activeModal is GameModal.BiomePicker) {
                                NavigationBar(
                                    containerColor = CanopyBase,
                                    tonalElevation = 0.dp,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    GameTab.entries.forEach { tab ->
                                        val selected = tab == activeTab
                                        val icon = when (tab) {
                                            GameTab.EXPLORE -> if (selected) Icons.Filled.Explore else Icons.Outlined.Explore
                                            GameTab.ARENA -> if (selected) Icons.Filled.FlashOn else Icons.Outlined.FlashOn
                                            GameTab.DEX -> if (selected) Icons.Filled.MenuBook else Icons.Outlined.MenuBook
                                            GameTab.TEAM -> if (selected) Icons.Filled.Groups else Icons.Outlined.Groups
                                            GameTab.TRAINER -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
                                        }
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(tab) },
                                            icon = { Icon(icon, contentDescription = tab.label) },
                                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = EmeraldOnPrimary,
                                                selectedTextColor = EmeraldPrimary,
                                                indicatorColor = EmeraldPrimary,
                                                unselectedIconColor = TextMuted,
                                                unselectedTextColor = TextMuted
                                            ),
                                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            when (activeTab) {
                                GameTab.EXPLORE -> ExploreScreen(
                                    profile = profile,
                                    partner = activePartner,
                                    biome = biome,
                                    weather = weather,
                                    timeOfDay = timeOfDay,
                                    quality = quality,
                                    trainerX = trainerX,
                                    trainerZ = trainerZ,
                                    trainerY = trainerY,
                                    trainerYawDeg = trainerYawDeg,
                                    trainerAction = trainerAction,
                                    partnerX = partnerX,
                                    partnerZ = partnerZ,
                                    cameraYawDeg = cameraYawDeg,
                                    cameraPitchDeg = cameraPitchDeg,
                                    cameraDistance = cameraDistance,
                                    spawns = spawns,
                                    treasures = treasures,
                                    openedTreasureIds = openedTreasureIds,
                                    speedFluxPads = speedFluxPads,
                                    thrownBall = thrownBall,
                                    dustPuffs = dustPuffs,
                                    impactFlashes = impactFlashes,
                                    appearance = appearance,
                                    sneakMode = sneakMode,
                                    speedBoostActive = speedBoostActive,
                                    totalCatalogCount = allSpecies.size.coerceAtLeast(GameCatalog.speciesList.size),
                                    radarPulse = radarPulse,
                                    underwater = underwater,
                                    inCave = inCave,
                                    useArticulatedRigs = useArticulatedRigs,
                                    eggsCount = eggs.size,
                                    isMuted = isMuted,
                                    onToggleMute = viewModel::toggleMute,
                                    onMoveInput = viewModel::setMoveInput,
                                    onOrbitCamera = viewModel::orbitCamera,
                                    onZoomCamera = viewModel::zoomCamera,
                                    onJump = viewModel::triggerJump,
                                    onToggleSneak = viewModel::toggleSneakMode,
                                    onRefreshSpawns = viewModel::refreshWildSpawns,
                                    onInteract = viewModel::interactWithNearestWorldObject,
                                    onBattleWild = viewModel::challengeNearestWildBattle,
                                    onOpenSpawn = { sp -> viewModel.throwWorldPokeBall(sp) },
                                    onOpenTreasure = { tr ->
                                        if (tr.isPuzzle) viewModel.openModal(GameModal.DungeonPuzzle(tr))
                                        else viewModel.claimTreasure(tr)
                                    },
                                    onRadarScan = viewModel::triggerRadarScan,
                                    onCycleWeather = viewModel::cycleWeather,
                                    onCycleQuality = viewModel::cycleGraphicsQuality,
                                    onOpenWorldMap = { viewModel.openModal(GameModal.BiomePicker) },
                                    onOpenLab = { viewModel.openModal(GameModal.ResearchLab) },
                                    onOpenGuild = { viewModel.openModal(GameModal.GuildTradeBoard) },
                                    onToggleRigs = viewModel::toggleArticulatedRigs
                                )
                                GameTab.ARENA -> ArenaHubScreen(
                                    profile = profile,
                                    tournamentProgress = tournamentProgress,
                                    isMuted = isMuted,
                                    onToggleMute = viewModel::toggleMute,
                                    onStartRealTime = { speciesId, lvl, boss, stoneId ->
                                        viewModel.openModal(
                                            GameModal.RealTimeBattle(
                                                enemySpeciesId = speciesId,
                                                enemyLevel = lvl,
                                                isBossRaid = boss,
                                                rewardStoneId = stoneId,
                                                weather = weather
                                            )
                                        )
                                    },
                                    onStartTournamentCup = viewModel::startTournamentRound,
                                    onStartDuel = { name ->
                                        viewModel.openModal(GameModal.DuelBoard(opponentName = name))
                                    }
                                )
                                GameTab.DEX -> PokedexScreen(
                                    profile = profile,
                                    allSpecies = allSpecies,
                                    dexSyncStatus = dexSyncStatus,
                                    pokedexEntries = pokedex,
                                    isMuted = isMuted,
                                    onToggleMute = viewModel::toggleMute,
                                    onInspectSpecies = viewModel::enrichSpeciesDetails
                                )
                                GameTab.TEAM -> TeamAndTrainingScreen(
                                    profile = profile,
                                    creatures = creatures,
                                    isMuted = isMuted,
                                    onToggleMute = viewModel::toggleMute,
                                    onTrain = viewModel::trainCreature,
                                    onEvolve = viewModel::evolveCreature,
                                    onToggleInTeam = viewModel::toggleInTeam,
                                    onSetPartner = viewModel::setActivePartner,
                                    onBuyBalls = { viewModel.buyBalls(it, 5) }
                                )
                                GameTab.TRAINER -> TrainerAndWorldScreen(
                                    profile = profile,
                                    appearance = appearance,
                                    quests = quests,
                                    leaderboard = leaderboard,
                                    isMuted = isMuted,
                                    onToggleMute = viewModel::toggleMute,
                                    onCustomize = viewModel::updateTrainerLook,
                                    onUpdateAppearance = viewModel::updateAppearance,
                                    onUpdateTrainerName = viewModel::updateTrainerName,
                                    onClaimQuest = viewModel::claimQuest,
                                    onEnterMegaIsland = { viewModel.enterBiome(Biome.MEGA_ISLAND) },
                                    onChallengeStone = viewModel::unlockExpeditionStone,
                                    onChallengeTrainer = viewModel::challengeCloudTrainer,
                                    onSignOut = { signOutUser(context, scope) }
                                )
                            }
                        }
                    }

                    // Active Full-Screen Modals & Cinematics
                    when (val modal = activeModal) {
                        is GameModal.WildCatch -> CatchScreen(
                            spawn = modal.spawn,
                            biome = biome,
                            weather = weather,
                            profile = profile,
                            sound = viewModel.sound,
                            onConsumeBall = viewModel::consumeBall,
                            onCaught = { viewModel.completeCatch(modal.spawn) },
                            onWeakenInBattle = { viewModel.startBattleFromCatch(modal.spawn) },
                            onClose = viewModel::closeModal
                        )
                        is GameModal.CatchSummary -> CatchSummaryOverlay(
                            summary = modal,
                            onDone = viewModel::closeModal
                        )
                        is GameModal.DungeonPuzzle -> DungeonPuzzleDialog(
                            treasure = modal.treasure,
                            onSolved = { viewModel.claimTreasure(modal.treasure) },
                            onDismiss = viewModel::closeModal
                        )
                        is GameModal.RealTimeBattle -> {
                            val fighter = activePartner ?: CaughtCreature(
                                id = "fallback",
                                userId = currentUserId,
                                speciesId = profile.starterId,
                                nickname = GameCatalog.getSpecies(profile.starterId.toInt()).name,
                                level = 5L
                            )
                            RealTimeBattleScreen(
                                battle = modal,
                                playerCreature = fighter,
                                profile = profile,
                                sound = viewModel.sound,
                                onVictory = { usedMega -> viewModel.onRealTimeBattleWon(modal, usedMega) },
                                onExit = viewModel::closeModal
                            )
                        }
                        is GameModal.DuelBoard -> DuelBoardScreen(
                            opponentName = modal.opponentName,
                            playerTeam = creatures.filter { it.inTeam },
                            sound = viewModel.sound,
                            onVictory = viewModel::onDuelWon,
                            onClose = viewModel::closeModal
                        )
                        is GameModal.BiomePicker -> BiomePickerDialog(
                            currentBiome = biome,
                            trainerLevel = profile.trainerLevel.toInt(),
                            weatherCycleIndex = weatherCycleIndex,
                            onSelectBiome = viewModel::enterBiome,
                            onDismiss = viewModel::closeModal
                        )
                        is GameModal.ResearchLab -> ResearchLabDialog(
                            profile = profile,
                            pokedexCount = pokedex.count { it.caught },
                            totalSpeciesCount = allSpecies.size.coerceAtLeast(GameCatalog.speciesList.size),
                            eggs = eggs,
                            useArticulatedRigs = useArticulatedRigs,
                            onToggleRigs = viewModel::toggleArticulatedRigs,
                            onDismiss = viewModel::closeModal
                        )
                        is GameModal.GuildTradeBoard -> GuildTradeBoardDialog(
                            currentUserId = currentUserId,
                            profile = profile,
                            creatures = creatures,
                            listings = tradeListings,
                            presenceList = coopPresence,
                            onPostTrade = viewModel::postTradeListing,
                            onAcceptTrade = viewModel::acceptTrade,
                            onCompleteTrade = viewModel::completeTrade,
                            onCancelTrade = viewModel::cancelTrade,
                            onDismiss = viewModel::closeModal
                        )
                        is GameModal.MegaIslandCinematic -> MegaIslandCinematicOverlay(
                            onEnterIsland = { viewModel.enterBiome(Biome.MEGA_ISLAND) },
                            onClose = viewModel::closeModal
                        )
                        is GameModal.EvolutionCinematic -> EvolutionCinematicOverlay(
                            fromSpecies = modal.fromSpecies,
                            toSpecies = modal.toSpecies,
                            shiny = modal.shiny,
                            onDone = viewModel::closeModal
                        )
                        else -> {}
                    }

                    FloatingGameToast(
                        toast = toast,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(top = 68.dp)
                    )
                }
            }
        }
    }
}

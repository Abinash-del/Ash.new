package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Egg
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.graphics.gl.ForestGlSurface
import com.example.graphics.gl.World3DSnapshot
import com.example.graphics.gl.WorldTerrain
import com.example.ui.theme.*
import kotlin.math.hypot

@Composable
fun ExploreScreen(
    profile: TrainerProfile,
    partner: CaughtCreature?,
    biome: Biome,
    weather: Weather,
    timeOfDay: TimeOfDay,
    quality: GraphicsQuality,
    trainerX: Float,
    trainerZ: Float,
    trainerY: Float,
    trainerYawDeg: Float,
    trainerAction: TrainerActionState,
    partnerX: Float,
    partnerZ: Float,
    cameraYawDeg: Float,
    cameraPitchDeg: Float,
    cameraDistance: Float,
    spawns: List<WildSpawn>,
    treasures: List<DungeonTreasure>,
    openedTreasureIds: Set<String>,
    speedFluxPads: List<SpeedFluxPad>,
    thrownBall: ThrownBall3D,
    dustPuffs: List<DustPuff3D>,
    impactFlashes: List<ImpactFlash3D>,
    appearance: TrainerAppearance,
    sneakMode: Boolean,
    speedBoostActive: Boolean,
    totalCatalogCount: Int,
    radarPulse: Float,
    underwater: Boolean,
    inCave: Boolean,
    useArticulatedRigs: Boolean,
    eggsCount: Int,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onMoveInput: (Float, Float, Boolean) -> Unit,
    onOrbitCamera: (Float, Float) -> Unit,
    onZoomCamera: (Float) -> Unit,
    onJump: () -> Unit,
    onToggleSneak: () -> Unit,
    onRefreshSpawns: () -> Unit,
    onInteract: () -> Unit,
    onBattleWild: () -> Unit,
    onOpenSpawn: (WildSpawn) -> Unit,
    onOpenTreasure: (DungeonTreasure) -> Unit,
    onRadarScan: () -> Unit,
    onCycleWeather: () -> Unit,
    onCycleQuality: () -> Unit,
    onOpenWorldMap: () -> Unit,
    onOpenLab: () -> Unit,
    onOpenGuild: () -> Unit,
    onToggleRigs: () -> Unit
) {
    var joyKnob by remember { mutableStateOf(Offset.Zero) }
    var sprintActive by remember { mutableStateOf(false) }

    // Hardware PC keyboard state (WASD / Arrows / Shift / Space / E / R / M)
    val heldKeys = remember { mutableSetOf<Key>() }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        try { focusRequester.requestFocus() } catch (_: Exception) {}
    }

    fun dispatchKeys() {
        var r = 0f
        var f = 0f
        if (Key.A in heldKeys || Key.DirectionLeft in heldKeys) r -= 1f
        if (Key.D in heldKeys || Key.DirectionRight in heldKeys) r += 1f
        if (Key.W in heldKeys || Key.DirectionUp in heldKeys) f += 1f
        if (Key.S in heldKeys || Key.DirectionDown in heldKeys) f -= 1f
        val run = Key.ShiftLeft in heldKeys || Key.ShiftRight in heldKeys || sprintActive
        onMoveInput(r, f, run)
    }

    val hairColor = GameCatalog.hairColors.getOrElse(profile.hairStyle.toInt()) { GameCatalog.hairColors[0] }
    val outfitColor = GameCatalog.outfitColors.getOrElse(profile.outfitColor.toInt()) { GameCatalog.outfitColors[0] }
    val capColor = GameCatalog.capColors.getOrElse(profile.capColor.toInt()) { GameCatalog.capColors[0] }

    val nearestSpawn = remember(spawns, trainerX, trainerZ) {
        spawns.minByOrNull { hypot(it.x - trainerX, it.y - trainerZ) }
    }
    val nearestDist = nearestSpawn?.let { hypot(it.x - trainerX, it.y - trainerZ) } ?: 999f
    val nearestChest = remember(treasures, openedTreasureIds, trainerX, trainerZ) {
        treasures.filter { it.id !in openedTreasureIds }.minByOrNull { hypot(it.x - trainerX, it.z - trainerZ) }
    }
    val chestDist = nearestChest?.let { hypot(it.x - trainerX, it.z - trainerZ) } ?: 999f
    val hasNearbyShiny = spawns.any { it.shiny }

    val snapshot = World3DSnapshot(
        biome = biome,
        weather = weather,
        timeOfDay = timeOfDay,
        quality = quality,
        trainerX = trainerX,
        trainerZ = trainerZ,
        trainerY = trainerY,
        trainerYawDeg = trainerYawDeg,
        trainerAction = trainerAction,
        cameraYawDeg = cameraYawDeg,
        cameraPitchDeg = cameraPitchDeg,
        cameraDistance = cameraDistance,
        hairColor = hairColor,
        outfitColor = outfitColor,
        capColor = capColor,
        appearance = appearance,
        speedBoostActive = speedBoostActive,
        partnerSpeciesId = partner?.speciesId?.toInt() ?: profile.starterId.toInt(),
        partnerShiny = partner?.shiny ?: false,
        partnerX = partnerX,
        partnerZ = partnerZ,
        spawns = spawns,
        treasures = treasures,
        openedTreasureIds = openedTreasureIds,
        speedFluxPads = speedFluxPads,
        thrownBall = thrownBall,
        dustPuffs = dustPuffs,
        impactFlashes = impactFlashes,
        targetedSpawnId = if (nearestDist <= 17.5f) nearestSpawn?.spawnId else null,
        radarPulse = radarPulse,
        underwater = underwater,
        inCave = inCave,
        useArticulatedRigs = useArticulatedRigs
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(biome.skyHorizonColor)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                when (event.type) {
                    KeyEventType.KeyDown -> {
                        when (event.key) {
                            Key.W, Key.A, Key.S, Key.D,
                            Key.DirectionUp, Key.DirectionLeft, Key.DirectionDown, Key.DirectionRight,
                            Key.ShiftLeft, Key.ShiftRight -> {
                                heldKeys.add(event.key)
                                dispatchKeys()
                                true
                            }
                            Key.Spacebar -> { onJump(); true }
                            Key.E, Key.Enter -> { onInteract(); true }
                            Key.R -> { onRadarScan(); true }
                            Key.M -> { onOpenWorldMap(); true }
                            Key.Q -> { onOrbitCamera(-12f, 0f); true }
                            else -> false
                        }
                    }
                    KeyEventType.KeyUp -> {
                        if (heldKeys.remove(event.key)) {
                            dispatchKeys()
                            true
                        } else false
                    }
                    else -> false
                }
            }
    ) {
        // Full-bleed Native Android OpenGL ES 2.0 3D Open World!
        ForestGlSurface(
            snapshot = snapshot,
            onOrbitCamera = onOrbitCamera,
            onZoomCamera = onZoomCamera,
            modifier = Modifier.fillMaxSize()
        )

        // Top HUD Stack
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TrainerTopBar(profile = profile, isMuted = isMuted, onToggleMute = onToggleMute)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Island / Weather / Graphics chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = CanopyDeep.copy(alpha = 0.82f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (biome.isIsland) ShinyMagenta else EmeraldPrimary.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clickable(onClick = onOpenWorldMap)
                            .testTag("world_map_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = "World Map", tint = SunGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(biome.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = CanopyDeep.copy(alpha = 0.74f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CanopyOutline),
                            modifier = Modifier
                                .clickable(onClick = onCycleWeather)
                                .testTag("weather_toggle_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Cloud, contentDescription = "Weather", tint = ArcaneCyan, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("${weather.label} • ${timeOfDay.label}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }

                        Surface(
                            color = CanopyDeep.copy(alpha = 0.74f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CanopyOutline),
                            modifier = Modifier
                                .clickable(onClick = onCycleQuality)
                                .testTag("graphics_quality_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Tune, contentDescription = "Graphics quality", tint = SunGold, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(quality.label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (speedBoostActive) {
                            Surface(color = ArcaneCyan.copy(alpha = 0.28f), shape = CircleShape, border = BorderStroke(1.dp, ArcaneCyan)) {
                                Text(
                                    text = "SPEED BOOST!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcaneCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (sneakMode) {
                            Surface(color = SunGold.copy(alpha = 0.24f), shape = CircleShape, border = BorderStroke(1.dp, SunGold)) {
                                Text(
                                    text = "STEALTH",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SunGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (trainerAction == TrainerActionState.SWIM || trainerAction == TrainerActionState.CLIMB) {
                            Surface(color = ArcaneCyan.copy(alpha = 0.24f), shape = CircleShape, border = BorderStroke(1.dp, ArcaneCyan)) {
                                Text(
                                    text = trainerAction.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcaneCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Surface(
                            color = CanopyDeep.copy(alpha = 0.72f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "$totalCatalogCount+ DEX",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (underwater) {
                            Surface(color = Color(0xFF065B73).copy(alpha = 0.9f), shape = CircleShape, border = BorderStroke(1.dp, ArcaneCyan)) {
                                Text(
                                    text = "ATLANTIS DIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcaneCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else if (inCave) {
                            Surface(color = Color(0xFF311B5C).copy(alpha = 0.9f), shape = CircleShape, border = BorderStroke(1.dp, ShinyMagenta)) {
                                Text(
                                    text = biome.dungeonName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ShinyMagenta,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (eggsCount > 0) {
                            Surface(
                                color = Color(0xFF3B2804).copy(alpha = 0.88f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, SunGold),
                                modifier = Modifier.clickable(onClick = onOpenLab)
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Egg, contentDescription = "Eggs", tint = SunGold, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("$eggsCount", style = MaterialTheme.typography.labelSmall, color = SunGold)
                                }
                            }
                        }
                    }

                    // Quick Hub Shortcuts: Research Lab & Guild Trade Board
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = CanopyDeep.copy(alpha = 0.78f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, ArcaneCyan.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .clickable(onClick = onOpenLab)
                                .testTag("open_lab_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Science, contentDescription = "Research Lab", tint = ArcaneCyan, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Lab", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                        Surface(
                            color = CanopyDeep.copy(alpha = 0.78f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, SunGold.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .clickable(onClick = onOpenGuild)
                                .testTag("open_guild_trade_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = "Guild Trade Board", tint = SunGold, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Guild", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                        Surface(
                            color = CanopyDeep.copy(alpha = 0.78f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, if (useArticulatedRigs) ShinyMagenta.copy(alpha = 0.75f) else EmeraldPrimary.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .clickable(onClick = onToggleRigs)
                                .testTag("toggle_pokemon_style_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.AutoAwesome,
                                    contentDescription = "Switch Pokémon style",
                                    tint = if (useArticulatedRigs) ShinyMagenta else EmeraldPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (useArticulatedRigs) "3D Rigs" else "HD Art",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                // Live 3D Island Mini-Radar
                Surface(
                    color = CanopyDeep.copy(alpha = 0.84f),
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, if (hasNearbyShiny) SunGold else EmeraldPrimary.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .size(84.dp)
                        .clickable(onClick = onRadarScan)
                        .testTag("mini_radar_button")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                        val cw = size.width
                        val ch = size.height
                        val scale = WorldTerrain.ISLAND_RADIUS * 2.15f
                        fun mx(wx: Float) = cw * 0.5f + (wx / scale) * cw
                        fun mz(wz: Float) = ch * 0.5f + (wz / scale) * ch

                        drawCircle(CanopySurfaceHigh, cw / 2f)
                        drawCircle(biome.groundColor.copy(alpha = 0.45f), cw * 0.41f)
                        drawCircle(EmeraldPrimary.copy(alpha = 0.35f), cw * 0.25f, style = androidx.compose.ui.graphics.drawscope.Stroke(1.2f))

                        // Treasure dots
                        treasures.filter { it.id !in openedTreasureIds }.forEach { tr ->
                            drawCircle(SunGold, 3.5.dp.toPx(), Offset(mx(tr.x), mz(tr.z)))
                        }
                        // Wild Pokémon dots
                        spawns.forEach { sp ->
                            drawCircle(
                                color = when {
                                    sp.shiny -> Color(0xFFF472B6)
                                    sp.isBoss -> ShinyMagenta
                                    else -> EmeraldPrimary
                                },
                                radius = if (sp.shiny || sp.isBoss) 4.5.dp.toPx() else 2.8.dp.toPx(),
                                center = Offset(mx(sp.x), mz(sp.y))
                            )
                        }
                        // Trainer position dot
                        drawCircle(Color.White, 3.8.dp.toPx(), Offset(mx(trainerX), mz(trainerZ)))
                    }
                }
            }
        }

        // Bottom Controls Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Dungeon Treasure prompt if standing close!
            if (nearestChest != null && chestDist < 5.2f) {
                Surface(
                    color = Color(0xFF3B2804).copy(alpha = 0.92f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, SunGold),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable { onOpenTreasure(nearestChest) }
                        .testTag("treasure_prompt_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Inventory2, contentDescription = "Treasure", tint = SunGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(nearestChest.title, style = MaterialTheme.typography.titleSmall, color = SunGold)
                        Spacer(Modifier.width(8.dp))
                        Text(if (nearestChest.isPuzzle) "SOLVE" else "OPEN", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                }
            } else nearestSpawn?.let { sp ->
                // Approach wild Pokémon prompt pill
                val species = GameCatalog.getSpecies(sp.speciesId)
                Surface(
                    color = CanopyDeep.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        1.5.dp,
                        when {
                            sp.shiny -> SunGold
                            sp.isBoss -> ShinyMagenta
                            nearestDist < 9f -> EmeraldPrimary
                            else -> CanopyOutline
                        }
                    ),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable { onOpenSpawn(sp) }
                        .testTag("wild_approach_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (sp.shiny) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = "Shiny", tint = SunGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = when {
                                sp.isBoss -> "BOSS ${species.name} (${species.primaryType.label}) • Lv ${sp.level}"
                                sp.fleeing -> "${species.name} (${species.primaryType.label}) • FLEEING! (${nearestDist.toInt()}m)"
                                else -> "${species.name} (${species.primaryType.label}) • Lv ${sp.level} (${nearestDist.toInt()}m)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = when {
                                sp.shiny -> SunGold
                                sp.fleeing -> CoralFlame
                                else -> TextPrimary
                            }
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(color = if (sp.fleeing) CoralFlame else EmeraldPrimary, shape = CircleShape) {
                            Text(
                                text = if (sp.isBoss) "RAID" else "THROW",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sp.isBoss) Color.White else EmeraldOnPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Virtual Thumbstick (left) + Action Cluster (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .background(CanopyDeep.copy(alpha = 0.56f), CircleShape)
                        .pointerInput(sprintActive) {
                            val maxR = 42.dp.toPx()
                            detectDragGestures(
                                onDragEnd = {
                                    joyKnob = Offset.Zero
                                    onMoveInput(0f, 0f, false)
                                },
                                onDragCancel = {
                                    joyKnob = Offset.Zero
                                    onMoveInput(0f, 0f, false)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val candidate = joyKnob + dragAmount
                                    val len = hypot(candidate.x, candidate.y)
                                    val clamped = if (len > maxR) candidate * (maxR / len) else candidate
                                    joyKnob = clamped
                                    // Joystick right = +right, up (-Y) = +forward
                                    onMoveInput(
                                        clamped.x / maxR,
                                        -clamped.y / maxR,
                                        sprintActive || len > maxR * 0.85f
                                    )
                                }
                            )
                        }
                        .testTag("virtual_joystick"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(EmeraldPrimary.copy(alpha = 0.3f), size.minDimension * 0.45f, c, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
                        drawCircle(EmeraldPrimary.copy(alpha = 0.85f), 21.dp.toPx(), c + joyKnob)
                        drawCircle(Color.White.copy(alpha = 0.55f), 8.dp.toPx(), c + joyKnob)
                    }
                }

                // Right-side 48dp+ tactile action cluster
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoundGameButton(
                            icon = Icons.Filled.Refresh,
                            contentDescription = "Discover new wild Pokémon from National Dex",
                            bgColor = CanopyDeep.copy(alpha = 0.84f),
                            tint = EmeraldPrimary,
                            testTag = "refresh_spawns_button",
                            onClick = onRefreshSpawns
                        )
                        RoundGameButton(
                            icon = Icons.Filled.Radar,
                            contentDescription = "Scan for nearby Pokémon",
                            bgColor = CanopyDeep.copy(alpha = 0.84f),
                            tint = ArcaneCyan,
                            testTag = "radar_scan_button",
                            onClick = onRadarScan
                        )
                        RoundGameButton(
                            icon = Icons.Filled.VisibilityOff,
                            contentDescription = "Toggle stealth sneak mode",
                            bgColor = if (sneakMode) SunGold else CanopyDeep.copy(alpha = 0.84f),
                            tint = if (sneakMode) CanopyDeep else TextPrimary,
                            testTag = "sneak_toggle_button",
                            onClick = onToggleSneak
                        )
                        RoundGameButton(
                            icon = Icons.Filled.DirectionsRun,
                            contentDescription = "Toggle sprint",
                            bgColor = if (sprintActive) SunGold else CanopyDeep.copy(alpha = 0.84f),
                            tint = if (sprintActive) CanopyDeep else SunGold,
                            testTag = "sprint_toggle_button",
                            onClick = { sprintActive = !sprintActive }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        RoundGameButton(
                            icon = Icons.Filled.FlashOn,
                            contentDescription = "Battle nearby Pokémon",
                            bgColor = CoralFlame.copy(alpha = 0.90f),
                            tint = Color.White,
                            testTag = "quick_battle_button",
                            onClick = onBattleWild
                        )
                        RoundGameButton(
                            icon = Icons.Filled.ArrowUpward,
                            contentDescription = "Jump",
                            bgColor = CanopyDeep.copy(alpha = 0.84f),
                            tint = TextPrimary,
                            testTag = "jump_button",
                            onClick = onJump
                        )
                        Surface(
                            color = EmeraldPrimary,
                            shape = CircleShape,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(62.dp)
                                .clickable(onClick = onInteract)
                                .testTag("approach_catch_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.CatchingPokemon,
                                    contentDescription = "Throw Poké Ball or interact",
                                    tint = EmeraldOnPrimary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                }
            }
            Text(
                text = "Chase fleeing Pokémon • Hit cyan Speed-Flux pads • Tap Poké Ball to Throw 3D!",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun RoundGameButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    bgColor: Color,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = bgColor,
        shape = CircleShape,
        border = BorderStroke(1.dp, CanopyOutline),
        modifier = Modifier
            .size(48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEngine
import com.example.data.*
import com.example.graphics.CreatureRenderer.drawPokeBall
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun CatchScreen(
    spawn: WildSpawn,
    biome: Biome,
    weather: Weather,
    profile: TrainerProfile,
    sound: SoundEngine,
    onConsumeBall: (BallType) -> Unit,
    onCaught: () -> Unit,
    onWeakenInBattle: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val species = remember(spawn.speciesId) { GameCatalog.getSpecies(spawn.speciesId) }
    val scope = rememberCoroutineScope()

    var selectedBall by remember { mutableStateOf(BallType.POKE_BALL) }
    var throwPhase by remember { mutableStateOf("AIM") } // AIM, FLYING, SHAKING, CAUGHT, ESCAPED
    var flightProgress by remember { mutableFloatStateOf(0f) }
    var shakeCount by remember { mutableIntStateOf(0) }
    var shakeAngle by remember { mutableFloatStateOf(0f) }
    var throwBonusLabel by remember { mutableStateOf("") }
    var creatureAnim by remember { mutableStateOf(AnimState.VICTORY) }

    val inf = rememberInfiniteTransition(label = "catchLoop")
    val timeSec by inf.animateFloat(0f, 62.8f, infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart), label = "ct")
    val ringCycle by inf.animateFloat(1.0f, 0.28f, infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Restart), label = "ring")

    fun ballCount(bt: BallType): Long = when (bt) {
        BallType.POKE_BALL -> profile.pokeBalls
        BallType.GREAT_BALL -> profile.greatBalls
        BallType.ULTRA_BALL -> profile.ultraBalls
        BallType.MASTER_BALL -> profile.masterBalls
    }

    LaunchedEffect(spawn.spawnId) {
        if (spawn.shiny) sound.playShinySparkle()
        delay(650L)
        if (throwPhase == "AIM") creatureAnim = AnimState.IDLE
    }

    fun launchThrow() {
        if (throwPhase != "AIM") return
        if (ballCount(selectedBall) <= 0L) {
            throwBonusLabel = "Out of ${selectedBall.label}s!"
            return
        }
        onConsumeBall(selectedBall)
        sound.playThrow()

        val ringAtThrow = ringCycle
        val timingBonus = when {
            ringAtThrow < 0.45f -> { throwBonusLabel = "EXCELLENT!"; 1.65f }
            ringAtThrow < 0.68f -> { throwBonusLabel = "GREAT!"; 1.35f }
            else -> { throwBonusLabel = "NICE!"; 1.1f }
        }
        val hpBonus = 1f + (1f - spawn.hpFraction) * 0.9f
        val weatherBonus = GameCatalog.weatherEffect(weather).catchBonusMultiplier
        val chance = (species.rarity.catchBaseRate * selectedBall.bonusMultiplier * timingBonus * hpBonus * weatherBonus).coerceIn(0.22f, 1.0f)

        throwPhase = "FLYING"
        scope.launch {
            val steps = 18
            for (i in 1..steps) {
                flightProgress = i.toFloat() / steps
                delay(22L)
            }
            sound.playBounce()
            throwPhase = "SHAKING"
            creatureAnim = AnimState.HURT
            delay(240L)
            for (w in 1..3) {
                shakeCount = w
                sound.playShake()
                for (a in listOf(-18f, 18f, -12f, 12f, 0f)) {
                    shakeAngle = a
                    delay(70L)
                }
                delay(200L)
            }
            val success = selectedBall == BallType.MASTER_BALL || Random.nextFloat() <= chance
            if (success) {
                throwPhase = "CAUGHT"
                sound.playCatchFanfare()
                if (spawn.shiny) sound.playShinySparkle()
                delay(900L)
                onCaught()
            } else {
                throwPhase = "ESCAPED"
                creatureAnim = AnimState.ATTACK
                sound.playEscape()
                throwBonusLabel = "${species.name} broke free!"
                delay(850L)
                creatureAnim = AnimState.IDLE
                flightProgress = 0f
                throwPhase = "AIM"
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(biome.skyTopColor, biome.groundColor, CanopyDeep)
                )
            )
            .pointerInput(throwPhase, selectedBall) {
                var totalDragY = 0f
                detectDragGestures(
                    onDragStart = { totalDragY = 0f },
                    onDrag = { change, amount ->
                        change.consume()
                        totalDragY += amount.y
                    },
                    onDragEnd = {
                        if (totalDragY < -55f) launchThrow()
                    }
                )
            }
    ) {
        // Biome ground disc & atmosphere ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val creatureCy = size.height * 0.43f
            drawOval(
                color = biome.groundAltColor.copy(alpha = 0.72f),
                topLeft = Offset(cx - 165.dp.toPx(), creatureCy + 54.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(330.dp.toPx(), 84.dp.toPx())
            )
            drawOval(
                color = Color.Black.copy(alpha = 0.28f),
                topLeft = Offset(cx - 88.dp.toPx(), creatureCy + 68.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(176.dp.toPx(), 42.dp.toPx())
            )
        }

        // Crisp 3D Reference-Matched Pokémon Display
        if (throwPhase == "AIM" || throwPhase == "FLYING" || throwPhase == "ESCAPED") {
            val cScale = if (throwPhase == "FLYING" && flightProgress > 0.78f) {
                (1f - (flightProgress - 0.78f) * 3.5f).coerceAtLeast(0.1f)
            } else 1f
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-52).dp)
                    .graphicsLayer {
                        scaleX = cScale
                        scaleY = cScale
                    },
                contentAlignment = Alignment.Center
            ) {
                CreatureSpriteView(
                    species = species,
                    size = 220.dp,
                    timeSec = timeSec,
                    shiny = spawn.shiny,
                    animState = creatureAnim
                )

                if (throwPhase == "AIM") {
                    Canvas(modifier = Modifier.size(196.dp)) {
                        val outerR = size.minDimension * 0.45f
                        val innerR = outerR * ringCycle
                        val ringColor = when {
                            spawn.hpFraction < 0.4f -> EmeraldPrimary
                            species.rarity.stars >= 4 -> CoralFlame
                            else -> SunGold
                        }
                        val c = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(Color.White.copy(alpha = 0.55f), outerR, c, style = Stroke(3.dp.toPx()))
                        drawCircle(ringColor, innerR, c, style = Stroke(4.5.dp.toPx()))
                    }
                }
            }
        }

        // Poké Ball Arc & Shake Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val creatureCy = size.height * 0.43f
            val startBall = Offset(cx, size.height * 0.75f)
            val ballCenter = when (throwPhase) {
                "FLYING" -> {
                    val p = flightProgress
                    val arc = sin(p * 3.14159f) * 180.dp.toPx()
                    Offset(cx, startBall.y + (creatureCy - startBall.y) * p - arc)
                }
                "SHAKING", "CAUGHT" -> Offset(cx, creatureCy + 42.dp.toPx())
                else -> startBall
            }
            val ballR = when (throwPhase) {
                "FLYING" -> (34.dp.toPx() * (1f - flightProgress * 0.45f))
                "SHAKING", "CAUGHT" -> 28.dp.toPx()
                else -> 34.dp.toPx()
            }
            drawPokeBall(
                center = ballCenter,
                radius = ballR,
                ballType = selectedBall,
                rotationDeg = if (throwPhase == "FLYING") flightProgress * 720f else shakeAngle,
                glowAlpha = if (throwPhase == "CAUGHT") 0.72f else if (throwPhase == "SHAKING") 0.35f else 0f
            )
        }

        // Foreground HUD
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = CanopyDeep.copy(alpha = 0.78f), shape = CircleShape) {
                    IconButton(onClick = onClose, modifier = Modifier.testTag("catch_close_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Flee encounter", tint = TextPrimary)
                    }
                }
                Surface(
                    color = CanopyDeep.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (spawn.shiny) SunGold else CanopyOutline)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(species.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("Lv ${spawn.level}", style = MaterialTheme.typography.labelMedium, color = SunGold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TypePill(species.primaryType)
                            if (spawn.shiny) ShinyBadge()
                            Surface(color = Color(weather.accentHex).copy(alpha = 0.22f), shape = CircleShape) {
                                Text(
                                    weather.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(weather.accentHex),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (spawn.hpFraction < 0.99f) {
                                Text("WEAKENED", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                            }
                        }
                    }
                }
                Surface(
                    color = CoralFlame.copy(alpha = 0.90f),
                    shape = CircleShape,
                    modifier = Modifier
                        .clickable(enabled = throwPhase == "AIM", onClick = onWeakenInBattle)
                        .testTag("weaken_battle_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.FlashOn, contentDescription = "Battle to weaken", tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("FIGHT", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }

            if (throwBonusLabel.isNotBlank() || throwPhase == "CAUGHT") {
                Surface(
                    color = CanopyDeep.copy(alpha = 0.88f),
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, if (throwPhase == "CAUGHT") EmeraldPrimary else SunGold),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = if (throwPhase == "CAUGHT") "GOTCHA! ${species.name.uppercase()}!" else throwBonusLabel,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (throwPhase == "CAUGHT") EmeraldPrimary else SunGold,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (throwPhase == "AIM") "Swipe up or tap Throw when the ring shrinks!" else if (throwPhase == "SHAKING") "Shake $shakeCount / 3..." else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BallType.entries.forEach { bt ->
                        val count = ballCount(bt)
                        val selected = bt == selectedBall
                        Surface(
                            color = if (selected) CanopySurfaceHigh else CanopyDeep.copy(alpha = 0.84f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) bt.color else CanopyOutline),
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = throwPhase == "AIM") { selectedBall = bt }
                                .testTag("ball_${bt.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(bt.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall, color = bt.color)
                                Text("x$count", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            }
                        }
                    }
                }
                Button(
                    onClick = ::launchThrow,
                    enabled = throwPhase == "AIM" && ballCount(selectedBall) > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = EmeraldOnPrimary),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("throw_pokeball_button")
                ) {
                    Text(
                        if (throwPhase == "AIM") "THROW ${selectedBall.label.uppercase()}" else throwPhase,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

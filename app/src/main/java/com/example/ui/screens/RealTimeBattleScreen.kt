package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.SoundEngine
import com.example.data.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private data class BattleProjectile(
    val id: Long,
    val fromPlayer: Boolean,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val radius: Float,
    val power: Int,
    val type: PokemonType,
    val status: StatusEffect
)

@Composable
fun RealTimeBattleScreen(
    battle: GameModal.RealTimeBattle,
    playerCreature: CaughtCreature,
    profile: TrainerProfile,
    sound: SoundEngine,
    onVictory: (usedMega: Boolean) -> Unit,
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)

    val playerSpecies = remember(playerCreature.speciesId) { GameCatalog.getSpecies(playerCreature.speciesId.toInt()) }
    val enemySpecies = remember(battle.enemySpeciesId) { GameCatalog.getSpecies(battle.enemySpeciesId) }

    val canMega = remember(playerSpecies, profile.megaStones, profile.trainerLevel) {
        playerSpecies.megaStoneId != null && (playerSpecies.megaStoneId in profile.megaStones || profile.trainerLevel >= 45 || battle.isBossRaid)
    }

    // Normalized arena coordinates (-1..1 width, -1..1 height)
    var px by remember { mutableFloatStateOf(-0.48f) }
    var py by remember { mutableFloatStateOf(0.1f) }
    var pFacingRight by remember { mutableStateOf(true) }
    var pAnim by remember { mutableStateOf(AnimState.IDLE) }

    var ex by remember { mutableFloatStateOf(0.48f) }
    var ey by remember { mutableFloatStateOf(-0.08f) }
    var eFacingRight by remember { mutableStateOf(false) }
    var eAnim by remember { mutableStateOf(AnimState.IDLE) }

    val playerMaxHp = remember(playerCreature) { (playerCreature.maxHp * 2.2f).toInt().coerceAtLeast(180) }
    val enemyMaxHp = remember(battle) {
        ((enemySpecies.baseHp + battle.enemyLevel * 12) * (if (battle.isBossRaid) 2.2f else 1.45f)).toInt()
    }
    var pHp by remember { mutableIntStateOf(playerMaxHp) }
    var eHp by remember { mutableIntStateOf(enemyMaxHp) }
    var pStatus by remember { mutableStateOf(StatusEffect.NONE) }
    var eStatus by remember { mutableStateOf(StatusEffect.NONE) }
    var shieldTimer by remember { mutableFloatStateOf(0f) }
    var megaActive by remember { mutableStateOf(false) }
    var ultimateCharge by remember { mutableFloatStateOf(0.35f) }

    var cd1 by remember { mutableFloatStateOf(0f) }
    var cd2 by remember { mutableFloatStateOf(0f) }
    var cdDodge by remember { mutableFloatStateOf(0f) }
    var enemyAttackTimer by remember { mutableFloatStateOf(1.6f) }

    var projectiles by remember { mutableStateOf<List<BattleProjectile>>(emptyList()) }
    var hitWaves by remember { mutableStateOf<List<Triple<Offset, Color, Float>>>(emptyList()) }
    var dashTrail by remember { mutableStateOf<List<Triple<Float, Float, Float>>>(emptyList()) }
    var hitFlashAlpha by remember { mutableFloatStateOf(0f) }
    var floatingBanner by remember { mutableStateOf("") }
    var bannerColor by remember { mutableStateOf(SunGold) }
    var outcome by remember { mutableStateOf<String?>(null) } // WIN / LOSE
    var simTime by remember { mutableFloatStateOf(0f) }
    var nextProjId by remember { mutableLongStateOf(1L) }

    var joyVec by remember { mutableStateOf(Offset.Zero) }

    fun spawnMove(move: MoveDef, fromPlayer: Boolean) {
        val sx = if (fromPlayer) px else ex
        val sy = if (fromPlayer) py else ey
        val tx = if (fromPlayer) ex else px
        val ty = if (fromPlayer) ey else py
        val dx = tx - sx
        val dy = ty - sy
        val dist = hypot(dx, dy).coerceAtLeast(0.01f)
        val spd = if (move.isUltimate) 1.35f else 1.15f
        val mult = (if (fromPlayer && megaActive) 1.35f else 1f) * GameCatalog.weatherMoveMultiplier(battle.weather, move.type)
        projectiles = projectiles + BattleProjectile(
            id = nextProjId++,
            fromPlayer = fromPlayer,
            x = sx, y = sy,
            vx = (dx / dist) * spd,
            vy = (dy / dist) * spd,
            color = move.type.color,
            radius = if (move.isUltimate) 22f else if (move.isSpecial) 14f else 9f,
            power = (move.power * mult).toInt(),
            type = move.type,
            status = move.statusEffect
        )
        if (fromPlayer) {
            pFacingRight = dx >= 0f
            pAnim = if (move.isSpecial || move.isUltimate) AnimState.SPECIAL else AnimState.ATTACK
            if (move.statusEffect == StatusEffect.SHIELD) {
                shieldTimer = 2.2f
                pStatus = StatusEffect.SHIELD
            }
            if (move.isUltimate) sound.playMegaEvolution() else if (move.isSpecial) sound.playSpecialZap() else sound.playAttackHit()
        } else {
            eFacingRight = dx >= 0f
            eAnim = AnimState.ATTACK
        }
    }

    // 25 Hz real-time combat loop
    LaunchedEffect(outcome) {
        while (outcome == null) {
            delay(40L)
            val dt = 0.04f
            simTime += dt

            // Cooldowns
            cd1 = (cd1 - dt).coerceAtLeast(0f)
            cd2 = (cd2 - dt).coerceAtLeast(0f)
            cdDodge = (cdDodge - dt).coerceAtLeast(0f)
            if (shieldTimer > 0f) {
                shieldTimer -= dt
                if (shieldTimer <= 0f && pStatus == StatusEffect.SHIELD) pStatus = StatusEffect.NONE
            }

            // Decay hit waves, dash trails & screen flash
            hitFlashAlpha = (hitFlashAlpha - dt * 4.0f).coerceAtLeast(0f)
            if (hitWaves.isNotEmpty()) {
                hitWaves = hitWaves.map { Triple(it.first, it.second, it.third + dt * 3.0f) }.filter { it.third < 1f }
            }
            if (dashTrail.isNotEmpty()) {
                dashTrail = dashTrail.map { Triple(it.first, it.second, it.third + dt * 3.4f) }.filter { it.third < 1f }
            }

            // Player joystick movement
            val jLen = hypot(joyVec.x, joyVec.y)
            if (jLen > 0.1f) {
                px = (px + joyVec.x * 0.86f * dt).coerceIn(-0.85f, 0.85f)
                py = (py + joyVec.y * 0.70f * dt).coerceIn(-0.52f, 0.52f)
                pFacingRight = joyVec.x >= 0f
                if (pAnim == AnimState.IDLE) pAnim = AnimState.RUN
                if ((simTime * 25).toInt() % 3 == 0) {
                    dashTrail = (dashTrail + Triple(px, py, 0f)).takeLast(6)
                }
            } else if (pAnim == AnimState.RUN) {
                pAnim = AnimState.IDLE
            }

            // Enemy AI orbit & attacks
            val targetX = (0.45f * cos(simTime * 0.8f)).coerceIn(-0.75f, 0.75f)
            val targetY = (0.28f * sin(simTime * 1.1f)).coerceIn(-0.45f, 0.45f)
            val edx = targetX - ex
            val edy = targetY - ey
            ex += edx * dt * 1.2f
            ey += edy * dt * 1.2f
            eFacingRight = px >= ex

            enemyAttackTimer -= dt
            if (enemyAttackTimer <= 0f) {
                val eMove = enemySpecies.moves.take(3).random()
                spawnMove(eMove, fromPlayer = false)
                enemyAttackTimer = if (battle.isBossRaid) 1.35f else 1.85f
            }

            // Projectile update & collision
            val survivors = mutableListOf<BattleProjectile>()
            for (pr in projectiles) {
                val nx = pr.x + pr.vx * dt
                val ny = pr.y + pr.vy * dt
                val outOfBounds = nx < -1.1f || nx > 1.1f || ny < -1.1f || ny > 1.1f
                if (outOfBounds) continue

                if (pr.fromPlayer) {
                    if (hypot(nx - ex, ny - ey) < 0.22f) {
                        val typeMult = GameCatalog.typeMultiplier(pr.type, enemySpecies)
                        val dmg = (pr.power * typeMult).toInt().coerceAtLeast(8)
                        eHp = (eHp - dmg).coerceAtLeast(0)
                        ultimateCharge = (ultimateCharge + 0.14f).coerceAtMost(1f)
                        eAnim = AnimState.HURT
                        hitWaves = (hitWaves + Triple(Offset(ex, ey), pr.color, 0f)).takeLast(8)
                        hitFlashAlpha = if (typeMult >= 1.5f) 0.30f else 0.12f
                        if (pr.status != StatusEffect.NONE && pr.status != StatusEffect.SHIELD) {
                            eStatus = pr.status
                        }
                        floatingBanner = when {
                            typeMult >= 1.5f -> "-$dmg SUPER EFFECTIVE!"
                            typeMult <= 0.7f -> "-$dmg Resisted"
                            else -> "-$dmg"
                        }
                        bannerColor = if (typeMult >= 1.5f) SunGold else TextPrimary
                        sound.playAttackHit(typeMult >= 1.5f)
                        continue
                    }
                } else {
                    if (hypot(nx - px, ny - py) < 0.2f) {
                        val guardMult = if (shieldTimer > 0f) 0.35f else 1f
                        val typeMult = GameCatalog.typeMultiplier(pr.type, playerSpecies)
                        val dmg = (pr.power * typeMult * guardMult).toInt().coerceAtLeast(4)
                        pHp = (pHp - dmg).coerceAtLeast(0)
                        pAnim = AnimState.HURT
                        hitWaves = (hitWaves + Triple(Offset(px, py), CoralFlame, 0f)).takeLast(8)
                        floatingBanner = if (shieldTimer > 0f) "BLOCKED! -$dmg" else "-$dmg"
                        bannerColor = if (shieldTimer > 0f) EmeraldPrimary else CoralFlame
                        sound.playAttackHit(false)
                        continue
                    }
                }
                survivors.add(pr.copy(x = nx, y = ny))
            }
            projectiles = survivors

            // Reset temporary anim states
            if ((simTime * 10).toInt() % 5 == 0) {
                if (pAnim == AnimState.ATTACK || pAnim == AnimState.SPECIAL || pAnim == AnimState.HURT) pAnim = AnimState.IDLE
                if (eAnim == AnimState.ATTACK || eAnim == AnimState.HURT) eAnim = AnimState.IDLE
            }

            if (eHp <= 0) {
                eAnim = AnimState.FAINT
                pAnim = AnimState.VICTORY
                outcome = "WIN"
                sound.playVictory()
            } else if (pHp <= 0) {
                pAnim = AnimState.FAINT
                eAnim = AnimState.VICTORY
                outcome = "LOSE"
                sound.playDefeat()
            }
        }
    }

    val arenaPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_arena_stadium_1798603787695) else null
    val weatherAccent = Color(battle.weather.accentHex)

    Box(modifier = Modifier.fillMaxSize().background(CanopyDeep)) {
        AsyncImage(
            model = R.drawable.img_arena_stadium_1798603787695,
            contentDescription = "Battle arena crystal amphitheater",
            placeholder = arenaPreview,
            error = arenaPreview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            weatherAccent.copy(alpha = if (battle.weather == Weather.THUNDERSTORM || battle.weather == Weather.HEAT_HAZE) 0.24f else 0.12f),
                            CanopyDeep.copy(alpha = 0.28f)
                        )
                    )
                )
        )

        // Real-time Arena Layer with crisp reference-matched 3D CreatureSpriteView fighters
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val aw = maxWidth
            val ah = maxHeight

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                fun toScreen(nx: Float, ny: Float) = Offset(
                    w * (0.5f + nx * 0.42f),
                    h * (0.46f + ny * 0.28f)
                )

                // UNITE-style luminous stadium turf, central speed lane & dual Goal Zone scoring rings
                val laneBrush = Brush.horizontalGradient(
                    listOf(Color(0xFF0A4D5C).copy(alpha = 0.55f), Color(0xFF0D7C66).copy(alpha = 0.45f), Color(0xFF5C2273).copy(alpha = 0.55f))
                )
                drawOval(
                    brush = laneBrush,
                    topLeft = Offset(w * 0.08f, h * 0.28f),
                    size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.38f)
                )
                drawOval(
                    color = SunGold.copy(alpha = 0.52f),
                    topLeft = Offset(w * 0.08f, h * 0.28f),
                    size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.38f),
                    style = Stroke(2.5.dp.toPx())
                )
                // Central Aeos speed-flux ring
                drawOval(
                    color = ArcaneCyan.copy(alpha = 0.55f),
                    topLeft = Offset(w * 0.40f, h * 0.39f),
                    size = androidx.compose.ui.geometry.Size(w * 0.20f, h * 0.16f),
                    style = Stroke(2.5.dp.toPx())
                )
                // Player & Enemy Goal Zone scoring rings
                drawCircle(EmeraldPrimary.copy(alpha = 0.22f), 56.dp.toPx(), Offset(w * 0.16f, h * 0.47f))
                drawCircle(EmeraldPrimary.copy(alpha = 0.85f), 56.dp.toPx(), Offset(w * 0.16f, h * 0.47f), style = Stroke(3.dp.toPx()))
                drawCircle(ShinyMagenta.copy(alpha = 0.22f), 56.dp.toPx(), Offset(w * 0.84f, h * 0.47f))
                drawCircle(ShinyMagenta.copy(alpha = 0.85f), 56.dp.toPx(), Offset(w * 0.84f, h * 0.47f), style = Stroke(3.dp.toPx()))

                // UNITE Dash afterimage trail
                dashTrail.forEach { (tx, ty, age) ->
                    val tp = toScreen(tx, ty)
                    drawCircle(
                        color = ArcaneCyan.copy(alpha = (1f - age) * 0.42f),
                        radius = 24.dp.toPx() * (1f - age * 0.4f),
                        center = tp
                    )
                }

                val pPos = toScreen(px, py)
                if (shieldTimer > 0f) {
                    drawCircle(EmeraldPrimary.copy(alpha = 0.28f), 62.dp.toPx(), pPos)
                    drawCircle(EmeraldPrimary, 62.dp.toPx(), pPos, style = Stroke(3.dp.toPx()))
                }
                drawOval(
                    color = Color.Black.copy(alpha = 0.35f),
                    topLeft = Offset(pPos.x - 34.dp.toPx(), pPos.y + 34.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(68.dp.toPx(), 18.dp.toPx())
                )
                val ePos = toScreen(ex, ey)
                drawOval(
                    color = Color.Black.copy(alpha = 0.35f),
                    topLeft = Offset(ePos.x - 38.dp.toPx(), ePos.y + 38.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(76.dp.toPx(), 20.dp.toPx())
                )

                // Expanding shockwave hit rings
                hitWaves.forEach { (normPos, col, age) ->
                    val scPos = toScreen(normPos.x, normPos.y)
                    drawCircle(
                        color = col.copy(alpha = (1f - age) * 0.85f),
                        radius = (18f + age * 82f).dp.toPx(),
                        center = scPos,
                        style = Stroke((4f * (1f - age) + 1f).dp.toPx())
                    )
                }

                projectiles.forEach { pr ->
                    val pos = toScreen(pr.x, pr.y)
                    drawCircle(
                        Brush.radialGradient(listOf(Color.White, pr.color, Color.Transparent), pos, pr.radius * 2.1f),
                        pr.radius * 2.1f, pos
                    )
                    drawCircle(Color.White, pr.radius * 0.5f, pos)
                }

                if (hitFlashAlpha > 0f) {
                    drawRect(SunGold.copy(alpha = hitFlashAlpha))
                }
            }

            val pSize = if (megaActive) 130.dp else 112.dp
            val eSize = if (battle.isBossRaid) 142.dp else 116.dp
            CreatureSpriteView(
                species = playerSpecies,
                size = pSize,
                timeSec = simTime,
                shiny = playerCreature.shiny,
                megaActive = megaActive,
                facingRight = pFacingRight,
                animState = pAnim,
                modifier = Modifier.offset(
                    x = aw * (0.5f + px * 0.42f) - pSize / 2f,
                    y = ah * (0.46f + py * 0.28f) - pSize / 2f
                )
            )
            CreatureSpriteView(
                species = enemySpecies,
                size = eSize,
                timeSec = simTime + 1.3f,
                shiny = battle.enemyShiny,
                megaActive = battle.isBossRaid,
                facingRight = eFacingRight,
                animState = eAnim,
                modifier = Modifier.offset(
                    x = aw * (0.5f + ex * 0.42f) - eSize / 2f,
                    y = ah * (0.46f + ey * 0.28f) - eSize / 2f
                )
            )
        }

        // HUD Overlay
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HP bars
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = CanopyDeep.copy(alpha = 0.78f), shape = CircleShape) {
                        IconButton(onClick = onExit, modifier = Modifier.testTag("battle_exit_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Leave battle", tint = TextPrimary)
                        }
                    }
                    FighterHpBar(
                        name = if (megaActive) playerSpecies.megaName ?: playerSpecies.name else playerSpecies.name,
                        hp = pHp, maxHp = playerMaxHp,
                        color = EmeraldPrimary, status = pStatus,
                        modifier = Modifier.weight(1f)
                    )
                    FighterHpBar(
                        name = battle.opponentLabel ?: if (battle.isBossRaid) "BOSS ${enemySpecies.name}" else enemySpecies.name,
                        hp = eHp, maxHp = enemyMaxHp,
                        color = CoralFlame, status = eStatus,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Weather & Tournament Round Status Pills
                Row(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = CanopyDeep.copy(alpha = 0.84f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, weatherAccent.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = "${battle.weather.label.uppercase()} • ${GameCatalog.weatherEffect(battle.weather).boostedTypes.firstOrNull()?.label ?: "Boost"} ×1.25",
                            style = MaterialTheme.typography.labelSmall,
                            color = weatherAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (battle.tournamentRound > 0) {
                        Surface(
                            color = SunGold.copy(alpha = 0.24f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, SunGold)
                        ) {
                            Text(
                                text = "ROUND ${battle.tournamentRound} / 3",
                                style = MaterialTheme.typography.labelSmall,
                                color = SunGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (floatingBanner.isNotBlank()) {
                    Surface(
                        color = CanopyDeep.copy(alpha = 0.8f),
                        shape = CircleShape,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            floatingBanner,
                            style = MaterialTheme.typography.labelLarge,
                            color = bannerColor,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Bottom Real-Time Battle Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Arena Joystick
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .background(CanopyDeep.copy(alpha = 0.56f), CircleShape)
                        .pointerInput(Unit) {
                            val maxR = 38.dp.toPx()
                            detectDragGestures(
                                onDragEnd = { joyVec = Offset.Zero },
                                onDragCancel = { joyVec = Offset.Zero },
                                onDrag = { ch, drag ->
                                    ch.consume()
                                    val next = joyVec + drag / maxR
                                    val len = hypot(next.x, next.y)
                                    joyVec = if (len > 1f) next / len else next
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(EmeraldPrimary.copy(alpha = 0.35f), size.minDimension * 0.44f, c, style = Stroke(2.dp.toPx()))
                        drawCircle(EmeraldPrimary.copy(alpha = 0.88f), 20.dp.toPx(), c + joyVec * 32.dp.toPx())
                    }
                }

                // Move buttons cluster
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (canMega && !megaActive) {
                            Surface(
                                color = ShinyMagenta,
                                shape = CircleShape,
                                border = BorderStroke(2.dp, SunGold),
                                modifier = Modifier
                                    .size(52.dp)
                                    .clickable {
                                        megaActive = true
                                        pAnim = AnimState.MEGA
                                        pHp = (pHp + playerMaxHp * 0.2f).toInt().coerceAtMost(playerMaxHp)
                                        floatingBanner = "MEGA EVOLUTION!"
                                        bannerColor = ShinyMagenta
                                        sound.playMegaEvolution()
                                    }
                                    .testTag("mega_evolve_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = "Mega Evolve", tint = Color.White, modifier = Modifier.size(26.dp))
                                }
                            }
                        }
                        MoveChipButton(
                            label = "Dodge",
                            cooldown = cdDodge,
                            color = ArcaneCyan,
                            icon = Icons.Filled.DirectionsRun,
                            testTag = "dodge_button"
                        ) {
                            if (cdDodge <= 0f) {
                                px = (px + (if (pFacingRight) 0.26f else -0.26f)).coerceIn(-0.85f, 0.85f)
                                pAnim = AnimState.DODGE
                                cdDodge = 1.8f
                                sound.playBounce()
                            }
                        }
                        MoveChipButton(
                            label = "Guard",
                            cooldown = 0f,
                            color = EmeraldPrimary,
                            icon = Icons.Filled.Shield,
                            testTag = "guard_button"
                        ) {
                            shieldTimer = 2.0f
                            pStatus = StatusEffect.SHIELD
                            sound.playSelect()
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                        val m1 = playerSpecies.moves.getOrNull(1) ?: playerSpecies.moves[0]
                        val m2 = playerSpecies.moves.getOrNull(2) ?: playerSpecies.moves[0]
                        val ult = playerSpecies.moves.getOrNull(3) ?: playerSpecies.moves[0]

                        val m1Mult = GameCatalog.weatherMoveMultiplier(battle.weather, m1.type)
                        val m2Mult = GameCatalog.weatherMoveMultiplier(battle.weather, m2.type)
                        val m1Label = if (m1Mult > 1.05f) "${m1.name.take(4)}↑" else if (m1Mult < 0.95f) "${m1.name.take(4)}↓" else m1.name
                        val m2Label = if (m2Mult > 1.05f) "${m2.name.take(4)}↑" else if (m2Mult < 0.95f) "${m2.name.take(4)}↓" else m2.name

                        SkillCircleButton(m1Label, cd1, m1.type.color, "move_1_button") {
                            if (cd1 <= 0f) { spawnMove(m1, true); cd1 = m1.cooldownSec }
                        }
                        SkillCircleButton(m2Label, cd2, m2.type.color, "move_2_button") {
                            if (cd2 <= 0f) { spawnMove(m2, true); cd2 = m2.cooldownSec }
                        }
                        SkillCircleButton(
                            label = "ULT",
                            cooldown = if (ultimateCharge >= 1f) 0f else ((1f - ultimateCharge) * 100f),
                            color = SunGold,
                            testTag = "ultimate_button",
                            isUlt = true
                        ) {
                            if (ultimateCharge >= 1f) {
                                ultimateCharge = 0f
                                spawnMove(ult, true)
                                floatingBanner = ult.name.uppercase() + "!"
                                bannerColor = SunGold
                            }
                        }
                        Surface(
                            color = CoralFlame,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(62.dp)
                                .clickable { spawnMove(playerSpecies.moves[0], true) }
                                .testTag("basic_attack_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Bolt, contentDescription = "Basic Attack", tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                        }
                    }
                }
            }
        }

        // Victory / Defeat overlay
        outcome?.let { res ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = CanopyBase,
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(2.dp, if (res == "WIN") SunGold else CoralFlame),
                    modifier = Modifier.padding(28.dp).fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            if (res == "WIN") "VICTORY!" else "DEFEAT",
                            style = MaterialTheme.typography.displayLarge,
                            color = if (res == "WIN") SunGold else CoralFlame
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (res == "WIN") {
                                if (battle.isBossRaid) "Guardian defeated! Mega Stone unlocked!"
                                else if (battle.isWildWeakening) "${enemySpecies.name} is weakened! Ready to catch!"
                                else "Earned trainer XP, PokéCoins & bond growth!"
                            } else "Train your squad or dodge enemy bursts to win!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = { if (res == "WIN") onVictory(megaActive) else onExit() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (res == "WIN") EmeraldPrimary else CoralFlame,
                                contentColor = CanopyDeep
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("battle_result_button")
                        ) {
                            Text(
                                if (res == "WIN") if (battle.isWildWeakening) "THROW POKÉ BALL!" else "CLAIM REWARDS" else "TRY AGAIN",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FighterHpBar(
    name: String,
    hp: Int,
    maxHp: Int,
    color: Color,
    status: StatusEffect,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CanopyDeep.copy(alpha = 0.85f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CanopyOutline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(name, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
                Text("$hp", style = MaterialTheme.typography.labelSmall, color = color)
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { (hp.toFloat() / maxHp).coerceIn(0f, 1f) },
                color = color,
                trackColor = CanopySurfaceHigh,
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape)
            )
            if (status != StatusEffect.NONE) {
                Text(status.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = status.color)
            }
        }
    }
}

@Composable
private fun MoveChipButton(
    label: String,
    cooldown: Float,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = CanopyDeep.copy(alpha = 0.85f),
        shape = CircleShape,
        border = BorderStroke(1.dp, if (cooldown > 0f) CanopyOutline else color),
        modifier = Modifier
            .size(48.dp)
            .clickable(enabled = cooldown <= 0f, onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (cooldown > 0f) {
                Text("${cooldown.toInt() + 1}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            } else {
                Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun SkillCircleButton(
    label: String,
    cooldown: Float,
    color: Color,
    testTag: String,
    isUlt: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        color = if (cooldown > 0f) CanopyDeep.copy(alpha = 0.85f) else color.copy(alpha = 0.9f),
        shape = CircleShape,
        border = BorderStroke(if (isUlt) 2.dp else 1.dp, if (cooldown > 0f) CanopyOutline else Color.White.copy(alpha = 0.6f)),
        modifier = Modifier
            .size(if (isUlt) 56.dp else 50.dp)
            .clickable(enabled = cooldown <= 0f, onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
            Text(
                text = if (cooldown > 0f) if (isUlt) "${(100 - cooldown).toInt()}%" else "${cooldown.toInt() + 1}s"
                else label.take(6).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = if (cooldown > 0f) TextMuted else CanopyDeep,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

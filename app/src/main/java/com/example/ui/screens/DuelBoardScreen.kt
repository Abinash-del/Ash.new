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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEngine
import com.example.data.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.random.Random

@Composable
fun DuelBoardScreen(
    opponentName: String,
    playerTeam: List<CaughtCreature>,
    sound: SoundEngine,
    onVictory: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val scope = rememberCoroutineScope()

    val rows = 5
    val cols = 5
    val goalEnemy = 0 to 2
    val goalPlayer = 4 to 2

    fun buildInitialPieces(): List<DuelPiece> {
        val pIds = playerTeam.take(3).map { it.speciesId.toInt() to it.shiny }
            .ifEmpty { listOf(25 to false, 4 to false, 7 to false) }
        val paddedP = pIds + listOf(1 to false, 448 to false).take((3 - pIds.size).coerceAtLeast(0))
        val eIds = listOf(94, 658, 123)
        return listOf(
            DuelPiece("p0", paddedP[0].first, true, paddedP[0].second, 4, 0, GameCatalog.getSpecies(paddedP[0].first).duelMp, GameCatalog.getSpecies(paddedP[0].first).duelPower, 2, 2),
            DuelPiece("p1", paddedP[1].first, true, paddedP[1].second, 4, 2, GameCatalog.getSpecies(paddedP[1].first).duelMp, GameCatalog.getSpecies(paddedP[1].first).duelPower, 2, 2),
            DuelPiece("p2", paddedP[2].first, true, paddedP[2].second, 4, 4, GameCatalog.getSpecies(paddedP[2].first).duelMp, GameCatalog.getSpecies(paddedP[2].first).duelPower, 2, 2),
            DuelPiece("e0", eIds[0], false, false, 0, 0, GameCatalog.getSpecies(eIds[0]).duelMp, GameCatalog.getSpecies(eIds[0]).duelPower, 2, 2),
            DuelPiece("e1", eIds[1], false, false, 0, 2, GameCatalog.getSpecies(eIds[1]).duelMp, GameCatalog.getSpecies(eIds[1]).duelPower, 2, 2),
            DuelPiece("e2", eIds[2], false, false, 0, 4, GameCatalog.getSpecies(eIds[2]).duelMp, GameCatalog.getSpecies(eIds[2]).duelPower, 2, 2)
        )
    }

    var pieces by remember { mutableStateOf(buildInitialPieces()) }
    var selectedUid by remember { mutableStateOf<String?>(null) }
    var isPlayerTurn by remember { mutableStateOf(true) }
    var statusText by remember { mutableStateOf("Tap one of your pieces, then move toward the Gold Goal!") }
    var spinResult by remember { mutableStateOf<DuelSpinResult?>(null) }
    var winner by remember { mutableStateOf<String?>(null) } // PLAYER / ENEMY

    val inf = rememberInfiniteTransition(label = "duel")
    val t by inf.animateFloat(0f, 31.4f, infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart), label = "dt")

    fun resolveClash(attacker: DuelPiece, defender: DuelPiece) {
        val atkSp = GameCatalog.getSpecies(attacker.speciesId)
        val defSp = GameCatalog.getSpecies(defender.speciesId)
        val typeMult = GameCatalog.typeMultiplier(atkSp.primaryType, defSp)
        val atkRoll = (attacker.power * (0.7f + Random.nextFloat() * 0.65f) * typeMult).toInt()
        val defRoll = (defender.power * (0.7f + Random.nextFloat() * 0.65f)).toInt()
        val atkMove = atkSp.moves[1].name
        val defMove = defSp.moves[1].name
        val wonBy = when {
            atkRoll > defRoll -> attacker.uid
            defRoll > atkRoll -> defender.uid
            else -> "DRAW"
        }
        spinResult = DuelSpinResult(
            playerSpeciesName = if (attacker.isPlayer) atkSp.name else defSp.name,
            enemySpeciesName = if (attacker.isPlayer) defSp.name else atkSp.name,
            playerAttack = if (attacker.isPlayer) atkMove else defMove,
            enemyAttack = if (attacker.isPlayer) defMove else atkMove,
            playerPower = if (attacker.isPlayer) atkRoll else defRoll,
            enemyPower = if (attacker.isPlayer) defRoll else atkRoll,
            winner = when (wonBy) {
                attacker.uid -> if (attacker.isPlayer) "YOU" else opponentName
                defender.uid -> if (defender.isPlayer) "YOU" else opponentName
                else -> "DRAW"
            },
            typeNote = if (typeMult >= 1.5f) "Type Advantage!" else if (typeMult <= 0.7f) "Resisted" else ""
        )
        sound.playAttackHit(wonBy == attacker.uid)
        if (wonBy != "DRAW") {
            val loserUid = if (wonBy == attacker.uid) defender.uid else attacker.uid
            pieces = pieces.filterNot { it.uid == loserUid }
            val pLeft = pieces.count { it.isPlayer }
            val eLeft = pieces.count { !it.isPlayer }
            if (eLeft == 0) {
                winner = "PLAYER"
                sound.playVictory()
            } else if (pLeft == 0) {
                winner = "ENEMY"
                sound.playDefeat()
            }
        }
    }

    fun runEnemyTurn() {
        scope.launch {
            delay(650L)
            if (winner != null) return@launch
            val enemies = pieces.filter { !it.isPlayer }
            val players = pieces.filter { it.isPlayer }
            if (enemies.isEmpty() || players.isEmpty()) return@launch
            val mover = enemies.minByOrNull { abs(it.row - goalPlayer.first) + abs(it.col - goalPlayer.second) }!!
            val target = players.minByOrNull { abs(it.row - mover.row) + abs(it.col - mover.col) }!!

            val nr = (mover.row + (if (target.row > mover.row) 1 else if (target.row < mover.row) -1 else 0)).coerceIn(0, rows - 1)
            val nc = (mover.col + (if (nr == mover.row) if (target.col > mover.col) 1 else -1 else 0)).coerceIn(0, cols - 1)
            val occupant = pieces.firstOrNull { it.row == nr && it.col == nc }
            if (occupant != null && occupant.isPlayer) {
                resolveClash(mover, occupant)
            } else if (occupant == null) {
                pieces = pieces.map { if (it.uid == mover.uid) it.copy(row = nr, col = nc) else it }
                sound.playStep()
                if (nr == goalPlayer.first && nc == goalPlayer.second) {
                    winner = "ENEMY"
                    sound.playDefeat()
                }
            }
            if (winner == null) {
                isPlayerTurn = true
                statusText = "Your turn! Reach row 1 Gold Goal or KO rival squad."
            }
        }
    }

    fun onTileTap(r: Int, c: Int) {
        if (!isPlayerTurn || winner != null) return
        val tappedPiece = pieces.firstOrNull { it.row == r && it.col == c }
        val sel = pieces.firstOrNull { it.uid == selectedUid }

        if (tappedPiece != null && tappedPiece.isPlayer) {
            selectedUid = tappedPiece.uid
            statusText = "${GameCatalog.getSpecies(tappedPiece.speciesId).name} selected (MP ${tappedPiece.mp} • PWR ${tappedPiece.power})"
            sound.playSelect()
            return
        }
        if (sel != null) {
            val dist = abs(r - sel.row) + abs(c - sel.col)
            if (dist in 1..sel.mp) {
                if (tappedPiece != null && !tappedPiece.isPlayer) {
                    selectedUid = null
                    isPlayerTurn = false
                    resolveClash(sel, tappedPiece)
                    if (winner == null) runEnemyTurn()
                } else if (tappedPiece == null) {
                    pieces = pieces.map { if (it.uid == sel.uid) it.copy(row = r, col = c) else it }
                    selectedUid = null
                    sound.playStep()
                    if (r == goalEnemy.first && c == goalEnemy.second) {
                        winner = "PLAYER"
                        sound.playVictory()
                    } else {
                        isPlayerTurn = false
                        statusText = "$opponentName is thinking..."
                        runEnemyTurn()
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF171C3A), CanopyDeep)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("duel_close_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Strategic Duel Board", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("vs $opponentName", style = MaterialTheme.typography.labelSmall, color = SunGold)
                }
                Spacer(Modifier.size(48.dp))
            }

            // Status bar
            Surface(
                color = CanopySurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (isPlayerTurn) EmeraldPrimary else CoralFlame),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(10.dp)
                )
            }

            // 5x5 Tactical Duel Board
            val selectedPiece = pieces.firstOrNull { it.uid == selectedUid }
            Surface(
                color = CanopyDeep.copy(alpha = 0.8f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(2.dp, ArcaneCyan.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().aspectRatio(1f)
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (c in 0 until cols) {
                                val piece = pieces.firstOrNull { it.row == r && it.col == c }
                                val isEnemyGoal = (r to c) == goalEnemy
                                val isPlayerGoal = (r to c) == goalPlayer
                                val inRange = selectedPiece != null && (abs(r - selectedPiece.row) + abs(c - selectedPiece.col) in 1..selectedPiece.mp) && (piece == null || !piece.isPlayer)
                                val tileColor = when {
                                    isEnemyGoal -> SunGold.copy(alpha = 0.34f)
                                    isPlayerGoal -> EmeraldPrimary.copy(alpha = 0.30f)
                                    inRange -> ArcaneCyan.copy(alpha = 0.25f)
                                    (r + c) % 2 == 0 -> CanopySurface
                                    else -> CanopySurfaceHigh
                                }
                                Surface(
                                    color = tileColor,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        if (piece?.uid == selectedUid || inRange) 2.dp else 1.dp,
                                        when {
                                            piece?.uid == selectedUid -> EmeraldPrimary
                                            inRange && piece != null -> CoralFlame
                                            inRange -> ArcaneCyan
                                            isEnemyGoal -> SunGold
                                            isPlayerGoal -> EmeraldPrimary
                                            else -> CanopyOutline.copy(alpha = 0.4f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clickable { onTileTap(r, c) }
                                        .testTag("duel_tile_${r}_${c}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if ((isEnemyGoal || isPlayerGoal) && piece == null) {
                                            Icon(
                                                Icons.Filled.Flag,
                                                contentDescription = "Goal pad",
                                                tint = if (isEnemyGoal) SunGold else EmeraldPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        piece?.let { dp ->
                                            val sp = GameCatalog.getSpecies(dp.speciesId)
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(3.dp)
                                                    .background(
                                                        if (dp.isPlayer) EmeraldPrimary.copy(alpha = 0.24f)
                                                        else CoralFlame.copy(alpha = 0.24f),
                                                        CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CreatureSpriteView(
                                                    species = sp,
                                                    size = 46.dp,
                                                    timeSec = t + dp.speciesId,
                                                    shiny = dp.shiny,
                                                    facingRight = dp.isPlayer
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Spin Clash Readout Card
            spinResult?.let { sr ->
                Surface(
                    color = CanopySurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SunGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(sr.playerSpeciesName, style = MaterialTheme.typography.titleSmall, color = EmeraldPrimary)
                            Text("${sr.playerAttack} • ${sr.playerPower}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("WHEEL CLASH", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(sr.winner, style = MaterialTheme.typography.labelLarge, color = SunGold)
                            if (sr.typeNote.isNotBlank()) Text(sr.typeNote, style = MaterialTheme.typography.labelSmall, color = ArcaneCyan)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(sr.enemySpeciesName, style = MaterialTheme.typography.titleSmall, color = CoralFlame)
                            Text("${sr.enemyAttack} • ${sr.enemyPower}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }
            } ?: Spacer(Modifier.height(52.dp))

            Text(
                "Victory: Capture the Gold Goal pad or KO all rival pieces.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        winner?.let { w ->
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = CanopyBase,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(2.dp, if (w == "PLAYER") SunGold else CoralFlame),
                    modifier = Modifier.padding(24.dp).fillMaxWidth()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Text(
                            if (w == "PLAYER") "DUEL WON!" else "DUEL LOST",
                            style = MaterialTheme.typography.displayLarge,
                            color = if (w == "PLAYER") SunGold else CoralFlame
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (w == "PLAYER") "Masterful positioning! Earned +420 XP & +220 Coins." else "Regroup your team and challenge again!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = { if (w == "PLAYER") onVictory() else onClose() },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = EmeraldOnPrimary),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("duel_result_button")
                        ) {
                            Text(if (w == "PLAYER") "CLAIM DUEL REWARDS" else "BACK TO ARENA", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

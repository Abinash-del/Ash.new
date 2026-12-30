package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import com.example.ui.theme.*

@Composable
fun ArenaHubScreen(
    profile: TrainerProfile,
    tournamentProgress: Map<String, Int>,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onStartRealTime: (enemySpeciesId: Int, level: Int, isBoss: Boolean, rewardStoneId: String?) -> Unit,
    onStartTournamentCup: (TournamentCupDef) -> Unit,
    onStartDuel: (opponentName: String) -> Unit
) {
    val arenaPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_arena_stadium_1798603787695) else null
    val megaPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_mega_island) else null
    val trainerLvl = profile.trainerLevel.toInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanopyDeep)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        TrainerTopBar(profile = profile, isMuted = isMuted, onToggleMute = onToggleMute)
        Spacer(Modifier.height(12.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("Battle Stadium", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Text(
                    "Real-time UNITE-style clashes, tactical Duel boards & Mega Stone Guardian Raids.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            // Real-Time Battle Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.5.dp, EmeraldPrimary.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box {
                        AsyncImage(
                            model = R.drawable.img_arena_stadium_1798603787695,
                            contentDescription = "Real-time crystal battle amphitheater",
                            placeholder = arenaPreview,
                            error = arenaPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(175.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(175.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, CanopyDeep.copy(alpha = 0.94f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, tint = SunGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("REAL-TIME ARENA", style = MaterialTheme.typography.labelSmall, color = SunGold)
                            }
                            Text("UNITE-Style 3D Action Match", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onStartRealTime(448, (trainerLvl + 2).coerceAtLeast(6), false, null) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = EmeraldOnPrimary),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("start_realtime_battle_button")
                                ) {
                                    Text("Quick Match", style = MaterialTheme.typography.labelLarge)
                                }
                                Button(
                                    onClick = { onStartRealTime(6, (trainerLvl + 4).coerceAtLeast(12), false, null) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CanopySurfaceHigh, contentColor = TextPrimary),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("vs Charizard", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            // 3-Round Tournament Cup Brackets
            item {
                Text("Tournament Cup Brackets", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(
                    "Conquer 3 weather-shifted rounds to earn massive XP, coins & Mega Stones.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GameCatalog.tournamentCups.forEach { cup ->
                        val cleared = tournamentProgress[cup.id] ?: 0
                        val nextRound = (cleared + 1).coerceAtMost(cup.rounds.size)
                        val isChampion = cleared >= cup.rounds.size
                        Surface(
                            color = CanopySurface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.5.dp, if (isChampion) SunGold else cup.accentColor.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cup.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(cup.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    Button(
                                        onClick = { onStartTournamentCup(cup) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isChampion) SunGold else cup.accentColor,
                                            contentColor = CanopyDeep
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("tournament_cup_${cup.id}")
                                    ) {
                                        Text(if (isChampion) "REPLAY" else "ROUND $nextRound", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    cup.rounds.forEach { r ->
                                        val won = r.roundNumber <= cleared
                                        Surface(
                                            color = if (won) EmeraldPrimary.copy(alpha = 0.25f) else CanopySurfaceHigh,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, if (won) EmeraldPrimary else Color(r.weather.accentHex).copy(alpha = 0.5f)),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    if (won) "R${r.roundNumber} ✓" else r.title.take(7),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (won) EmeraldPrimary else TextPrimary,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    r.weather.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(r.weather.accentHex),
                                                    maxLines = 1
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

            // Strategic Duel Board Card
            item {
                Surface(
                    color = CanopySurface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.5.dp, ArcaneCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = ArcaneCyan.copy(alpha = 0.2f), shape = CircleShape) {
                                Icon(Icons.Filled.GridView, contentDescription = null, tint = ArcaneCyan, modifier = Modifier.padding(8.dp).size(22.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Strategic Duel Board", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text("5×5 tactical movement, MP range & spin-wheel clashes", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onStartDuel("Ace Rival Mara") },
                                colors = ButtonDefaults.buttonColors(containerColor = ArcaneCyan, contentColor = CanopyDeep),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("start_duel_button")
                            ) {
                                Text("Duel Mara", style = MaterialTheme.typography.labelLarge)
                            }
                            Button(
                                onClick = { onStartDuel("Champion Kael") },
                                colors = ButtonDefaults.buttonColors(containerColor = CanopySurfaceHigh, contentColor = TextPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Champion Duel", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Mega Guardian Raid Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.5.dp, ShinyMagenta.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box {
                        AsyncImage(
                            model = R.drawable.img_mega_island,
                            contentDescription = "Mega Stone Island Guardian Raid",
                            placeholder = megaPreview,
                            error = megaPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(165.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(165.dp)
                                .background(
                                    Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF1A1038).copy(alpha = 0.94f)))
                                )
                        )
                        Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                            ShinyBadge()
                            Spacer(Modifier.height(4.dp))
                            Text("Mega Guardian Boss Raid", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text("Defeat Mega Mewtwo Y to claim Mewtwonite Y & huge XP", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { onStartRealTime(150, 35, true, "mewtwonite_y") },
                                colors = ButtonDefaults.buttonColors(containerColor = ShinyMagenta, contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("start_mega_raid_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Challenge Guardian", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Franchise-Inspired Challenge Modes (UNITE, Legends: Z-A / Arceus, Stadium, Mystery Dungeon)
            item {
                Text("Franchise Challenge Modes", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(
                    "Jump into real-time clashes inspired by iconic Pokémon eras & spin-offs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GameCatalog.arenaChallenges.forEach { mode ->
                        Surface(
                            color = CanopySurface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, mode.accentColor.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CreatureSpriteView(
                                    species = GameCatalog.getSpecies(mode.enemySpeciesId),
                                    size = 54.dp,
                                    animState = AnimState.IDLE
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mode.tag, style = MaterialTheme.typography.labelSmall, color = mode.accentColor)
                                    Text(mode.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Button(
                                    onClick = {
                                        onStartRealTime(
                                            mode.enemySpeciesId,
                                            (trainerLvl + mode.levelOffset).coerceAtLeast(8),
                                            mode.isBoss,
                                            mode.rewardStoneId
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = mode.accentColor,
                                        contentColor = CanopyDeep
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("arena_mode_${mode.id}")
                                ) {
                                    Text("PLAY", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // Franchise Eras Explorer (Gen I – Gen IX, Legends: Z-A, Pokopia, Champions)
            item {
                Surface(
                    color = CanopyBase,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, CanopyOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Pokémon Eras & Generations (I–IX)", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            "Tap any generation to challenge its iconic Pokémon right away.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        GameCatalog.franchiseEras.forEach { era ->
                            Surface(
                                color = CanopySurface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, era.color.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onStartRealTime(
                                            era.enemySpeciesId,
                                            (trainerLvl + 4).coerceAtLeast(10),
                                            era.isBoss,
                                            null
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(10.dp).clip(CircleShape).background(era.color)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${era.eraLabel} • ${era.titles}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(era.highlight, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    Text("BATTLE", style = MaterialTheme.typography.labelSmall, color = era.color)
                                }
                            }
                        }
                    }
                }
            }

            // Battle Role Legend
            item {
                Surface(
                    color = CanopyBase,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, CanopyOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Groups, contentDescription = null, tint = SunGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Competitive Roles • Wins: ${profile.battleWins} Arena / ${profile.duelWins} Duel", style = MaterialTheme.typography.labelSmall, color = SunGold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            BattleRole.entries.take(3).forEach { r ->
                                Surface(color = r.color.copy(alpha = 0.16f), shape = CircleShape) {
                                    Text(r.label, style = MaterialTheme.typography.labelSmall, color = r.color, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            BattleRole.entries.drop(3).forEach { r ->
                                Surface(color = r.color.copy(alpha = 0.16f), shape = CircleShape) {
                                    Text(r.label, style = MaterialTheme.typography.labelSmall, color = r.color, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

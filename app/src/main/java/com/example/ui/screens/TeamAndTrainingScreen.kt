package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.theme.*

@Composable
fun TeamAndTrainingScreen(
    profile: TrainerProfile,
    creatures: List<CaughtCreature>,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onTrain: (CaughtCreature, String) -> Unit,
    onEvolve: (CaughtCreature) -> Unit,
    onToggleInTeam: (CaughtCreature) -> Unit,
    onSetPartner: (CaughtCreature) -> Unit,
    onBuyBalls: (BallType) -> Unit
) {
    val inf = rememberInfiniteTransition(label = "teamAnim")
    val animT by inf.animateFloat(0f, 62.8f, infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart), label = "tt")
    val teamCount = creatures.count { it.inTeam }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanopyDeep)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        TrainerTopBar(profile = profile, isMuted = isMuted, onToggleMute = onToggleMute)
        Spacer(Modifier.height(10.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("Team & Training", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Text(
                    "Active Squad: $teamCount/6 • Feed, play, boost friendship & evolve!",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            if (creatures.isEmpty()) {
                item {
                    Surface(
                        color = CanopySurface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Catch wild Pokémon in Viridian Forest to build your squad!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(creatures, key = { it.id }) { c ->
                    val sp = GameCatalog.getSpecies(c.speciesId.toInt())
                    val isPartner = c.id == profile.activePartnerId
                    val canEvolve = sp.evolveToId != null && c.level >= 8

                    Surface(
                        color = if (c.inTeam) CanopySurface else CanopyBase,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(
                            if (isPartner) 2.dp else 1.dp,
                            when {
                                isPartner -> EmeraldPrimary
                                c.shiny -> SunGold
                                else -> CanopyOutline
                            }
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("team_creature_${c.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CreatureSpriteView(
                                    species = sp,
                                    size = 64.dp,
                                    timeSec = animT + sp.id,
                                    shiny = c.shiny,
                                    megaActive = c.megaUnlocked
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(sp.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Lv ${c.level}", style = MaterialTheme.typography.labelMedium, color = SunGold)
                                        if (c.shiny) {
                                            Spacer(Modifier.width(6.dp))
                                            ShinyBadge()
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        TypePill(sp.primaryType)
                                        Text(
                                            "HP ${c.maxHp} • ATK ${c.attackStat}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Favorite, contentDescription = "Friendship", tint = ShinyMagenta, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(6.dp))
                                        LinearProgressIndicator(
                                            progress = { (c.friendship / 255f).coerceIn(0f, 1f) },
                                            color = ShinyMagenta,
                                            trackColor = CanopySurfaceHigh,
                                            modifier = Modifier.weight(1f).height(5.dp).clip(CircleShape)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("${c.friendship}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            // Action pills
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ActionChip("Feed", EmeraldPrimary, Modifier.weight(1f)) { onTrain(c, "feed") }
                                ActionChip("Play", ArcaneCyan, Modifier.weight(1f)) { onTrain(c, "play") }
                                ActionChip("Train", SunGold, Modifier.weight(1f)) { onTrain(c, "train") }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onSetPartner(c) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isPartner) EmeraldContainer else CanopySurfaceHigh,
                                        contentColor = if (isPartner) EmeraldPrimary else TextPrimary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (isPartner) "Following" else "Follow Me", style = MaterialTheme.typography.labelSmall)
                                }
                                Button(
                                    onClick = { onToggleInTeam(c) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (c.inTeam) CanopyOutline else EmeraldPrimary,
                                        contentColor = if (c.inTeam) TextPrimary else EmeraldOnPrimary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (c.inTeam) "In Team" else "Add Team", style = MaterialTheme.typography.labelSmall)
                                }
                                if (canEvolve) {
                                    Button(
                                        onClick = { onEvolve(c) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ShinyMagenta, contentColor = CanopyDeep),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).testTag("evolve_button_${c.id}")
                                    ) {
                                        Text("EVOLVE", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Poké Mart Ball Shop
            item {
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = CanopyBase,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, SunGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = SunGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Ranger Supply Shop", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        }
                        Text("Restock capture spheres using earned PokéCoins (${profile.coins}c)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(BallType.POKE_BALL, BallType.GREAT_BALL, BallType.ULTRA_BALL).forEach { bt ->
                                Surface(
                                    color = CanopySurface,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, bt.color.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onBuyBalls(bt) }
                                        .testTag("buy_${bt.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("+5 ${bt.label.substringBefore(" ")}", style = MaterialTheme.typography.labelSmall, color = bt.color)
                                        Text("${bt.cost * 5}c", style = MaterialTheme.typography.labelMedium, color = SunGold)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun ActionChip(label: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(vertical = 11.dp).fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

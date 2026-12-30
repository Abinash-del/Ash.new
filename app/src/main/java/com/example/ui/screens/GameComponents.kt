package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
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
import com.example.data.*
import com.example.ui.theme.*
import com.example.viewmodel.ToastEvent

@Composable
fun TypePill(type: PokemonType, modifier: Modifier = Modifier) {
    Surface(
        color = type.color.copy(alpha = 0.22f),
        shape = CircleShape,
        border = BorderStroke(1.dp, type.color.copy(alpha = 0.65f)),
        modifier = modifier
    ) {
        Text(
            text = type.label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
            color = type.color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ShinyBadge(modifier: Modifier = Modifier) {
    Surface(
        color = ShinyMagenta.copy(alpha = 0.24f),
        shape = CircleShape,
        border = BorderStroke(1.dp, SunGold.copy(alpha = 0.8f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = "Shiny", tint = SunGold, modifier = Modifier.size(11.dp))
            Spacer(Modifier.width(3.dp))
            Text("SHINY", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = SunGold)
        }
    }
}

@Composable
fun RarityStars(rarity: Rarity, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        repeat(rarity.stars) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = rarity.color, modifier = Modifier.size(12.dp))
        }
    }
}

@Composable
fun TrainerTopBar(
    profile: TrainerProfile,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val curLevel = profile.trainerLevel.toInt()
    val startXp = GameCatalog.xpForLevel(curLevel)
    val nextXp = GameCatalog.xpForLevel((curLevel + 1).coerceAtMost(50))
    val frac = if (nextXp > startXp) ((profile.xp - startXp).toFloat() / (nextXp - startXp)).coerceIn(0f, 1f) else 1f
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_trainer_avatar) else null

    Surface(
        color = CanopyDeep.copy(alpha = 0.84f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, CanopyOutline.copy(alpha = 0.85f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = R.drawable.img_trainer_avatar,
                contentDescription = "Trainer avatar",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(40.dp).clip(CircleShape)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(profile.displayName, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
                    Spacer(Modifier.width(6.dp))
                    Surface(color = SunGold.copy(alpha = 0.22f), shape = CircleShape) {
                        Text(
                            text = "LV $curLevel",
                            style = MaterialTheme.typography.labelSmall,
                            color = SunGold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { frac },
                    color = EmeraldPrimary,
                    trackColor = CanopySurfaceHigh,
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(color = SunGoldContainer, shape = CircleShape) {
                Text(
                    text = "${profile.coins}c",
                    style = MaterialTheme.typography.labelSmall,
                    color = SunGold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
            IconButton(onClick = onToggleMute, modifier = Modifier.testTag("sound_toggle_button")) {
                Icon(
                    imageVector = if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                    contentDescription = if (isMuted) "Unmute audio" else "Mute audio",
                    tint = if (isMuted) TextMuted else EmeraldPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun FloatingGameToast(toast: ToastEvent?, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        toast?.let {
            Surface(
                color = if (it.isGold) Color(0xFF3A2404).copy(alpha = 0.95f) else CanopySurface.copy(alpha = 0.96f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, if (it.isGold) SunGold else EmeraldPrimary),
                shadowElevation = 8.dp,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(it.title, style = MaterialTheme.typography.labelLarge, color = if (it.isGold) SunGold else EmeraldPrimary)
                    Text(it.subtitle, style = MaterialTheme.typography.bodySmall, color = TextPrimary, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/**
 * Interactive World Map displaying all 8 3D islands across ocean routes,
 * live trainer pin, discovered vs locked regions, and dungeon/Pokémon markers.
 */
@Composable
fun BiomePickerDialog(
    currentBiome: Biome,
    trainerLevel: Int,
    weatherCycleIndex: Int,
    onSelectBiome: (Biome) -> Unit,
    onDismiss: () -> Unit
) {
    val mapPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_world_map_1798603788625) else null
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(onClick = onDismiss)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CanopyBase,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, ArcaneCyan.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("3D Archipelago Map", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("Tap any unlocked island to sail & explore • Mega Island: Lv 45", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close map", tint = TextSecondary)
                    }
                }
                Spacer(Modifier.height(10.dp))

                // Interactive Painted Archipelago World Map with Live Weather Alerts
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, ArcaneCyan.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth().height(236.dp)
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0A2438))
                    ) {
                        val mapW = maxWidth
                        val mapH = maxHeight

                        AsyncImage(
                            model = R.drawable.img_world_map_1798603788625,
                            contentDescription = "PokeRealm 3D Archipelago World Map",
                            placeholder = mapPreview,
                            error = mapPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF071A2B).copy(alpha = 0.22f))
                        )

                        // Sea travel routes between islands
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val entries = Biome.entries
                            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                            for (i in 0 until entries.size - 1) {
                                val a = entries[i]
                                val b = entries[i + 1]
                                drawLine(
                                    color = ArcaneCyan.copy(alpha = 0.45f),
                                    start = Offset(a.mapX * size.width, a.mapY * size.height),
                                    end = Offset(b.mapX * size.width, b.mapY * size.height),
                                    strokeWidth = 2.dp.toPx(),
                                    pathEffect = dash
                                )
                            }
                        }

                        // Island Marker Nodes + Live Weather Alert Dots
                        Biome.entries.forEach { b ->
                            val unlocked = trainerLevel >= b.minTrainerLevel
                            val isHere = b == currentBiome
                            val w = GameCatalog.forecastWeatherAt(b, weatherCycleIndex)
                            val nx = mapW * b.mapX - 24.dp
                            val ny = mapH * b.mapY - 24.dp
                            Box(
                                modifier = Modifier
                                    .offset(x = nx, y = ny)
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isHere -> EmeraldPrimary
                                            b.isIsland && unlocked -> ShinyMagenta
                                            unlocked -> b.groundColor.copy(alpha = 0.92f)
                                            else -> Color(0xFF1F2937).copy(alpha = 0.88f)
                                        }
                                    )
                                    .clickable { onSelectBiome(b) }
                                    .testTag("map_node_${b.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = if (isHere) Icons.Filled.Explore else if (!unlocked) Icons.Filled.Lock else Icons.Filled.AutoAwesome,
                                        contentDescription = b.title,
                                        tint = if (isHere) CanopyDeep else if (!unlocked) SunGold else Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = b.title.substringBefore(" ").take(5),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                        color = if (isHere) CanopyDeep else Color.White
                                    )
                                }
                                // Tiny weather alert dot on corner
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color(w.accentHex))
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(210.dp)
                ) {
                    items(Biome.entries) { biome ->
                        val unlocked = trainerLevel >= biome.minTrainerLevel
                        val selected = biome == currentBiome
                        val forecast = GameCatalog.forecastWeatherAt(biome, weatherCycleIndex)
                        val wFx = GameCatalog.weatherEffect(forecast)
                        Surface(
                            color = if (biome.isIsland) Color(0xFF281F4A) else biome.canopyColor.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                when {
                                    selected -> EmeraldPrimary
                                    biome.isIsland -> ShinyMagenta
                                    else -> CanopyOutline
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectBiome(biome) }
                                .testTag("biome_${biome.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(biome.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Surface(color = Color(forecast.accentHex).copy(alpha = 0.22f), shape = CircleShape) {
                                            Text(
                                                forecast.label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = Color(forecast.accentHex),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (biome.isIsland) {
                                            ShinyBadge()
                                        }
                                    }
                                    Text(
                                        "${biome.dungeonName} • ${wFx.boostedTypes.firstOrNull()?.label ?: "All"} +${wFx.spawnBoostPercent}% • Shiny +${wFx.shinyBonusPercent}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                if (!unlocked) {
                                    Surface(color = Color.Black.copy(alpha = 0.45f), shape = CircleShape) {
                                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = SunGold, modifier = Modifier.size(12.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("LV ${biome.minTrainerLevel}", style = MaterialTheme.typography.labelSmall, color = SunGold)
                                        }
                                    }
                                } else {
                                    Text(
                                        if (selected) "HERE" else "TRAVEL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldPrimary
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

@Composable
fun CatchSummaryOverlay(
    summary: GameModal.CatchSummary,
    onDone: () -> Unit
) {
    val inf = rememberInfiniteTransition(label = "sum")
    val t by inf.animateFloat(0f, 31.4f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart), label = "st")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.84f))
            .padding(22.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CanopyBase,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(2.dp, if (summary.shiny) SunGold else EmeraldPrimary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (summary.shiny) "SHINY POKÉMON REGISTERED!" else "CAUGHT & REGISTERED!",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (summary.shiny) SunGold else EmeraldPrimary
                )
                Spacer(Modifier.height(8.dp))
                CreatureSpriteView(
                    species = summary.species,
                    size = 156.dp,
                    timeSec = t,
                    shiny = summary.shiny,
                    animState = AnimState.VICTORY
                )
                Text(summary.species.name, style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TypePill(summary.species.primaryType)
                    summary.species.secondaryType?.let { TypePill(it) }
                    if (summary.shiny) ShinyBadge()
                }
                Spacer(Modifier.height(10.dp))
                Text(summary.species.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center)
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SummaryStat("LVL", "${summary.level}")
                    SummaryStat("HP", "${summary.species.baseHp}")
                    SummaryStat("ATK", "${summary.species.baseAttack}")
                    SummaryStat("XP", "+${summary.xpGain}")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (summary.addedToTeam) "Added directly to your active squad! (+${summary.coinGain}c)"
                    else "Stored safely in your Pokémon Collection! (+${summary.coinGain}c)",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onDone,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = EmeraldOnPrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("catch_summary_done_button")
                ) {
                    Text("Continue Adventure", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.titleMedium, color = SunGold)
    }
}

@Composable
fun DungeonPuzzleDialog(
    treasure: DungeonTreasure,
    onSolved: () -> Unit,
    onDismiss: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val sequence = listOf("Water", "Electric", "Dragon")
    val choices = listOf("Electric", "Dragon", "Water")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.80f))
            .clickable(onClick = onDismiss)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CanopyBase,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, SunGold),
            modifier = Modifier.fillMaxWidth().clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.Inventory2, contentDescription = null, tint = SunGold, modifier = Modifier.size(36.dp))
                Spacer(Modifier.height(6.dp))
                Text(treasure.title, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Activate the Ancient Runes in order:\nWater → Electric → Dragon",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    choices.forEach { rune ->
                        val unlocked = sequence.indexOf(rune) < step
                        Button(
                            onClick = {
                                if (rune == sequence.getOrNull(step)) {
                                    step++
                                    if (step >= sequence.size) onSolved()
                                } else {
                                    step = 0
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (unlocked) EmeraldPrimary else CanopySurfaceHigh,
                                contentColor = if (unlocked) CanopyDeep else TextPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(rune, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Progress: $step / 3 Runes Lit", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
            }
        }
    }
}

@Composable
fun MegaIslandCinematicOverlay(
    onEnterIsland: () -> Unit,
    onClose: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_mega_island) else null
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.88f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AsyncImage(
                model = R.drawable.img_mega_island,
                contentDescription = "Mega Stone Island discovered",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(24.dp))
            )
            Spacer(Modifier.height(20.dp))
            ShinyBadge()
            Spacer(Modifier.height(10.dp))
            Text("Level 45 Milestone!", style = MaterialTheme.typography.headlineMedium, color = SunGold)
            Text(
                "You have discovered\nMega Stone Island!",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Challenge ancient Guardians to collect Mega Stones and awaken Mega Evolution in real-time battles.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onEnterIsland,
                colors = ButtonDefaults.buttonColors(containerColor = ShinyMagenta, contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("enter_mega_island_button")
            ) {
                Text("ENTER MEGA STONE ISLAND", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onClose,
                colors = ButtonDefaults.buttonColors(containerColor = CanopySurface, contentColor = TextPrimary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Continue Exploring", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun EvolutionCinematicOverlay(
    fromSpecies: PokemonSpecies,
    toSpecies: PokemonSpecies,
    shiny: Boolean,
    onDone: () -> Unit
) {
    val inf = rememberInfiniteTransition(label = "evo")
    val t by inf.animateFloat(0f, 31.4f, infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart), label = "evoT")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(ArcaneCyan.copy(alpha = 0.45f), CanopyDeep.copy(alpha = 0.96f)))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Text("EVOLUTION COMPLETE!", style = MaterialTheme.typography.labelLarge, color = SunGold)
            Spacer(Modifier.height(10.dp))
            Text("${fromSpecies.name} → ${toSpecies.name}", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Spacer(Modifier.height(16.dp))
            CreatureSpriteView(
                species = toSpecies,
                size = 210.dp,
                timeSec = t,
                shiny = shiny,
                animState = AnimState.VICTORY
            )
            Spacer(Modifier.height(16.dp))
            Text("Stats surged & Pokédex updated!", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onDone,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = EmeraldOnPrimary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("evolution_done_button")
            ) {
                Text("Awesome!", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

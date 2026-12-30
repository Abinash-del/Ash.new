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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.theme.*

@Composable
fun PokedexScreen(
    profile: TrainerProfile,
    allSpecies: List<PokemonSpecies>,
    dexSyncStatus: String,
    pokedexEntries: List<PokedexEntry>,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onInspectSpecies: (Int) -> Unit
) {
    val filters = listOf(
        "All", "Caught", "Shiny", "Mega",
        "Gen I", "Gen II", "Gen III", "Gen IV", "Gen V", "Gen VI", "Gen VII", "Gen VIII", "Gen IX"
    )
    var selectedFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var inspectedSpeciesId by remember { mutableStateOf<Int?>(null) }

    val activePool = remember(allSpecies) {
        allSpecies.ifEmpty { GameCatalog.speciesList }
    }
    val entryMap = remember(pokedexEntries) { pokedexEntries.associateBy { it.speciesId.toInt() } }
    val filteredList = remember(activePool, selectedFilter, searchQuery, entryMap) {
        val q = searchQuery.trim().lowercase()
        activePool.filter { sp ->
            val e = entryMap[sp.id]
            val matchesFilter = when (selectedFilter) {
                "Caught" -> e?.caught == true
                "Shiny" -> e?.shinyCaught == true || e?.shinySeen == true
                "Mega" -> sp.megaStoneId != null
                "Gen I" -> sp.generation == 1
                "Gen II" -> sp.generation == 2
                "Gen III" -> sp.generation == 3
                "Gen IV" -> sp.generation == 4
                "Gen V" -> sp.generation == 5
                "Gen VI" -> sp.generation == 6
                "Gen VII" -> sp.generation == 7
                "Gen VIII" -> sp.generation == 8
                "Gen IX" -> sp.generation == 9
                else -> true
            }
            val matchesQuery = q.isEmpty() ||
                sp.name.lowercase().contains(q) ||
                sp.id.toString().contains(q.removePrefix("#")) ||
                sp.primaryType.label.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    val caughtCount = entryMap.values.count { it.caught }
    val shinyCount = entryMap.values.count { it.shinyCaught }

    val inf = rememberInfiniteTransition(label = "dexAnim")
    val animT by inf.animateFloat(0f, 62.8f, infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart), label = "dt")

    Box(modifier = Modifier.fillMaxSize().background(CanopyDeep)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            TrainerTopBar(profile = profile, isMuted = isMuted, onToggleMute = onToggleMute)
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("National Pokédex", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text(
                        "Caught $caughtCount / ${activePool.size} • $dexSyncStatus",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldPrimary
                    )
                }
                if (shinyCount > 0) ShinyBadge()
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search any Pokémon, #ID, or type...", style = MaterialTheme.typography.bodySmall, color = TextMuted) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search Pokédex", tint = EmeraldPrimary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = TextMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = CanopyOutline,
                    focusedContainerColor = CanopySurface,
                    unfocusedContainerColor = CanopySurface,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth().testTag("dex_search_input")
            )

            Spacer(Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { f ->
                    val sel = f == selectedFilter
                    Surface(
                        color = if (sel) EmeraldPrimary else CanopySurface,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (sel) EmeraldPrimary else CanopyOutline),
                        modifier = Modifier
                            .clickable { selectedFilter = f }
                            .testTag("dex_filter_${f.lowercase().replace(" ", "_")}")
                    ) {
                        Text(
                            f,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sel) EmeraldOnPrimary else TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (filteredList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = SunGold, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No Pokémon match your filter", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Try searching another name or switching to 'All'!", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filteredList, key = { it.id }) { sp ->
                        val entry = entryMap[sp.id]
                        val isCaught = entry?.caught == true
                        val isSeen = entry?.seen == true
                        Surface(
                            color = CanopySurface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    entry?.shinyCaught == true -> SunGold
                                    isCaught -> EmeraldPrimary.copy(alpha = 0.5f)
                                    else -> CanopyOutline
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    inspectedSpeciesId = sp.id
                                    onInspectSpecies(sp.id)
                                }
                                .testTag("dex_entry_${sp.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = CanopyDeep.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        CreatureSpriteView(
                                            species = sp,
                                            size = 56.dp,
                                            timeSec = animT + (sp.id % 12),
                                            shiny = entry?.shinyCaught == true,
                                            alpha = if (isCaught || isSeen || selectedFilter != "Caught") 1f else 0.35f
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "#${sp.id.toString().padStart(3, '0')}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(sp.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1)
                                        Spacer(Modifier.width(6.dp))
                                        Surface(color = CanopySurfaceHigh, shape = CircleShape) {
                                            Text(
                                                "G${sp.generation}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ArcaneCyan,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (entry?.shinyCaught == true) {
                                            Spacer(Modifier.width(4.dp))
                                            ShinyBadge()
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TypePill(sp.primaryType)
                                        sp.secondaryType?.let { TypePill(it) }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        RarityStars(sp.rarity)
                                        Text(sp.habitat, style = MaterialTheme.typography.bodySmall, color = TextMuted, maxLines = 1)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        when {
                                            isCaught -> "CAUGHT"
                                            isSeen -> "SEEN"
                                            else -> "WILD"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            isCaught -> EmeraldPrimary
                                            isSeen -> SunGold
                                            else -> TextMuted
                                        }
                                    )
                                    if (sp.megaStoneId != null) {
                                        Spacer(Modifier.height(4.dp))
                                        Text("MEGA", style = MaterialTheme.typography.labelSmall, color = ShinyMagenta)
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(14.dp)) }
                }
            }
        }

        // Species detail sheet overlay (reactively refreshes when PokéAPI details arrive!)
        inspectedSpeciesId?.let { id ->
            val sp = remember(activePool, id) { activePool.firstOrNull { it.id == id } ?: GameCatalog.getSpecies(id) }
            val entry = entryMap[sp.id]
            var showShiny by remember(sp.id) { mutableStateOf(entry?.shinyCaught == true) }
            var showMega by remember(sp.id) { mutableStateOf(false) }

            LaunchedEffect(id) {
                onInspectSpecies(id)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f))
                    .clickable { inspectedSpeciesId = null }
                    .padding(18.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = CanopyBase,
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(1.5.dp, if (showMega) ShinyMagenta else if (showShiny) SunGold else sp.primaryType.color),
                    modifier = Modifier.fillMaxWidth().clickable(enabled = false) {}
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("#${sp.id.toString().padStart(3, '0')} ${sp.name}", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            IconButton(onClick = { inspectedSpeciesId = null }) {
                                Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextSecondary)
                            }
                        }

                        Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                            CreatureSpriteView(
                                species = sp,
                                size = 152.dp,
                                timeSec = animT,
                                shiny = showShiny,
                                megaActive = showMega,
                                animState = AnimState.VICTORY
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Surface(
                                color = if (showShiny) SunGold else CanopySurface,
                                shape = CircleShape,
                                modifier = Modifier.clickable { showShiny = !showShiny; showMega = false }
                            ) {
                                Text(
                                    if (showShiny) "★ Shiny View" else "Preview Shiny",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (showShiny) CanopyDeep else SunGold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                            if (sp.megaStoneId != null) {
                                Surface(
                                    color = if (showMega) ShinyMagenta else CanopySurface,
                                    shape = CircleShape,
                                    modifier = Modifier.clickable { showMega = !showMega; showShiny = false }
                                ) {
                                    Text(
                                        sp.megaName ?: "Mega Form",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (showMega) Color.White else ShinyMagenta,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text(sp.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(Modifier.height(10.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatMini("Gen", "GEN ${sp.generation}")
                            StatMini("Height", "${"%.1f".format(sp.heightM)}m")
                            StatMini("Weight", "${"%.1f".format(sp.weightKg)}kg")
                            StatMini("Ability", sp.ability)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Habitat: ${sp.habitat} • Caught: ${entry?.catchCount ?: 0}", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                        sp.evolveMethod?.let {
                            Text("Evolution: $it", style = MaterialTheme.typography.labelSmall, color = SunGold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Signature Moves", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            sp.moves.take(3).forEach { m ->
                                Surface(color = m.type.color.copy(alpha = 0.16f), shape = RoundedCornerShape(10.dp)) {
                                    Text(m.name, style = MaterialTheme.typography.labelSmall, color = m.type.color, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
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
private fun StatMini(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
    }
}

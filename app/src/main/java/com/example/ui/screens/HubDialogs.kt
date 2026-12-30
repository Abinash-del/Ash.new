package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Egg
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ViewInAr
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import com.example.ui.theme.*

@Composable
fun GuildTradeBoardDialog(
    currentUserId: String,
    profile: TrainerProfile,
    creatures: List<CaughtCreature>,
    listings: List<TradeListing>,
    presenceList: List<CoopPresence>,
    onPostTrade: (CaughtCreature, PokemonType) -> Unit,
    onAcceptTrade: (TradeListing, CaughtCreature) -> Unit,
    onCompleteTrade: (TradeListing) -> Unit,
    onCancelTrade: (TradeListing) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_guild_board_1798603787070) else null

    var tabIdx by remember { mutableIntStateOf(0) } // 0=Browse, 1=Post, 2=My Trades
    val spareCreatures = remember(creatures, profile.activePartnerId) {
        if (creatures.size <= 1) emptyList()
        else creatures.filter { it.id != profile.activePartnerId }
    }
    var selectedCreatureId by remember(spareCreatures) { mutableStateOf(spareCreatures.firstOrNull()?.id) }
    var wantedType by remember { mutableStateOf(PokemonType.FIRE) }

    val openOthers = remember(listings, currentUserId) {
        listings.filter { it.status == "OPEN" && it.sellerUid != currentUserId }
    }
    val myListings = remember(listings, currentUserId) {
        listings.filter { it.sellerUid == currentUserId || it.buyerUid == currentUserId }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.80f))
            .clickable(onClick = onDismiss)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CanopyBase,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, SunGold.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(bottom = 14.dp)) {
                Box {
                    AsyncImage(
                        model = R.drawable.img_guild_board_1798603787070,
                        contentDescription = "Coastal Guild Trade Hall",
                        placeholder = preview,
                        error = preview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(128.dp)
                            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(128.dp)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, CanopyBase)))
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Guild Board", tint = Color.White)
                    }
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = SunGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("GUILD TRADE & CO-OP HUB", style = MaterialTheme.typography.labelSmall, color = SunGold)
                        }
                        Text("Live Cloud Trading Board", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    }
                }

                // Co-Op Island Presence strip
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Groups, contentDescription = null, tint = ArcaneCyan, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("ONLINE TRAINERS (${presenceList.size})", style = MaterialTheme.typography.labelSmall, color = ArcaneCyan)
                    }
                    Spacer(Modifier.height(4.dp))
                    if (presenceList.isEmpty()) {
                        Text("Syncing nearby Trainers across the archipelago...", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(presenceList) { p ->
                                val bTitle = Biome.entries.firstOrNull { it.id == p.currentBiomeId }?.title ?: "Island"
                                Surface(
                                    color = CanopySurface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ArcaneCyan.copy(alpha = 0.4f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(EmeraldPrimary))
                                        Spacer(Modifier.width(6.dp))
                                        Column {
                                            Text("${p.trainerName} • Lv ${p.trainerLevel}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                            Text("$bTitle • Raids: ${p.eventClears}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Tabs
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Browse (${openOthers.size})", "Post Spare", "My Trades (${myListings.size})").forEachIndexed { idx, label ->
                        Surface(
                            color = if (tabIdx == idx) EmeraldPrimary else CanopySurfaceHigh,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { tabIdx = idx }
                                .testTag("trade_tab_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (tabIdx == idx) EmeraldOnPrimary else TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(250.dp).padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (tabIdx) {
                        0 -> {
                            if (openOthers.isEmpty()) {
                                item {
                                    Text(
                                        "No open trades from other Trainers yet. Post a spare Pokémon to start!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            items(openOthers) { l ->
                                val offSp = GameCatalog.getSpecies(l.offeredSpeciesId.toInt())
                                val offerMon = spareCreatures.firstOrNull { it.id == selectedCreatureId } ?: spareCreatures.firstOrNull()
                                Surface(
                                    color = CanopySurface,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, if (l.offeredShiny) SunGold else CanopyOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CreatureSpriteView(species = offSp, size = 48.dp, shiny = l.offeredShiny)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${offSp.name} Lv ${l.offeredLevel}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                            Text("From ${l.sellerName} • Wants ${l.wantedType}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                        Button(
                                            onClick = { offerMon?.let { onAcceptTrade(l, it) } },
                                            enabled = offerMon != null,
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = EmeraldOnPrimary),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("TRADE", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                        1 -> {
                            item {
                                if (spareCreatures.isEmpty()) {
                                    Text(
                                        "Catch at least one extra Pokémon before listing a trade. Your active partner stays protected!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SunGold,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                } else {
                                    Text("Select a spare Pokémon to offer:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Spacer(Modifier.height(6.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(spareCreatures) { c ->
                                            val sp = GameCatalog.getSpecies(c.speciesId.toInt())
                                            val sel = c.id == selectedCreatureId
                                            Surface(
                                                color = if (sel) EmeraldPrimary.copy(alpha = 0.25f) else CanopySurface,
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) EmeraldPrimary else CanopyOutline),
                                                modifier = Modifier.clickable { selectedCreatureId = c.id }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(8.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    CreatureSpriteView(species = sp, size = 42.dp, shiny = c.shiny)
                                                    Text(sp.name.take(9), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                                    Text("Lv ${c.level}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = SunGold)
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text("Wanted Type:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Spacer(Modifier.height(6.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(listOf(PokemonType.FIRE, PokemonType.WATER, PokemonType.GRASS, PokemonType.ELECTRIC, PokemonType.ICE, PokemonType.DRAGON, PokemonType.GHOST)) { t ->
                                            val sel = t == wantedType
                                            Surface(
                                                color = if (sel) t.color else CanopySurfaceHigh,
                                                shape = CircleShape,
                                                modifier = Modifier.height(48.dp).clickable { wantedType = t }
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                                    Text(t.label, style = MaterialTheme.typography.labelSmall, color = if (sel) CanopyDeep else TextPrimary)
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    val chosen = spareCreatures.firstOrNull { it.id == selectedCreatureId }
                                    Button(
                                        onClick = { chosen?.let { onPostTrade(it, wantedType) } },
                                        enabled = chosen != null,
                                        colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = CanopyDeep),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("post_trade_listing_button")
                                    ) {
                                        Text("Post Trade Listing", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                        else -> {
                            if (myListings.isEmpty()) {
                                item {
                                    Text("You haven't posted or accepted any trades yet.", style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.padding(12.dp))
                                }
                            }
                            items(myListings) { l ->
                                val offSp = GameCatalog.getSpecies(l.offeredSpeciesId.toInt())
                                val isSeller = l.sellerUid == currentUserId
                                Surface(
                                    color = CanopySurface,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, if (l.status == "ACCEPTED") SunGold else CanopyOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CreatureSpriteView(species = offSp, size = 46.dp, shiny = l.offeredShiny)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${offSp.name} • ${l.status}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                            Text(
                                                if (l.status == "ACCEPTED") "Offer: ${GameCatalog.getSpecies(l.buyerSpeciesId.toInt()).name} by ${l.buyerName}"
                                                else "Wants ${l.wantedType}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                        if (isSeller && l.status == "ACCEPTED") {
                                            Button(onClick = { onCompleteTrade(l) }, colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = CanopyDeep)) {
                                                Text("CLAIM", style = MaterialTheme.typography.labelSmall)
                                            }
                                        } else if (isSeller && l.status == "OPEN") {
                                            Button(onClick = { onCancelTrade(l) }, colors = ButtonDefaults.buttonColors(containerColor = CoralFlame, contentColor = Color.White)) {
                                                Text("CANCEL", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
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
fun ResearchLabDialog(
    profile: TrainerProfile,
    pokedexCount: Int,
    totalSpeciesCount: Int,
    eggs: List<ElementalEgg>,
    useArticulatedRigs: Boolean,
    onToggleRigs: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_research_lab_1798603787310) else null
    val dexFrac = (pokedexCount.toFloat() / totalSpeciesCount.coerceAtLeast(1)).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.80f))
            .clickable(onClick = onDismiss)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CanopyBase,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, ArcaneCyan.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(bottom = 16.dp)) {
                Box {
                    AsyncImage(
                        model = R.drawable.img_research_lab_1798603787310,
                        contentDescription = "Pokémon Research Lab",
                        placeholder = preview,
                        error = preview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, CanopyBase)))
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Lab", tint = Color.White)
                    }
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Science, contentDescription = null, tint = ArcaneCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("POKÉMON RESEARCH LAB", style = MaterialTheme.typography.labelSmall, color = ArcaneCyan)
                        }
                        Text("Eggs, Dex & 3D Lab", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Dex Research Progress
                    Surface(color = CanopySurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, CanopyOutline)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("National Dex Research", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("$pokedexCount / $totalSpeciesCount", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { dexFrac },
                                color = EmeraldPrimary,
                                trackColor = CanopySurfaceHigh,
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape)
                            )
                        }
                    }

                    // Elemental Egg Incubators
                    Surface(color = CanopySurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, SunGold.copy(alpha = 0.45f))) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Egg, contentDescription = null, tint = SunGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Elemental Egg Incubators (${eggs.size} / 3)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            }
                            if (eggs.isEmpty()) {
                                Text(
                                    "Explore any island to find glowing speckled eggs resting on mossy tree stumps!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            } else {
                                eggs.forEach { egg ->
                                    val prog = (egg.stepsWalked / egg.targetSteps).coerceIn(0f, 1f)
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${egg.biome.title} Egg", style = MaterialTheme.typography.labelSmall, color = egg.eggColor)
                                            Text("${egg.stepsWalked.toInt()}m / ${egg.targetSteps.toInt()}m", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                        LinearProgressIndicator(
                                            progress = { prog },
                                            color = egg.spotColor,
                                            trackColor = CanopySurfaceHigh,
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Mega Stone Resonance
                    Surface(color = CanopySurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, ShinyMagenta.copy(alpha = 0.45f))) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ShinyMagenta, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Mega Stones Discovered: ${profile.megaStones.size} / ${GameCatalog.megaStones.size}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(GameCatalog.megaStones) { st ->
                                    val owned = st.id in profile.megaStones
                                    Surface(
                                        color = if (owned) st.color.copy(alpha = 0.25f) else CanopySurfaceHigh,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, if (owned) st.color else CanopyOutline)
                                    ) {
                                        Text(
                                            st.name.take(10),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = if (owned) st.color else TextMuted,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3D Rig / HD Artwork Toggle
                    Button(
                        onClick = onToggleRigs,
                        colors = ButtonDefaults.buttonColors(containerColor = ArcaneCyan, contentColor = CanopyDeep),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("toggle_rig_mode_button")
                    ) {
                        Icon(Icons.Filled.ViewInAr, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (useArticulatedRigs) "World Models: Articulated 3D Rigs" else "World Models: HD Artwork Sprites",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

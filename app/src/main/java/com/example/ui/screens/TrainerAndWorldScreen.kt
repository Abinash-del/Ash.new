package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import com.example.ui.theme.*

@Composable
fun TrainerAndWorldScreen(
    profile: TrainerProfile,
    appearance: TrainerAppearance,
    quests: List<QuestProgress>,
    leaderboard: List<LeaderboardEntry>,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onCustomize: (hair: Int?, outfit: Int?, cap: Int?, throwStyle: Int?) -> Unit,
    onUpdateAppearance: (gender: TrainerGender?, skin: Int?, eyes: Int?, hairCut: Int?, outfitStyle: Int?) -> Unit,
    onUpdateTrainerName: (String) -> Unit,
    onClaimQuest: (QuestDef) -> Unit,
    onEnterMegaIsland: () -> Unit,
    onChallengeStone: (MegaStoneDef) -> Unit,
    onChallengeTrainer: (LeaderboardEntry) -> Unit,
    onSignOut: () -> Unit
) {
    val trainerLvl = profile.trainerLevel.toInt()
    val questMap = quests.associateBy { it.questKey }
    val megaPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_mega_island) else null
    var showRenameDialog by remember { mutableStateOf(false) }
    var draftName by remember(profile.displayName) { mutableStateOf(profile.displayName) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanopyDeep)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        TrainerTopBar(profile = profile, isMuted = isMuted, onToggleMute = onToggleMute)
        Spacer(Modifier.height(10.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Trainer Card + Sign Out
            item {
                Surface(
                    color = CanopySurface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, CanopyOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiveTrainerPortrait(
                            profile = profile,
                            appearance = appearance,
                            modifier = Modifier.size(68.dp).clip(CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    profile.displayName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                IconButton(
                                    onClick = {
                                        draftName = profile.displayName
                                        showRenameDialog = true
                                    },
                                    modifier = Modifier.testTag("edit_trainer_name_button")
                                ) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = "Change trainer name",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Text(
                                "Lv $trainerLvl • ${profile.totalCatches} Caught • ${profile.totalShinies} Shinies",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldPrimary
                            )
                            Text(
                                "Mega Stones: ${profile.megaStones.size}/${GameCatalog.megaStones.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ShinyMagenta
                            )
                        }
                        IconButton(onClick = onSignOut, modifier = Modifier.testTag("sign_out_button")) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out", tint = CoralFlame)
                        }
                    }
                }
            }

            // Mega Stone Island – Level 45 Banner
            item {
                val unlocked = trainerLvl >= 45 || profile.megaIslandUnlocked
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.5.dp, if (unlocked) ShinyMagenta else SunGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box {
                        AsyncImage(
                            model = R.drawable.img_mega_island,
                            contentDescription = "Mega Stone Island sanctuary",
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
                                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), Color(0xFF160E32).copy(alpha = 0.94f)))
                                )
                        )
                        Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (unlocked) Icons.Filled.AutoAwesome else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (unlocked) ShinyMagenta else SunGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (unlocked) "UNLOCKED SANCTUARY" else "UNLOCKS AT LEVEL 45 ($trainerLvl/45)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (unlocked) ShinyMagenta else SunGold
                                )
                            }
                            Text("Mega Stone Island", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { (trainerLvl / 45f).coerceIn(0f, 1f) },
                                color = if (unlocked) ShinyMagenta else SunGold,
                                trackColor = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = onEnterMegaIsland,
                                enabled = unlocked,
                                colors = ButtonDefaults.buttonColors(containerColor = ShinyMagenta, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("mega_island_travel_button")
                            ) {
                                Text(if (unlocked) "Travel to Island" else "Reach Lv 45 to Unlock", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Mega Stones Vault
            item {
                Text("Mega Stone Vault", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameCatalog.megaStones.forEach { stone ->
                        val owned = stone.id in profile.megaStones
                        Surface(
                            color = CanopySurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (owned) stone.color else CanopyOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(34.dp).clip(CircleShape).background(stone.color.copy(alpha = 0.35f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = stone.color, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stone.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("For ${stone.speciesName} • Guardian Lv ${stone.guardianLevel}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                if (owned) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = "Owned", tint = EmeraldPrimary)
                                } else {
                                    Surface(
                                        color = ShinyMagenta.copy(alpha = 0.22f),
                                        shape = CircleShape,
                                        modifier = Modifier.clickable { onChallengeStone(stone) }
                                    ) {
                                        Text("RAID", style = MaterialTheme.typography.labelSmall, color = ShinyMagenta, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quests & Missions
            item {
                Text("Quests & Missions", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
            items(GameCatalog.quests, key = { it.key }) { qDef ->
                val qp = questMap[qDef.key]
                val prog = qp?.progress?.toInt() ?: 0
                val claimed = qp?.claimed == true
                val done = qp?.completed == true || prog >= qDef.target
                Surface(
                    color = CanopySurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (done && !claimed) SunGold else CanopyOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${qDef.category.uppercase()} • ${qDef.title}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(qDef.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { (prog.toFloat() / qDef.target).coerceIn(0f, 1f) },
                                color = if (done) EmeraldPrimary else SunGold,
                                trackColor = CanopySurfaceHigh,
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                            )
                            Text("$prog/${qDef.target} • +${qDef.xpReward} XP • +${qDef.coinReward}c", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Spacer(Modifier.width(10.dp))
                        when {
                            claimed -> Text("DONE", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                            done -> Button(
                                onClick = { onClaimQuest(qDef) },
                                colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = CanopyDeep),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("claim_quest_${qDef.key}")
                            ) {
                                Text("CLAIM", style = MaterialTheme.typography.labelSmall)
                            }
                            else -> Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }
            }

            // Full Trainer Character Customization (Live Preview + 3D Open-World Sync!)
            item {
                Surface(
                    color = CanopySurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, EmeraldPrimary.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LiveTrainerPortrait(
                                profile = profile,
                                appearance = appearance,
                                modifier = Modifier.size(86.dp).clip(RoundedCornerShape(18.dp))
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Trainer Appearance", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text(
                                    "Customize Boy/Girl, skin, eyes, hair & outfit — synced live to your 3D character!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        // Male / Female Selector
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Character", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                TrainerGender.entries.forEach { g ->
                                    val sel = appearance.gender == g
                                    Surface(
                                        color = if (sel) EmeraldPrimary else CanopyBase,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, if (sel) EmeraldPrimary else CanopyOutline),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clickable { onUpdateAppearance(g, null, null, null, null) }
                                            .testTag("gender_${g.name.lowercase()}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                if (g == TrainerGender.MALE) "Boy Trainer" else "Girl Trainer",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (sel) EmeraldOnPrimary else TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        ColorRow("Skin Color", GameCatalog.skinTones, appearance.skinToneIdx) {
                            onUpdateAppearance(null, it, null, null, null)
                        }
                        ColorRow("Eye Color", GameCatalog.eyeColors, appearance.eyeColorIdx) {
                            onUpdateAppearance(null, null, it, null, null)
                        }

                        // Hairstyle Picker
                        ChipOptionRow(
                            label = "Hairstyle",
                            options = GameCatalog.hairCutLabels,
                            selectedIdx = appearance.hairCutIdx
                        ) { onUpdateAppearance(null, null, null, it, null) }

                        ColorRow("Hair Color", GameCatalog.hairColors, profile.hairStyle.toInt()) { onCustomize(it, null, null, null) }

                        // Outfit Style Picker
                        ChipOptionRow(
                            label = "Outfit Style",
                            options = GameCatalog.outfitStyleLabels,
                            selectedIdx = appearance.outfitStyleIdx
                        ) { onUpdateAppearance(null, null, null, null, it) }

                        ColorRow("Outfit Color", GameCatalog.outfitColors, profile.outfitColor.toInt()) { onCustomize(null, it, null, null) }
                        ColorRow("Cap Color", GameCatalog.capColors, profile.capColor.toInt()) { onCustomize(null, null, it, null) }

                        ChipOptionRow(
                            label = "Throw Style",
                            options = GameCatalog.throwStyleLabels.map { it.substringBefore(" ") },
                            selectedIdx = profile.throwStyle.toInt()
                        ) { onCustomize(null, null, null, it) }
                    }
                }
            }

            // Level 1-50 Unlock Roadmap
            item {
                Surface(
                    color = CanopyBase,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, CanopyOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Progression Roadmap (Lv 1–50)", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        GameCatalog.levelMilestones.forEach { m ->
                            val reached = trainerLvl >= m.level
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = when {
                                        m.highlight && reached -> ShinyMagenta
                                        reached -> EmeraldPrimary
                                        else -> CanopySurfaceHigh
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("${m.level}", style = MaterialTheme.typography.labelSmall, color = if (reached) CanopyDeep else TextMuted)
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        m.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (m.highlight) SunGold else if (reached) TextPrimary else TextMuted
                                    )
                                    Text(m.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            // Cloud Leaderboard
            item {
                Surface(
                    color = CanopySurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, SunGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = SunGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Multiplayer Trainers & Rankings", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        }
                        if (leaderboard.isEmpty()) {
                            Text("Win matches or catch Pokémon to appear online and challenge rival trainers!", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        } else {
                            leaderboard.take(8).forEachIndexed { idx, entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("#${idx + 1} ${entry.trainerName}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(
                                            "Lv ${entry.trainerLevel} • ${entry.battleWins + entry.duelWins}W • ★${entry.shinyCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SunGold
                                        )
                                    }
                                    if (entry.userId != profile.userId) {
                                        Surface(
                                            color = EmeraldPrimary.copy(alpha = 0.2f),
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, EmeraldPrimary),
                                            modifier = Modifier
                                                .clickable { onChallengeTrainer(entry) }
                                                .testTag("challenge_trainer_${idx}")
                                        ) {
                                            Text(
                                                "BATTLE",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldPrimary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                            )
                                        }
                                    } else {
                                        Text("YOU", style = MaterialTheme.typography.labelSmall, color = TextMuted)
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

    if (showRenameDialog) {
        val trimmed = draftName.trim()
        val isValid = trimmed.isNotEmpty() && trimmed.length <= 32
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = CanopySurface,
            title = { Text("Change Trainer Name", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Choose the name other Trainers see on your profile and leaderboard. Pokémon always keep their species names.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { if (it.length <= 32) draftName = it },
                        singleLine = true,
                        label = { Text("Trainer Name") },
                        supportingText = { Text("${trimmed.length}/32 characters") },
                        isError = trimmed.isEmpty(),
                        modifier = Modifier.fillMaxWidth().testTag("trainer_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateTrainerName(trimmed)
                        showRenameDialog = false
                    },
                    enabled = isValid,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = EmeraldOnPrimary),
                    modifier = Modifier.testTag("save_trainer_name_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ChipOptionRow(label: String, options: List<String>, selectedIdx: Int, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { idx, text ->
                val sel = idx == selectedIdx
                Surface(
                    color = if (sel) EmeraldPrimary else CanopyBase,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, if (sel) EmeraldPrimary else CanopyOutline),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable { onPick(idx) }
                ) {
                    Text(
                        text,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (sel) EmeraldOnPrimary else TextSecondary,
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 2.dp),
                        maxLines = 1,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveTrainerPortrait(
    profile: TrainerProfile,
    appearance: TrainerAppearance,
    modifier: Modifier = Modifier
) {
    val skin = GameCatalog.skinTones.getOrElse(appearance.skinToneIdx) { GameCatalog.skinTones[1] }
    val eyes = GameCatalog.eyeColors.getOrElse(appearance.eyeColorIdx) { GameCatalog.eyeColors[0] }
    val hair = GameCatalog.hairColors.getOrElse(profile.hairStyle.toInt()) { GameCatalog.hairColors[0] }
    val outfit = GameCatalog.outfitColors.getOrElse(profile.outfitColor.toInt()) { GameCatalog.outfitColors[0] }
    val cap = GameCatalog.capColors.getOrElse(profile.capColor.toInt()) { GameCatalog.capColors[0] }
    val isFemale = appearance.gender == TrainerGender.FEMALE

    Canvas(modifier = modifier.background(Brush.verticalGradient(listOf(Color(0xFF0E3D46), Color(0xFF1A5E4B))))) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        // Flowing back hair / ponytail behind head
        if (appearance.hairCutIdx == 4 || appearance.hairCutIdx == 1 || isFemale) {
            drawRoundRect(
                color = hair,
                topLeft = androidx.compose.ui.geometry.Offset(cx - w * 0.28f, h * 0.24f),
                size = androidx.compose.ui.geometry.Size(w * 0.56f, if (appearance.hairCutIdx == 4) h * 0.55f else h * 0.36f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.18f)
            )
        }
        if (appearance.hairCutIdx == 2) {
            drawOval(
                color = hair,
                topLeft = androidx.compose.ui.geometry.Offset(cx + w * 0.16f, h * 0.22f),
                size = androidx.compose.ui.geometry.Size(w * 0.22f, h * 0.36f)
            )
        }

        // Shoulders & Outfit
        val shoulderW = if (isFemale) w * 0.56f else w * 0.68f
        drawRoundRect(
            color = outfit,
            topLeft = androidx.compose.ui.geometry.Offset(cx - shoulderW / 2f, h * 0.66f),
            size = androidx.compose.ui.geometry.Size(shoulderW, h * 0.40f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.2f)
        )
        // UNITE gold or classic white center stripe
        drawRect(
            color = if (appearance.outfitStyleIdx == 1) SunGold else Color.White.copy(alpha = 0.9f),
            topLeft = androidx.compose.ui.geometry.Offset(cx - w * 0.06f, h * 0.68f),
            size = androidx.compose.ui.geometry.Size(w * 0.12f, h * 0.35f)
        )

        // Neck + Face
        drawRect(skin, androidx.compose.ui.geometry.Offset(cx - w * 0.09f, h * 0.58f), androidx.compose.ui.geometry.Size(w * 0.18f, h * 0.14f))
        drawCircle(skin, radius = w * 0.24f, center = androidx.compose.ui.geometry.Offset(cx, h * 0.45f))

        // Eyes with chosen Eye Color + sparkle highlights
        val eyeY = h * 0.47f
        val eyeOff = w * 0.09f
        drawCircle(Color.White, radius = w * 0.055f, center = androidx.compose.ui.geometry.Offset(cx - eyeOff, eyeY))
        drawCircle(Color.White, radius = w * 0.055f, center = androidx.compose.ui.geometry.Offset(cx + eyeOff, eyeY))
        drawCircle(eyes, radius = w * 0.042f, center = androidx.compose.ui.geometry.Offset(cx - eyeOff, eyeY))
        drawCircle(eyes, radius = w * 0.042f, center = androidx.compose.ui.geometry.Offset(cx + eyeOff, eyeY))
        drawCircle(Color.White, radius = w * 0.015f, center = androidx.compose.ui.geometry.Offset(cx - eyeOff + w * 0.015f, eyeY - w * 0.015f))
        drawCircle(Color.White, radius = w * 0.015f, center = androidx.compose.ui.geometry.Offset(cx + eyeOff + w * 0.015f, eyeY - w * 0.015f))

        // Hair bangs
        drawRoundRect(
            color = hair,
            topLeft = androidx.compose.ui.geometry.Offset(cx - w * 0.24f, h * 0.26f),
            size = androidx.compose.ui.geometry.Size(w * 0.48f, h * 0.14f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.08f)
        )
        // Friendly smile
        drawArc(
            color = Color(0xFF7F1D1D).copy(alpha = 0.7f),
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(cx - w * 0.06f, h * 0.52f),
            size = androidx.compose.ui.geometry.Size(w * 0.12f, h * 0.07f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
        )

        // Cap + Visor
        drawArc(
            color = cap,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = androidx.compose.ui.geometry.Offset(cx - w * 0.27f, h * 0.14f),
            size = androidx.compose.ui.geometry.Size(w * 0.54f, h * 0.34f)
        )
        drawRoundRect(
            color = cap.copy(alpha = 0.88f),
            topLeft = androidx.compose.ui.geometry.Offset(cx - w * 0.28f, h * 0.29f),
            size = androidx.compose.ui.geometry.Size(w * 0.56f, h * 0.075f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.05f)
        )
    }
}

@Composable
private fun ColorRow(label: String, colors: List<Color>, selectedIdx: Int, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            colors.forEachIndexed { idx, col ->
                val sel = idx == selectedIdx
                Surface(
                    color = col,
                    shape = CircleShape,
                    border = BorderStroke(if (sel) 3.dp else 1.dp, if (sel) Color.White else CanopyOutline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clickable { onPick(idx) }
                ) {}
            }
        }
    }
}

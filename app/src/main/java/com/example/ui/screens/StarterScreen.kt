package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AnimState
import com.example.data.GameCatalog
import com.example.data.PokemonSpecies
import com.example.ui.theme.*

@Composable
fun StarterScreen(
    isSaving: Boolean,
    onConfirmStarter: (PokemonSpecies) -> Unit
) {
    val starters = remember { GameCatalog.starters }
    var selected by remember { mutableStateOf(starters.first()) }

    val inf = rememberInfiniteTransition(label = "starterAnim")
    val animTime by inf.animateFloat(
        initialValue = 0f,
        targetValue = 62.83f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing), RepeatMode.Restart),
        label = "starterT"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E2A23), CanopyDeep)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("LEVEL 1 ADVENTURE", style = MaterialTheme.typography.labelSmall, color = SunGold)
                Spacer(Modifier.height(6.dp))
                Text("Choose Your Starter", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Your partner will walk beside you across the 3D islands and fight in Real-Time & Duel battles.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }

            // Hero preview with crisp reference-matched 3D render
            Surface(
                color = CanopySurface.copy(alpha = 0.78f),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.5.dp, selected.primaryType.color.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(18.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(196.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        selected.primaryType.color.copy(alpha = 0.34f),
                                        selected.primaryType.color.copy(alpha = 0.10f),
                                        Color.Transparent
                                    )
                                ),
                                shape = androidx.compose.foundation.shape.CircleShape
                            )
                    ) {
                        CreatureSpriteView(
                            species = selected,
                            size = 180.dp,
                            timeSec = animTime,
                            animState = AnimState.VICTORY
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(selected.name, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Spacer(Modifier.width(8.dp))
                        TypePill(selected.primaryType)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${selected.role.label} • Ability: ${selected.ability}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        selected.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 2x2 starter cards featuring strictly Pikachu, Bulbasaur, Squirtle, Charmander
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                starters.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { sp ->
                            val isSelected = sp.id == selected.id
                            Surface(
                                color = if (isSelected) CanopySurfaceHigh else CanopySurface,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(
                                    if (isSelected) 2.dp else 1.dp,
                                    if (isSelected) sp.primaryType.color else CanopyOutline
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selected = sp }
                                    .testTag("starter_${sp.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CreatureSpriteView(
                                        species = sp,
                                        size = 52.dp,
                                        timeSec = animTime + sp.id
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(sp.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(sp.primaryType.label, style = MaterialTheme.typography.labelSmall, color = sp.primaryType.color)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onConfirmStarter(selected) },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = EmeraldOnPrimary),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_starter_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = EmeraldOnPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Beginning Journey...", style = MaterialTheme.typography.labelLarge)
                } else {
                    Text("Begin with ${selected.name}!", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

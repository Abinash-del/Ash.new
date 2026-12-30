package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AnimState
import com.example.data.PokemonSpecies
import com.example.graphics.CreatureRenderer.drawCreature
import com.example.ui.theme.ShinyMagenta
import com.example.ui.theme.SunGold
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Unified crisp creature renderer used across Starter Picker, Catch Screen,
 * Real-Time Arena, Duel Board, Pokédex, Team, and Evolution Cinematics.
 * Uses the high-detail reference-matched 3D transparent PNG sprites when available,
 * with Shiny color-matrix grading, Mega aura rings, and live animations.
 */
@Composable
fun CreatureSpriteView(
    species: PokemonSpecies,
    size: Dp,
    modifier: Modifier = Modifier,
    timeSec: Float = 0f,
    shiny: Boolean = false,
    megaActive: Boolean = false,
    facingRight: Boolean = true,
    alpha: Float = 1f,
    animState: AnimState = AnimState.IDLE
) {
    val bobY = when (animState) {
        AnimState.VICTORY -> -abs(sin(timeSec * 6.5f)) * 12f
        AnimState.RUN -> -abs(sin(timeSec * 12f)) * 9f
        AnimState.DODGE -> -6f
        AnimState.HURT -> sin(timeSec * 42f) * 8f
        AnimState.MEGA -> sin(timeSec * 9f) * 7f
        AnimState.ATTACK -> -abs(sin(timeSec * 14f)) * 5f
        AnimState.SPECIAL -> -8f + sin(timeSec * 11f) * 4f
        AnimState.FAINT -> 12f
        else -> sin(timeSec * 3.1f) * 3.5f
    }
    val lungeX = when (animState) {
        AnimState.ATTACK -> if (facingRight) 10f else -10f
        AnimState.SPECIAL -> if (facingRight) 6f else -6f
        AnimState.DODGE -> if (facingRight) -8f else 8f
        else -> 0f
    }
    val scaleXAbs = when (animState) {
        AnimState.MEGA -> 1.16f + sin(timeSec * 8f) * 0.05f
        AnimState.ATTACK -> 1.18f
        AnimState.SPECIAL -> 1.12f + sin(timeSec * 12f) * 0.04f
        AnimState.RUN -> 1.07f + abs(sin(timeSec * 12f)) * 0.05f
        AnimState.DODGE -> 1.22f
        AnimState.HURT -> 0.88f
        else -> 1f - sin(timeSec * 3.1f) * 0.022f
    }
    val scaleYAbs = when (animState) {
        AnimState.MEGA -> 1.16f + cos(timeSec * 8f) * 0.04f
        AnimState.ATTACK -> 0.94f
        AnimState.SPECIAL -> 1.14f
        AnimState.RUN -> 0.96f + abs(cos(timeSec * 12f)) * 0.06f
        AnimState.DODGE -> 0.84f
        AnimState.HURT -> 1.10f
        else -> 1f + sin(timeSec * 3.1f) * 0.028f
    }
    val rotZ = when (animState) {
        AnimState.FAINT -> if (facingRight) 68f else -68f
        AnimState.HURT -> sin(timeSec * 34f) * 14f
        AnimState.RUN -> if (facingRight) 9f else -9f
        AnimState.DODGE -> if (facingRight) 16f else -16f
        AnimState.ATTACK -> if (facingRight) 12f else -12f
        else -> 0f
    }
    val spriteRes = species.spriteRes
    val spriteModel: Any? = spriteRes ?: species.spriteUrl

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Mega or Shiny energy aura backdrop
        if (megaActive || shiny) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = this.size.minDimension * 0.50f
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                val auraCol = if (megaActive) ShinyMagenta else SunGold
                drawCircle(
                    brush = Brush.radialGradient(listOf(auraCol.copy(alpha = 0.48f), Color.Transparent), c, r),
                    radius = r,
                    center = c
                )
                if (shiny) {
                    repeat(5) { i ->
                        val ang = timeSec * 2.4f + i * 1.256f
                        val sx = c.x + cos(ang) * r * 0.74f
                        val sy = c.y + sin(ang) * r * 0.62f
                        drawCircle(SunGold, 3.2.dp.toPx(), Offset(sx, sy))
                    }
                }
            }
        }

        if (spriteModel != null) {
            val previewPainter = if (LocalInspectionMode.current && spriteRes != null) painterResource(spriteRes) else null
            val colorFilter = when {
                shiny -> {
                    val m = ColorMatrix(
                        floatArrayOf(
                            1.08f, 0.14f, 0.00f, 0f, 18f,
                            0.10f, 0.96f, 0.04f, 0f, 8f,
                            0.00f, 0.10f, 0.82f, 0f, 4f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                    ColorFilter.colorMatrix(m)
                }
                megaActive -> {
                    val m = ColorMatrix(
                        floatArrayOf(
                            1.12f, 0f, 0.14f, 0f, 14f,
                            0f, 0.98f, 0.08f, 0f, 4f,
                            0.12f, 0.06f, 1.20f, 0f, 18f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                    ColorFilter.colorMatrix(m)
                }
                else -> null
            }

            AsyncImage(
                model = spriteModel,
                contentDescription = species.name,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Fit,
                colorFilter = colorFilter,
                alpha = if (animState == AnimState.FAINT) alpha * 0.55f else alpha,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = lungeX
                        translationY = bobY
                        scaleX = scaleXAbs * (if (facingRight) 1f else -1f)
                        scaleY = scaleYAbs
                        rotationZ = rotZ
                    }
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCreature(
                    species = species,
                    center = Offset(this.size.width / 2f, this.size.height * 0.58f),
                    radius = this.size.minDimension * 0.34f,
                    timeSec = timeSec,
                    shiny = shiny,
                    megaActive = megaActive,
                    facingRight = facingRight,
                    alpha = alpha,
                    animState = animState
                )
            }
        }
    }
}

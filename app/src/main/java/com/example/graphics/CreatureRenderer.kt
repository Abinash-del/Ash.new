package com.example.graphics

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.example.data.AnimState
import com.example.data.BallType
import com.example.data.PokemonSpecies
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object CreatureRenderer {

    /**
     * Expressive articulated multi-part 2.5D Canvas renderer for every species,
     * supporting Shiny palettes, Mega Evolution energy forms, and dynamic AnimStates.
     */
    fun DrawScope.drawCreature(
        species: PokemonSpecies,
        center: Offset,
        radius: Float,
        timeSec: Float,
        shiny: Boolean = false,
        megaActive: Boolean = false,
        facingRight: Boolean = true,
        animState: AnimState = AnimState.IDLE,
        alpha: Float = 1f
    ) {
        val bodyColor = when {
            megaActive && species.megaColor != null -> species.megaColor
            shiny -> species.shinyPrimaryColor
            else -> species.primaryColor
        }
        val accentColor = when {
            megaActive && species.megaAccent != null -> species.megaAccent
            shiny -> species.shinyAccentColor
            else -> species.accentColor
        }

        val speedMult = when (animState) {
            AnimState.RUN, AnimState.DODGE -> 2.4f
            AnimState.ATTACK, AnimState.SPECIAL -> 3.0f
            AnimState.VICTORY -> 2.0f
            AnimState.MEGA -> 3.5f
            else -> 1f
        }
        val bob = when (animState) {
            AnimState.JUMP -> -abs(sin(timeSec * 8f)) * radius * 0.55f
            AnimState.VICTORY -> -abs(sin(timeSec * 7f)) * radius * 0.35f
            AnimState.FAINT -> radius * 0.25f
            AnimState.WALK, AnimState.RUN -> -abs(sin(timeSec * 8f * speedMult)) * radius * 0.14f
            else -> sin(timeSec * 3.1f) * radius * 0.08f
        }
        val squash = if (animState == AnimState.HURT) 0.85f else 1f + sin(timeSec * 3.1f) * 0.03f
        val lungeX = when (animState) {
            AnimState.ATTACK -> (if (facingRight) 1f else -1f) * radius * 0.38f * sin(timeSec * 14f).coerceAtLeast(0f)
            AnimState.SPECIAL -> (if (facingRight) 1f else -1f) * radius * 0.18f
            AnimState.HURT -> (if (facingRight) -1f else 1f) * radius * 0.18f
            else -> 0f
        }
        val rotDeg = when (animState) {
            AnimState.FAINT -> if (facingRight) -75f else 75f
            AnimState.HURT -> if (facingRight) -14f else 14f
            AnimState.DODGE -> sin(timeSec * 20f) * 18f
            else -> 0f
        }

        // Ground shadow
        val shadowScale = (1f + bob / (radius * 2.2f)).coerceIn(0.45f, 1.1f)
        drawOval(
            color = Color.Black.copy(alpha = 0.36f * alpha),
            topLeft = Offset(center.x - radius * 0.78f * shadowScale, center.y + radius * 0.55f),
            size = Size(radius * 1.56f * shadowScale, radius * 0.42f * shadowScale)
        )

        // Shiny prismatic halo ring
        if (shiny || megaActive) {
            drawShinyOrMegaAura(center, radius, timeSec, megaActive, accentColor, alpha)
        }

        val cx = center.x + lungeX
        val cy = center.y + bob

        translate(left = cx, top = cy) {
            rotate(degrees = rotDeg, pivot = Offset.Zero) {
                val sx = (if (facingRight) 1f else -1f) * (2f - squash)
                scale(scaleX = sx, scaleY = squash, pivot = Offset.Zero) {
                    val effectiveAlpha = if (species.id == 94) {
                        alpha * (0.86f + 0.14f * sin(timeSec * 4.2f))
                    } else alpha

                    when (species.id) {
                        1 -> drawBulbasaur(radius, timeSec, bodyColor, accentColor, effectiveAlpha)
                        4 -> drawCharmander(radius, timeSec, bodyColor, accentColor, effectiveAlpha)
                        6 -> drawCharizard(radius, timeSec, bodyColor, accentColor, megaActive, effectiveAlpha)
                        7 -> drawSquirtle(radius, timeSec, bodyColor, accentColor, effectiveAlpha)
                        25 -> drawPikachu(radius, timeSec, bodyColor, accentColor, effectiveAlpha)
                        94 -> drawGengar(radius, timeSec, bodyColor, accentColor, megaActive, effectiveAlpha)
                        123 -> drawScyther(radius, timeSec, bodyColor, accentColor, effectiveAlpha)
                        133 -> drawEevee(radius, timeSec, bodyColor, accentColor, effectiveAlpha)
                        149 -> drawDragonite(radius, timeSec, bodyColor, accentColor, effectiveAlpha)
                        150 -> drawMewtwo(radius, timeSec, bodyColor, accentColor, megaActive, effectiveAlpha)
                        448 -> drawLucario(radius, timeSec, bodyColor, accentColor, megaActive, effectiveAlpha)
                        658 -> drawGreninja(radius, timeSec, bodyColor, accentColor, effectiveAlpha)
                        else -> drawPikachu(radius, timeSec, bodyColor, accentColor, effectiveAlpha)
                    }

                    // Hurt flash overlay
                    if (animState == AnimState.HURT) {
                        drawCircle(Color.White.copy(alpha = 0.42f), radius * 0.72f)
                    }
                }
            }
        }

        // Foreground shiny sparkles
        if (shiny) {
            drawShinySparkles(center, radius, timeSec)
        }
    }

    private fun DrawScope.drawShinyOrMegaAura(
        center: Offset,
        radius: Float,
        timeSec: Float,
        megaActive: Boolean,
        accent: Color,
        alpha: Float
    ) {
        val auraColor = if (megaActive) accent else Color(0xFF38BDF8)
        val pulse = 1.05f + 0.14f * sin(timeSec * 5f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    auraColor.copy(alpha = 0.42f * alpha),
                    if (megaActive) Color(0xFFF472B6).copy(alpha = 0.18f * alpha)
                    else Color(0xFFFACC15).copy(alpha = 0.16f * alpha),
                    Color.Transparent
                ),
                center = center,
                radius = radius * 1.6f * pulse
            ),
            radius = radius * 1.6f * pulse,
            center = center
        )
        if (megaActive) {
            drawOval(
                color = accent.copy(alpha = 0.75f),
                topLeft = Offset(center.x - radius * 1.08f, center.y + radius * 0.36f),
                size = Size(radius * 2.16f, radius * 0.65f),
                style = Stroke(width = radius * 0.08f)
            )
            // Orbiting DNA/Mega energy arcs
            for (i in 0..2) {
                val ang = timeSec * 4.2f + i * (2f * PI.toFloat() / 3f)
                val ox = center.x + cos(ang) * radius * 0.95f
                val oy = center.y + sin(ang) * radius * 0.35f - radius * 0.1f
                drawCircle(Color.White.copy(alpha = 0.9f), radius * 0.09f, Offset(ox, oy))
            }
        }
    }

    private fun DrawScope.drawShinySparkles(center: Offset, radius: Float, timeSec: Float) {
        val colors = listOf(Color(0xFFFFFFFF), Color(0xFFFDE047), Color(0xFF38BDF8), Color(0xFFF472B6))
        for (i in 0..3) {
            val angle = timeSec * 2.2f + i * 1.57f
            val dist = radius * (0.85f + 0.25f * sin(timeSec * 3.5f + i))
            val sx = center.x + cos(angle) * dist
            val sy = center.y + sin(angle) * dist * 0.75f - radius * 0.15f
            val spSize = radius * (0.12f + 0.08f * abs(sin(timeSec * 6f + i)))
            drawStar4(Offset(sx, sy), spSize, colors[i % colors.size])
        }
    }

    private fun DrawScope.drawStar4(c: Offset, r: Float, color: Color) {
        val path = Path().apply {
            moveTo(c.x, c.y - r)
            lineTo(c.x + r * 0.28f, c.y - r * 0.28f)
            lineTo(c.x + r, c.y)
            lineTo(c.x + r * 0.28f, c.y + r * 0.28f)
            lineTo(c.x, c.y + r)
            lineTo(c.x - r * 0.28f, c.y + r * 0.28f)
            lineTo(c.x - r, c.y)
            lineTo(c.x - r * 0.28f, c.y - r * 0.28f)
            close()
        }
        drawPath(path, color)
    }

    private fun DrawScope.drawEye(x: Float, y: Float, r: Float, iris: Color = Color(0xFF0F172A)) {
        drawOval(Color.White, Offset(x - r, y - r * 1.1f), Size(r * 2f, r * 2.2f))
        drawCircle(iris, r * 0.76f, Offset(x + r * 0.15f, y))
        drawCircle(Color.White, r * 0.30f, Offset(x + r * 0.32f, y - r * 0.35f))
    }

    private fun DrawScope.drawPikachu(r: Float, t: Float, body: Color, cheek: Color, a: Float) {
        // Lightning bolt tail wag
        val tailWag = sin(t * 9f) * 14f
        rotate(tailWag, Offset(-r * 0.32f, r * 0.18f)) {
            val tail = Path().apply {
                moveTo(-r * 0.28f, r * 0.18f)
                lineTo(-r * 0.72f, -r * 0.05f)
                lineTo(-r * 0.56f, -r * 0.22f)
                lineTo(-r * 0.96f, -r * 0.52f)
                lineTo(-r * 0.74f, -r * 0.62f)
                lineTo(-r * 0.42f, -r * 0.28f)
                lineTo(-r * 0.52f, -r * 0.10f)
                lineTo(-r * 0.20f, r * 0.05f)
                close()
            }
            drawPath(tail, body.copy(alpha = a))
            drawPath(tail, Color(0xFF78350F).copy(alpha = a), style = Stroke(r * 0.04f))
        }
        // Ears
        val earTwitch = sin(t * 3.5f) * 5f
        rotate(-28f + earTwitch, Offset(-r * 0.22f, -r * 0.42f)) {
            drawOval(body.copy(alpha = a), Offset(-r * 0.34f, -r * 1.18f), Size(r * 0.26f, r * 0.76f))
            drawOval(Color(0xFF18181B).copy(alpha = a), Offset(-r * 0.33f, -r * 1.18f), Size(r * 0.24f, r * 0.26f))
        }
        rotate(20f - earTwitch, Offset(r * 0.18f, -r * 0.45f)) {
            drawOval(body.copy(alpha = a), Offset(r * 0.08f, -r * 1.22f), Size(r * 0.26f, r * 0.78f))
            drawOval(Color(0xFF18181B).copy(alpha = a), Offset(r * 0.09f, -r * 1.22f), Size(r * 0.24f, r * 0.27f))
        }
        // Body
        drawOval(body.copy(alpha = a), Offset(-r * 0.52f, -r * 0.18f), Size(r * 1.04f, r * 0.88f))
        // Highlight
        drawOval(Color.White.copy(alpha = 0.25f * a), Offset(-r * 0.3f, -r * 0.1f), Size(r * 0.4f, r * 0.2f))
        // Head
        drawCircle(body.copy(alpha = a), r * 0.50f, Offset(0f, -r * 0.26f))
        // Feet
        drawOval(body.copy(alpha = a), Offset(-r * 0.38f, r * 0.52f), Size(r * 0.3f, r * 0.18f))
        drawOval(body.copy(alpha = a), Offset(r * 0.12f, r * 0.52f), Size(r * 0.3f, r * 0.18f))
        // Cheeks + sparks
        val sparkPulse = 0.85f + 0.25f * sin(t * 14f)
        drawCircle(cheek.copy(alpha = a), r * 0.13f * sparkPulse, Offset(r * 0.28f, -r * 0.12f))
        drawCircle(cheek.copy(alpha = a), r * 0.10f * sparkPulse, Offset(-r * 0.18f, -r * 0.12f))
        // Eyes
        drawEye(r * 0.22f, -r * 0.32f, r * 0.10f)
        drawEye(-r * 0.08f, -r * 0.32f, r * 0.09f)
        // Little smile
        drawArc(
            Color(0xFF78350F),
            startAngle = 15f, sweepAngle = 150f, useCenter = false,
            topLeft = Offset(-r * 0.02f, -r * 0.22f), size = Size(r * 0.18f, r * 0.10f),
            style = Stroke(r * 0.04f, cap = StrokeCap.Round)
        )
    }

    private fun DrawScope.drawBulbasaur(r: Float, t: Float, body: Color, bulb: Color, a: Float) {
        val bulbBounce = sin(t * 3.8f) * r * 0.05f
        // Bulb
        val bulbPath = Path().apply {
            moveTo(-r * 0.58f, -r * 0.05f)
            quadraticTo(-r * 0.66f, -r * 0.78f + bulbBounce, -r * 0.12f, -r * 0.82f + bulbBounce)
            quadraticTo(r * 0.28f, -r * 0.72f + bulbBounce, r * 0.16f, -r * 0.08f)
            close()
        }
        drawPath(bulbPath, bulb.copy(alpha = a))
        drawArc(Color(0xFF14532D).copy(alpha = 0.5f * a), 210f, 120f, false, Offset(-r * 0.5f, -r * 0.7f + bulbBounce), Size(r * 0.6f, r * 0.55f), style = Stroke(r * 0.05f))
        // Legs
        val step = sin(t * 6f) * r * 0.06f
        drawRoundRect(body.copy(alpha = a), Offset(-r * 0.55f, r * 0.22f + step), Size(r * 0.28f, r * 0.42f), CornerRadius(r * 0.1f))
        drawRoundRect(body.copy(alpha = a), Offset(r * 0.18f, r * 0.22f - step), Size(r * 0.28f, r * 0.42f), CornerRadius(r * 0.1f))
        // Body
        drawOval(body.copy(alpha = a), Offset(-r * 0.66f, -r * 0.2f), Size(r * 1.18f, r * 0.72f))
        // Spots
        drawOval(Color(0xFF0F766E).copy(alpha = 0.7f * a), Offset(-r * 0.42f, r * 0.02f), Size(r * 0.2f, r * 0.16f))
        drawOval(Color(0xFF0F766E).copy(alpha = 0.7f * a), Offset(-r * 0.1f, r * 0.16f), Size(r * 0.15f, r * 0.12f))
        // Head
        drawOval(body.copy(alpha = a), Offset(r * 0.02f, -r * 0.36f), Size(r * 0.68f, r * 0.58f))
        // Eyes
        drawEye(r * 0.42f, -r * 0.12f, r * 0.11f, Color(0xFFDC2626))
        drawEye(r * 0.18f, -r * 0.14f, r * 0.09f, Color(0xFFDC2626))
    }

    private fun DrawScope.drawCharmander(r: Float, t: Float, body: Color, belly: Color, a: Float) {
        // Tail + flickering flame
        drawArc(body.copy(alpha = a), 90f, 140f, false, Offset(-r * 0.92f, -r * 0.08f), Size(r * 0.78f, r * 0.62f), style = Stroke(r * 0.19f, cap = StrokeCap.Round))
        val flameFlicker = 0.9f + 0.22f * sin(t * 16f)
        drawOval(Color(0xFFEF4444).copy(alpha = a), Offset(-r * 1.02f, -r * 0.44f * flameFlicker), Size(r * 0.3f, r * 0.42f * flameFlicker))
        drawOval(Color(0xFFFDE047).copy(alpha = a), Offset(-r * 0.95f, -r * 0.32f * flameFlicker), Size(r * 0.16f, r * 0.26f * flameFlicker))
        // Legs & body
        drawOval(body.copy(alpha = a), Offset(-r * 0.44f, -r * 0.16f), Size(r * 0.88f, r * 0.78f))
        drawOval(belly.copy(alpha = a), Offset(-r * 0.1f, -r * 0.02f), Size(r * 0.48f, r * 0.56f))
        // Head
        drawCircle(body.copy(alpha = a), r * 0.44f, Offset(r * 0.06f, -r * 0.42f))
        // Snout
        drawOval(body.copy(alpha = a), Offset(r * 0.24f, -r * 0.38f), Size(r * 0.34f, r * 0.26f))
        // Feet
        drawOval(body.copy(alpha = a), Offset(-r * 0.32f, r * 0.52f), Size(r * 0.28f, r * 0.16f))
        drawOval(body.copy(alpha = a), Offset(r * 0.12f, r * 0.52f), Size(r * 0.28f, r * 0.16f))
        drawEye(r * 0.26f, -r * 0.46f, r * 0.10f, Color(0xFF0EA5E9))
    }

    private fun DrawScope.drawCharizard(r: Float, t: Float, body: Color, wingInner: Color, mega: Boolean, a: Float) {
        val flap = sin(t * 7.5f) * 18f
        // Wings
        rotate(-18f + flap, Offset(-r * 0.12f, -r * 0.2f)) {
            val lw = Path().apply {
                moveTo(-r * 0.05f, -r * 0.22f)
                lineTo(-r * 1.15f, -r * 1.05f)
                lineTo(-r * 1.05f, -r * 0.15f)
                lineTo(-r * 0.55f, r * 0.05f)
                close()
            }
            drawPath(lw, body.copy(alpha = a))
            drawPath(lw, wingInner.copy(alpha = 0.85f * a), style = Stroke(r * 0.06f))
        }
        rotate(16f - flap, Offset(r * 0.15f, -r * 0.2f)) {
            val rw = Path().apply {
                moveTo(r * 0.08f, -r * 0.26f)
                lineTo(r * 1.08f, -r * 1.05f)
                lineTo(r * 0.92f, -r * 0.12f)
                lineTo(r * 0.45f, r * 0.06f)
                close()
            }
            drawPath(rw, body.copy(alpha = a))
            drawPath(rw, wingInner.copy(alpha = 0.85f * a), style = Stroke(r * 0.06f))
        }
        // Tail flame (blue if Mega Charizard X!)
        drawArc(body.copy(alpha = a), 100f, 130f, false, Offset(-r * 1.04f, 0f), Size(r * 0.88f, r * 0.62f), style = Stroke(r * 0.18f, cap = StrokeCap.Round))
        val flameOuter = if (mega) Color(0xFF0EA5E9) else Color(0xFFEF4444)
        val flameCore = if (mega) Color(0xFFE0F2FE) else Color(0xFFFDE047)
        val flick = 0.9f + 0.22f * sin(t * 17f)
        drawOval(flameOuter.copy(alpha = a), Offset(-r * 1.12f, -r * 0.48f * flick), Size(r * 0.34f, r * 0.5f * flick))
        drawOval(flameCore.copy(alpha = a), Offset(-r * 1.03f, -r * 0.32f * flick), Size(r * 0.18f, r * 0.3f * flick))
        // Body
        drawOval(body.copy(alpha = a), Offset(-r * 0.5f, -r * 0.18f), Size(r * 0.96f, r * 0.82f))
        drawOval((if (mega) Color(0xFF0EA5E9) else Color(0xFFFDE68A)).copy(alpha = 0.9f * a), Offset(-r * 0.12f, -r * 0.04f), Size(r * 0.5f, r * 0.56f))
        // Neck & head
        drawRoundRect(body.copy(alpha = a), Offset(-r * 0.05f, -r * 0.72f), Size(r * 0.36f, r * 0.58f), CornerRadius(r * 0.14f))
        drawOval(body.copy(alpha = a), Offset(-r * 0.06f, -r * 0.88f), Size(r * 0.68f, r * 0.4f))
        // Horns
        drawPath(Path().apply { moveTo(0f, -r * 0.82f); lineTo(-r * 0.22f, -r * 1.14f); lineTo(r * 0.12f, -r * 0.85f); close() }, body.copy(alpha = a))
        drawEye(r * 0.28f, -r * 0.70f, r * 0.08f, if (mega) Color(0xFFEF4444) else Color(0xFF0F172A))
    }

    private fun DrawScope.drawSquirtle(r: Float, t: Float, body: Color, shell: Color, a: Float) {
        // Curly tail
        drawCircle(body.copy(alpha = a), r * 0.24f, Offset(-r * 0.58f, r * 0.22f), style = Stroke(r * 0.14f))
        // Shell
        drawOval(shell.copy(alpha = a), Offset(-r * 0.58f, -r * 0.22f), Size(r * 0.86f, r * 0.82f))
        drawOval(Color(0xFFFEF08A).copy(alpha = a), Offset(-r * 0.12f, -r * 0.1f), Size(r * 0.52f, r * 0.64f))
        // Head
        drawCircle(body.copy(alpha = a), r * 0.44f, Offset(r * 0.12f, -r * 0.38f))
        // Feet
        val bob = sin(t * 6f) * r * 0.05f
        drawOval(body.copy(alpha = a), Offset(-r * 0.34f, r * 0.48f + bob), Size(r * 0.26f, r * 0.2f))
        drawOval(body.copy(alpha = a), Offset(r * 0.16f, r * 0.48f - bob), Size(r * 0.26f, r * 0.2f))
        drawEye(r * 0.32f, -r * 0.40f, r * 0.10f, Color(0xFF78350F))
        drawEye(r * 0.08f, -r * 0.40f, r * 0.08f, Color(0xFF78350F))
    }

    private fun DrawScope.drawGengar(r: Float, t: Float, body: Color, eyeRed: Color, mega: Boolean, a: Float) {
        val hover = sin(t * 4.5f) * r * 0.1f
        translate(0f, hover) {
            // Spiky ghost silhouette
            val bodyPath = Path().apply {
                moveTo(-r * 0.72f, r * 0.45f)
                quadraticTo(-r * 0.85f, -r * 0.15f, -r * 0.55f, -r * 0.55f)
                lineTo(-r * 0.72f, -r * 1.0f)
                lineTo(-r * 0.28f, -r * 0.68f)
                lineTo(-r * 0.06f, -r * 0.94f)
                lineTo(r * 0.12f, -r * 0.68f)
                lineTo(r * 0.56f, -r * 1.0f)
                lineTo(r * 0.48f, -r * 0.5f)
                quadraticTo(r * 0.82f, -r * 0.12f, r * 0.66f, r * 0.48f)
                quadraticTo(0f, r * 0.72f, -r * 0.72f, r * 0.45f)
                close()
            }
            drawPath(bodyPath, body.copy(alpha = a))
            // Glowing grin
            val grin = Path().apply {
                moveTo(-r * 0.44f, r * 0.08f)
                quadraticTo(r * 0.05f, r * 0.48f, r * 0.48f, r * 0.04f)
                quadraticTo(r * 0.04f, r * 0.2f, -r * 0.44f, r * 0.08f)
                close()
            }
            drawPath(grin, Color.White.copy(alpha = a))
            // Sharp eyes
            drawPath(Path().apply { moveTo(-r * 0.36f, -r * 0.28f); lineTo(-r * 0.06f, -r * 0.14f); lineTo(-r * 0.34f, -r * 0.05f); close() }, eyeRed.copy(alpha = a))
            drawPath(Path().apply { moveTo(r * 0.42f, -r * 0.28f); lineTo(r * 0.12f, -r * 0.14f); lineTo(r * 0.38f, -r * 0.05f); close() }, eyeRed.copy(alpha = a))
            if (mega) {
                // Third eye of Mega Gengar
                drawOval(Color(0xFFFDE047), Offset(-r * 0.12f, -r * 0.56f), Size(r * 0.24f, r * 0.18f))
                drawCircle(Color(0xFF991B1B), r * 0.05f, Offset(0f, -r * 0.47f))
            }
        }
    }

    private fun DrawScope.drawScyther(r: Float, t: Float, body: Color, blade: Color, a: Float) {
        val wingBuzz = sin(t * 28f) * 20f
        // Translucent insect wings
        rotate(-22f + wingBuzz, Offset(-r * 0.12f, -r * 0.18f)) {
            drawOval(Color.White.copy(alpha = 0.48f * a), Offset(-r * 0.96f, -r * 0.55f), Size(r * 0.85f, r * 0.32f))
        }
        rotate(-8f - wingBuzz, Offset(-r * 0.12f, -r * 0.15f)) {
            drawOval(Color.White.copy(alpha = 0.38f * a), Offset(-r * 0.9f, -r * 0.3f), Size(r * 0.78f, r * 0.24f))
        }
        // Body
        drawOval(body.copy(alpha = a), Offset(-r * 0.46f, -r * 0.1f), Size(r * 0.86f, r * 0.72f))
        // Twin scythes
        drawPath(Path().apply { moveTo(r * 0.1f, -r * 0.02f); lineTo(r * 0.98f, -r * 0.32f); lineTo(r * 0.78f, r * 0.22f); lineTo(r * 0.25f, r * 0.1f); close() }, blade.copy(alpha = a))
        drawPath(Path().apply { moveTo(-r * 0.06f, r * 0.18f); lineTo(r * 0.65f, r * 0.46f); lineTo(r * 0.42f, r * 0.65f); close() }, blade.copy(alpha = a))
        // Head + crest
        drawOval(body.copy(alpha = a), Offset(r * 0.02f, -r * 0.62f), Size(r * 0.5f, r * 0.42f))
        drawPath(Path().apply { moveTo(r * 0.15f, -r * 0.62f); lineTo(-r * 0.15f, -r * 0.95f); lineTo(r * 0.32f, -r * 0.64f); close() }, body.copy(alpha = a))
        drawEye(r * 0.34f, -r * 0.44f, r * 0.08f, Color(0xFF0F172A))
    }

    private fun DrawScope.drawEevee(r: Float, t: Float, body: Color, ruff: Color, a: Float) {
        val wag = sin(t * 7f) * 14f
        rotate(wag, Offset(-r * 0.3f, r * 0.1f)) {
            drawOval(body.copy(alpha = a), Offset(-r * 0.96f, -r * 0.36f), Size(r * 0.68f, r * 0.52f))
            drawOval(ruff.copy(alpha = a), Offset(-r * 0.96f, -r * 0.36f), Size(r * 0.34f, r * 0.34f))
        }
        // Body
        drawOval(body.copy(alpha = a), Offset(-r * 0.42f, -r * 0.04f), Size(r * 0.84f, r * 0.66f))
        // Fluffy neck collar
        drawOval(ruff.copy(alpha = a), Offset(-r * 0.4f, -r * 0.24f), Size(r * 0.84f, r * 0.46f))
        // Ears
        rotate(-26f, Offset(-r * 0.18f, -r * 0.48f)) {
            drawOval(body.copy(alpha = a), Offset(-r * 0.32f, -r * 1.15f), Size(r * 0.26f, r * 0.72f))
        }
        rotate(22f, Offset(r * 0.24f, -r * 0.48f)) {
            drawOval(body.copy(alpha = a), Offset(r * 0.12f, -r * 1.12f), Size(r * 0.26f, r * 0.7f))
        }
        drawCircle(body.copy(alpha = a), r * 0.42f, Offset(r * 0.06f, -r * 0.36f))
        drawEye(r * 0.26f, -r * 0.38f, r * 0.10f, Color(0xFF451A03))
        drawEye(r * 0.02f, -r * 0.38f, r * 0.08f, Color(0xFF451A03))
    }

    private fun DrawScope.drawDragonite(r: Float, t: Float, body: Color, wingInner: Color, a: Float) {
        val flap = sin(t * 6.5f) * 16f
        rotate(-14f + flap, Offset(-r * 0.15f, -r * 0.18f)) {
            drawPath(Path().apply { moveTo(-r * 0.1f, -r * 0.15f); lineTo(-r * 1.0f, -r * 0.82f); lineTo(-r * 0.82f, -r * 0.06f); close() }, wingInner.copy(alpha = a))
        }
        rotate(14f - flap, Offset(r * 0.15f, -r * 0.18f)) {
            drawPath(Path().apply { moveTo(r * 0.1f, -r * 0.15f); lineTo(r * 0.98f, -r * 0.8f); lineTo(r * 0.8f, -r * 0.04f); close() }, wingInner.copy(alpha = a))
        }
        drawOval(body.copy(alpha = a), Offset(-r * 0.54f, -r * 0.22f), Size(r * 1.06f, r * 0.92f))
        drawOval(Color(0xFFFEF3C7).copy(alpha = a), Offset(-r * 0.18f, -r * 0.08f), Size(r * 0.54f, r * 0.68f))
        drawCircle(body.copy(alpha = a), r * 0.42f, Offset(r * 0.08f, -r * 0.56f))
        // Antennae
        drawLine(body.copy(alpha = a), Offset(-r * 0.06f, -r * 0.9f), Offset(-r * 0.28f, -r * 1.18f), r * 0.06f, cap = StrokeCap.Round)
        drawLine(body.copy(alpha = a), Offset(r * 0.2f, -r * 0.9f), Offset(r * 0.42f, -r * 1.16f), r * 0.06f, cap = StrokeCap.Round)
        drawEye(r * 0.28f, -r * 0.58f, r * 0.09f, Color(0xFF0F172A))
    }

    private fun DrawScope.drawMewtwo(r: Float, t: Float, body: Color, psychic: Color, mega: Boolean, a: Float) {
        val hover = sin(t * 3.8f) * r * 0.14f
        translate(0f, hover) {
            // Psychic orbital ring
            drawOval(
                psychic.copy(alpha = 0.55f * a),
                Offset(-r * 1.0f, -r * 0.1f),
                Size(r * 2.0f, r * 0.45f),
                style = Stroke(r * 0.05f)
            )
            // Sweeping psychic tail
            drawArc(psychic.copy(alpha = a), 60f, 165f, false, Offset(-r * 1.08f, r * 0.04f), Size(r * 0.96f, r * 0.66f), style = Stroke(r * 0.18f, cap = StrokeCap.Round))
            // Torso & legs
            drawOval(psychic.copy(alpha = a), Offset(-r * 0.36f, r * 0.05f), Size(r * 0.72f, r * 0.56f))
            drawOval(body.copy(alpha = a), Offset(-r * 0.28f, -r * 0.38f), Size(r * 0.58f, r * 0.64f))
            // Head
            drawOval(body.copy(alpha = a), Offset(-r * 0.22f, -r * 0.94f), Size(r * 0.62f, r * 0.52f))
            // Iconic cranial horns / Mega Mewtwo Y crest
            if (mega) {
                drawArc(psychic.copy(alpha = a), 180f, 200f, false, Offset(-r * 0.76f, -r * 1.18f), Size(r * 0.94f, r * 0.55f), style = Stroke(r * 0.16f, cap = StrokeCap.Round))
            } else {
                drawLine(body.copy(alpha = a), Offset(-r * 0.06f, -r * 0.88f), Offset(-r * 0.22f, -r * 1.14f), r * 0.10f, cap = StrokeCap.Round)
                drawLine(body.copy(alpha = a), Offset(r * 0.22f, -r * 0.88f), Offset(r * 0.34f, -r * 1.12f), r * 0.10f, cap = StrokeCap.Round)
            }
            drawEye(r * 0.22f, -r * 0.68f, r * 0.09f, psychic)
        }
    }

    private fun DrawScope.drawLucario(r: Float, t: Float, body: Color, accent: Color, mega: Boolean, a: Float) {
        val auraWave = sin(t * 7f) * r * 0.08f
        // Flowing aura tassels behind head
        drawArc(Color(0xFF0F172A).copy(alpha = a), 100f, 80f, false, Offset(-r * 0.92f, -r * 0.56f + auraWave), Size(r * 0.95f, r * 0.5f), style = Stroke(r * 0.14f, cap = StrokeCap.Round))
        // Glowing Aura Sphere in palm
        val orbPulse = 0.9f + 0.22f * sin(t * 10f)
        drawCircle(
            Brush.radialGradient(listOf(Color.White, Color(0xFF38BDF8), Color.Transparent), Offset(r * 0.68f, -r * 0.06f), r * 0.34f * orbPulse),
            r * 0.34f * orbPulse, Offset(r * 0.68f, -r * 0.06f)
        )
        // Body
        drawOval(body.copy(alpha = a), Offset(-r * 0.36f, -r * 0.28f), Size(r * 0.72f, r * 0.88f))
        drawOval(Color(0xFFFEF3C7).copy(alpha = a), Offset(-r * 0.12f, -r * 0.22f), Size(r * 0.42f, r * 0.52f))
        // Shorts/armor accent
        drawOval(accent.copy(alpha = a), Offset(-r * 0.42f, r * 0.12f), Size(r * 0.82f, r * 0.4f))
        // Chest spike
        drawPath(Path().apply { moveTo(r * 0.22f, -r * 0.12f); lineTo(r * 0.48f, -r * 0.24f); lineTo(r * 0.26f, r * 0.04f); close() }, Color.White.copy(alpha = a))
        // Head + pointed ears
        drawPath(Path().apply { moveTo(-r * 0.12f, -r * 0.74f); lineTo(-r * 0.28f, -r * 1.18f); lineTo(r * 0.08f, -r * 0.78f); close() }, body.copy(alpha = a))
        drawPath(Path().apply { moveTo(r * 0.14f, -r * 0.74f); lineTo(r * 0.34f, -r * 1.16f); lineTo(r * 0.38f, -r * 0.74f); close() }, body.copy(alpha = a))
        drawOval(body.copy(alpha = a), Offset(-r * 0.2f, -r * 0.84f), Size(r * 0.66f, r * 0.46f))
        // Mask stripe
        drawOval(Color(0xFF0F172A).copy(alpha = a), Offset(r * 0.04f, -r * 0.72f), Size(r * 0.42f, r * 0.22f))
        drawEye(r * 0.26f, -r * 0.64f, r * 0.08f, if (mega) Color(0xFF38BDF8) else Color(0xFFEF4444))
    }

    private fun DrawScope.drawGreninja(r: Float, t: Float, body: Color, scarf: Color, a: Float) {
        val wave = sin(t * 9f) * r * 0.1f
        // Flowing ninja scarf
        drawPath(
            Path().apply {
                moveTo(0f, -r * 0.24f)
                quadraticTo(-r * 0.62f, -r * 0.42f + wave, -r * 1.05f, -r * 0.12f - wave)
                lineTo(-r * 0.92f, r * 0.08f - wave)
                quadraticTo(-r * 0.52f, -r * 0.18f + wave, r * 0.05f, -r * 0.06f)
                close()
            },
            scarf.copy(alpha = a)
        )
        // Spinning Water Shuriken on back/hand
        rotate(t * 320f, Offset(r * 0.68f, -r * 0.08f)) {
            drawStar4(Offset(r * 0.68f, -r * 0.08f), r * 0.34f, Color(0xFF38BDF8).copy(alpha = a))
            drawCircle(Color.White.copy(alpha = 0.85f * a), r * 0.08f, Offset(r * 0.68f, -r * 0.08f))
        }
        // Sleek crouched body
        drawOval(body.copy(alpha = a), Offset(-r * 0.4f, -r * 0.2f), Size(r * 0.78f, r * 0.82f))
        drawOval(Color(0xFFFDE68A).copy(alpha = a), Offset(-r * 0.04f, -r * 0.1f), Size(r * 0.36f, r * 0.56f))
        // Scarf wrap around neck
        drawOval(scarf.copy(alpha = a), Offset(-r * 0.34f, -r * 0.36f), Size(r * 0.72f, r * 0.28f))
        // Frog ninja head crest
        drawOval(body.copy(alpha = a), Offset(-r * 0.26f, -r * 0.84f), Size(r * 0.76f, r * 0.52f))
        drawPath(Path().apply { moveTo(r * 0.12f, -r * 0.8f); lineTo(-r * 0.1f, -r * 1.12f); lineTo(r * 0.34f, -r * 0.82f); close() }, body.copy(alpha = a))
        drawEye(r * 0.26f, -r * 0.64f, r * 0.09f, Color(0xFFFDE047))
    }

    /**
     * Draw customizable third-person Trainer character
     */
    fun DrawScope.drawTrainer(
        center: Offset,
        radius: Float,
        timeSec: Float,
        hairColor: Color,
        outfitColor: Color,
        capColor: Color,
        moving: Boolean,
        facingRight: Boolean
    ) {
        val walkSwing = if (moving) sin(timeSec * 12f) * radius * 0.24f else 0f
        val bob = if (moving) -abs(sin(timeSec * 12f)) * radius * 0.12f else sin(timeSec * 2.5f) * radius * 0.04f

        // Ground shadow
        drawOval(
            Color.Black.copy(alpha = 0.38f),
            Offset(center.x - radius * 0.68f, center.y + radius * 0.52f),
            Size(radius * 1.36f, radius * 0.36f)
        )

        translate(center.x, center.y + bob) {
            scale(if (facingRight) 1f else -1f, 1f, Offset.Zero) {
                // Backpack
                drawRoundRect(Color(0xFF92400E), Offset(-radius * 0.54f, -radius * 0.18f), Size(radius * 0.36f, radius * 0.52f), CornerRadius(radius * 0.1f))
                // Legs
                drawLine(Color(0xFF1E293B), Offset(-radius * 0.14f, radius * 0.28f), Offset(-radius * 0.14f - walkSwing, radius * 0.62f), radius * 0.22f, cap = StrokeCap.Round)
                drawLine(Color(0xFF1E293B), Offset(radius * 0.16f, radius * 0.28f), Offset(radius * 0.16f + walkSwing, radius * 0.62f), radius * 0.22f, cap = StrokeCap.Round)
                // Jacket torso
                drawRoundRect(outfitColor, Offset(-radius * 0.34f, -radius * 0.22f), Size(radius * 0.68f, radius * 0.58f), CornerRadius(radius * 0.16f))
                drawLine(Color(0xFFFBBF24), Offset(0f, -radius * 0.18f), Offset(0f, radius * 0.34f), radius * 0.07f)
                // Head
                drawCircle(Color(0xFFFCD5B5), radius * 0.36f, Offset(0f, -radius * 0.52f))
                // Hair back
                drawArc(hairColor, 120f, 190f, true, Offset(-radius * 0.38f, -radius * 0.88f), Size(radius * 0.72f, radius * 0.72f))
                // Cap + visor
                drawArc(capColor, 180f, 180f, true, Offset(-radius * 0.4f, -radius * 0.94f), Size(radius * 0.8f, radius * 0.68f))
                drawRoundRect(Color(0xFFFBBF24), Offset(radius * 0.12f, -radius * 0.64f), Size(radius * 0.44f, radius * 0.12f), CornerRadius(radius * 0.06f))
                // Eye
                drawCircle(Color(0xFF0F172A), radius * 0.06f, Offset(radius * 0.18f, -radius * 0.48f))
            }
        }
    }

    /**
     * Crisp animated Poké Ball (standard, Great, Ultra, Master)
     */
    fun DrawScope.drawPokeBall(
        center: Offset,
        radius: Float,
        ballType: BallType,
        rotationDeg: Float = 0f,
        glowAlpha: Float = 0f
    ) {
        if (glowAlpha > 0f) {
            drawCircle(
                Brush.radialGradient(
                    listOf(ballType.color.copy(alpha = glowAlpha), Color.Transparent),
                    center, radius * 2.1f
                ),
                radius * 2.1f, center
            )
        }
        rotate(rotationDeg, center) {
            val topColor = when (ballType) {
                BallType.POKE_BALL -> Color(0xFFEF4444)
                BallType.GREAT_BALL -> Color(0xFF2563EB)
                BallType.ULTRA_BALL -> Color(0xFF18181B)
                BallType.MASTER_BALL -> Color(0xFF7C3AED)
            }
            // Top half
            drawArc(topColor, 180f, 180f, true, Offset(center.x - radius, center.y - radius), Size(radius * 2f, radius * 2f))
            // Bottom half
            drawArc(Color(0xFFF8FAFC), 0f, 180f, true, Offset(center.x - radius, center.y - radius), Size(radius * 2f, radius * 2f))
            // Accent stripes
            if (ballType == BallType.ULTRA_BALL) {
                drawArc(Color(0xFFFACC15), 210f, 120f, false, Offset(center.x - radius * 0.78f, center.y - radius * 0.78f), Size(radius * 1.56f, radius * 1.56f), style = Stroke(radius * 0.16f))
            } else if (ballType == BallType.GREAT_BALL) {
                drawLine(Color(0xFFEF4444), Offset(center.x - radius * 0.55f, center.y - radius * 0.72f), Offset(center.x - radius * 0.25f, center.y - radius * 0.35f), radius * 0.16f)
                drawLine(Color(0xFFEF4444), Offset(center.x + radius * 0.55f, center.y - radius * 0.72f), Offset(center.x + radius * 0.25f, center.y - radius * 0.35f), radius * 0.16f)
            } else if (ballType == BallType.MASTER_BALL) {
                drawCircle(Color(0xFFF472B6), radius * 0.24f, Offset(center.x - radius * 0.5f, center.y - radius * 0.45f))
                drawCircle(Color(0xFFF472B6), radius * 0.24f, Offset(center.x + radius * 0.5f, center.y - radius * 0.45f))
            }
            // Equatorial band & button
            drawLine(Color(0xFF0F172A), Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), radius * 0.2f)
            drawCircle(Color(0xFF0F172A), radius * 0.34f, center)
            drawCircle(Color.White, radius * 0.22f, center)
            // Specular highlight
            drawOval(Color.White.copy(alpha = 0.45f), Offset(center.x - radius * 0.52f, center.y - radius * 0.74f), Size(radius * 0.44f, radius * 0.22f))
        }
    }
}

package com.example.graphics.gl

import android.opengl.Matrix
import com.example.data.Biome
import com.example.data.Weather
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders every reference-matched 3D island landmark in OpenGL ES 2.0:
 * twin-waterfall arches, bioluminescent crystal trees, golden shrine trees,
 * tropical karst sea stacks, stilt village huts, sunken Atlantis ruins & coral,
 * obsidian volcanic crags, lightning vortex & floating basalt shards, frozen cliff falls,
 * amethyst crystal clusters, toxic gnarled deadwood, gothic citadel spires, torch braziers,
 * golden desert aqueduct arches, floating sky waterfall pillars, steel ruin pipes,
 * mega crystal crowns, golden light bridges, and speckled elemental egg discovery stumps.
 */
object WorldLandmarksRenderer {

    fun drawProp(
        biome: Biome,
        weather: Weather,
        p: WorldTerrain.WorldProp,
        y: Float,
        t: Float,
        box: (x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, rotY: Float, rotZ: Float, r: Float, g: Float, b: Float, a: Float, em: Float, spec: Float) -> Unit,
        cone: (x: Float, y: Float, z: Float, rad: Float, h: Float, swayDeg: Float, r: Float, g: Float, b: Float, a: Float, em: Float, spec: Float) -> Unit
    ) {
        val sway = sin(t * 1.8f + p.seed) * 2.2f
        val sc = p.scale
        when (p.kind) {
            WorldTerrain.PropKind.PINE_TREE -> {
                box(p.x, y + 0.9f * sc, p.z, 0.44f * sc, 1.9f * sc, 0.44f * sc, 0f, 0f, 0.36f, 0.24f, 0.14f, 1f, 0f, 0.05f)
                val c = biome.canopyColor
                cone(p.x, y + 1.8f * sc, p.z, 1.65f * sc, 2.5f * sc, sway, c.red * 1.05f, c.green * 1.15f, c.blue * 1.05f, 1f, 0f, 0.1f)
                cone(p.x, y + 3.1f * sc, p.z, 1.25f * sc, 2.2f * sc, sway * 1.2f, c.red * 1.2f, c.green * 1.32f, c.blue * 1.18f, 1f, 0f, 0.1f)
                cone(p.x, y + 4.3f * sc, p.z, 0.86f * sc, 1.7f * sc, sway * 1.5f, c.red * 1.3f, c.green * 1.45f, c.blue * 1.25f, 1f, 0f, 0.1f)
            }
            WorldTerrain.PropKind.SNOW_PINE -> {
                box(p.x, y + 0.9f * sc, p.z, 0.42f * sc, 1.9f * sc, 0.42f * sc, 0f, 0f, 0.30f, 0.24f, 0.22f, 1f, 0f, 0.05f)
                cone(p.x, y + 1.8f * sc, p.z, 1.6f * sc, 2.4f * sc, sway * 0.7f, 0.22f, 0.42f, 0.46f, 1f, 0f, 0.25f)
                cone(p.x, y + 2.5f * sc, p.z, 1.3f * sc, 1.5f * sc, sway * 0.9f, 0.92f, 0.97f, 1.0f, 1f, 0.05f, 0.45f)
                cone(p.x, y + 3.8f * sc, p.z, 0.85f * sc, 1.6f * sc, sway * 1.1f, 0.95f, 0.99f, 1.0f, 1f, 0.08f, 0.50f)
            }
            WorldTerrain.PropKind.OAK_TREE -> {
                box(p.x, y + 1.1f * sc, p.z, 0.54f * sc, 2.3f * sc, 0.54f * sc, 0f, 0f, 0.40f, 0.26f, 0.16f, 1f, 0f, 0.05f)
                val c = biome.groundAltColor
                box(p.x, y + 2.9f * sc, p.z, 2.35f * sc, 1.8f * sc, 2.35f * sc, 0f, 0f, c.red * 0.92f, c.green * 1.06f, c.blue * 0.92f, 1f, 0f, 0.08f)
                box(p.x + 0.4f * sc, y + 3.8f * sc, p.z - 0.3f * sc, 1.55f * sc, 1.2f * sc, 1.55f * sc, 0f, 0f, c.red * 1.06f, c.green * 1.2f, c.blue * 1.02f, 1f, 0f, 0.08f)
            }
            WorldTerrain.PropKind.CRYSTAL_TREE -> {
                // Tall mossy ancient trunk studded with glowing cyan, violet & gold crystals!
                box(p.x, y + 2.0f * sc, p.z, 0.82f * sc, 4.2f * sc, 0.82f * sc, 0f, 0f, 0.20f, 0.30f, 0.22f, 1f, 0f, 0.12f)
                box(p.x, y + 4.3f * sc, p.z, 3.0f * sc, 1.4f * sc, 2.8f * sc, 0f, 0f, 0.12f, 0.44f, 0.28f, 1f, 0.05f, 0.1f)
                val pulse = 0.78f + 0.22f * sin(t * 2.6f + p.seed)
                cone(p.x + 0.65f * sc, y + 0.8f * sc, p.z + 0.35f * sc, 0.28f * sc, 1.2f * sc, 22f, 0.16f, 0.92f, 1.0f, 1f, 0.72f * pulse, 0.85f)
                cone(p.x - 0.60f * sc, y + 1.5f * sc, p.z - 0.25f * sc, 0.26f * sc, 1.15f * sc, -24f, 0.74f, 0.38f, 1.0f, 1f, 0.68f * pulse, 0.85f)
                cone(p.x + 0.15f * sc, y + 0.2f * sc, p.z + 0.72f * sc, 0.32f * sc, 1.35f * sc, 12f, 1.0f, 0.84f, 0.32f, 1f, 0.65f * pulse, 0.85f)
            }
            WorldTerrain.PropKind.SHRINE_TREE -> {
                // Giant ancient glowing golden-orb shrine tree!
                box(p.x, y + 2.4f * sc, p.z, 1.3f * sc, 5.0f * sc, 1.3f * sc, 0f, 0f, 0.26f, 0.19f, 0.14f, 1f, 0f, 0.1f)
                box(p.x, y + 5.1f * sc, p.z, 4.6f * sc, 2.0f * sc, 4.2f * sc, 0f, 0f, 0.18f, 0.56f, 0.26f, 1f, 0.08f, 0.12f)
                val pulse = 0.82f + 0.18f * sin(t * 2.2f + p.seed)
                box(p.x, y + 2.7f * sc, p.z + 0.85f * sc, 0.95f * sc, 0.95f * sc, 0.95f * sc, t * 40f, 45f, 1.0f, 0.88f, 0.30f, 0.95f, 0.95f * pulse, 0.9f)
                box(p.x - 1.7f * sc, y + 4.3f * sc, p.z + 1.2f * sc, 0.42f * sc, 0.42f * sc, 0.42f * sc, 0f, 0f, 1.0f, 0.92f, 0.42f, 0.95f, 0.9f, 0.8f)
                box(p.x + 1.8f * sc, y + 4.5f * sc, p.z + 0.9f * sc, 0.38f * sc, 0.38f * sc, 0.38f * sc, 0f, 0f, 0.32f, 0.96f, 1.0f, 0.95f, 0.85f, 0.8f)
            }
            WorldTerrain.PropKind.PALM_TREE -> {
                box(p.x, y + 1.8f * sc, p.z, 0.36f * sc, 3.8f * sc, 0.36f * sc, 0f, 8f, 0.60f, 0.42f, 0.22f, 1f, 0f, 0.08f)
                cone(p.x - 0.25f * sc, y + 3.4f * sc, p.z, 2.2f * sc, 0.88f * sc, sway * 1.6f, 0.16f, 0.72f, 0.30f, 1f, 0f, 0.15f)
                cone(p.x - 0.25f * sc, y + 3.7f * sc, p.z, 1.5f * sc, 0.72f * sc, sway * 1.9f, 0.28f, 0.82f, 0.34f, 1f, 0f, 0.15f)
            }
            WorldTerrain.PropKind.DEADWOOD_TREE -> {
                // Gnarled twisting black deadwood silhouettes in toxic mist
                box(p.x, y + 1.5f * sc, p.z, 0.46f * sc, 3.2f * sc, 0.46f * sc, 15f, 14f, 0.09f, 0.11f, 0.12f, 1f, 0f, 0.1f)
                box(p.x + 0.7f * sc, y + 2.8f * sc, p.z, 1.8f * sc, 0.26f * sc, 0.26f * sc, 0f, 34f, 0.08f, 0.10f, 0.11f, 1f, 0f, 0.1f)
                box(p.x - 0.65f * sc, y + 3.0f * sc, p.z + 0.3f * sc, 1.6f * sc, 0.24f * sc, 0.24f * sc, 20f, -38f, 0.08f, 0.10f, 0.11f, 1f, 0f, 0.1f)
            }
            WorldTerrain.PropKind.WATERFALL_ARCH -> {
                // Mossy stone archway flanked by twin cascading animated waterfalls + distant shrine!
                box(p.x - 3.0f * sc, y + 2.4f * sc, p.z, 1.25f * sc, 5.2f * sc, 1.4f * sc, 0f, 0f, 0.32f, 0.42f, 0.34f, 1f, 0f, 0.15f)
                box(p.x + 3.0f * sc, y + 2.4f * sc, p.z, 1.25f * sc, 5.2f * sc, 1.4f * sc, 0f, 0f, 0.32f, 0.42f, 0.34f, 1f, 0f, 0.15f)
                box(p.x, y + 5.1f * sc, p.z, 7.6f * sc, 1.35f * sc, 1.6f * sc, 0f, 0f, 0.34f, 0.48f, 0.34f, 1f, 0f, 0.12f)
                // Glowing hanging cyan crystal vines
                cone(p.x - 1.4f * sc, y + 3.8f * sc, p.z + 0.5f * sc, 0.18f * sc, 1.1f * sc, 180f, 0.24f, 0.90f, 1.0f, 0.92f, 0.65f, 0.8f)
                cone(p.x + 1.4f * sc, y + 3.8f * sc, p.z + 0.5f * sc, 0.18f * sc, 1.1f * sc, 180f, 0.24f, 0.90f, 1.0f, 0.92f, 0.65f, 0.8f)
                // Twin cascading water curtains (animated pulse!)
                val wf = 0.85f + 0.15f * sin(t * 9.0f)
                box(p.x - 2.0f * sc, y + 2.3f * sc, p.z + 0.2f * sc, 0.9f * sc, 4.7f * sc, 0.22f, 0f, 0f, 0.42f, 0.90f * wf, 1.0f, 0.82f, 0.42f, 0.9f)
                box(p.x + 2.0f * sc, y + 2.3f * sc, p.z + 0.2f * sc, 0.9f * sc, 4.7f * sc, 0.22f, 0f, 0f, 0.42f, 0.90f * wf, 1.0f, 0.82f, 0.42f, 0.9f)
                // Shimmering base foam pool
                box(p.x, y + 0.18f, p.z + 0.6f * sc, 6.2f * sc, 0.25f, 2.2f * sc, 0f, 0f, 0.55f, 0.95f, 1.0f, 0.78f, 0.35f, 0.85f)
            }
            WorldTerrain.PropKind.FROZEN_FALLS -> {
                // Terraced glacial waterfall plunging into icy river with jagged icicles
                box(p.x, y + 2.2f * sc, p.z - 0.8f * sc, 5.4f * sc, 4.6f * sc, 2.2f * sc, 0f, 0f, 0.72f, 0.86f, 0.95f, 1f, 0.06f, 0.65f)
                val wf = 0.88f + 0.12f * sin(t * 6.5f)
                box(p.x, y + 2.0f * sc, p.z + 0.42f * sc, 3.2f * sc, 4.2f * sc, 0.28f, 0f, 0f, 0.68f, 0.94f * wf, 1.0f, 0.86f, 0.32f, 0.92f)
                cone(p.x - 1.9f * sc, y + 3.2f * sc, p.z + 0.4f * sc, 0.32f * sc, 2.2f * sc, 180f, 0.80f, 0.95f, 1.0f, 0.94f, 0.15f, 0.95f)
                cone(p.x + 1.9f * sc, y + 3.0f * sc, p.z + 0.4f * sc, 0.28f * sc, 1.9f * sc, 180f, 0.80f, 0.95f, 1.0f, 0.94f, 0.15f, 0.95f)
            }
            WorldTerrain.PropKind.SEA_STACK -> {
                // Towering mossy karst sea stack rising from turquoise reef
                cone(p.x, y - 0.5f, p.z, 2.6f * sc, 8.2f * sc, 0f, 0.24f, 0.28f, 0.26f, 1f, 0f, 0.12f)
                cone(p.x, y + 4.4f * sc, p.z, 2.0f * sc, 3.8f * sc, 0f, 0.16f, 0.58f, 0.28f, 1f, 0f, 0.10f)
            }
            WorldTerrain.PropKind.ATLANTIS_ARCH -> {
                // Sunken classical stone archway under turquoise sunbeams
                box(p.x - 2.1f * sc, y + 1.8f * sc, p.z, 0.85f * sc, 3.8f * sc, 0.85f * sc, p.yawDeg, 0f, 0.32f, 0.62f, 0.72f, 0.96f, 0.14f, 0.35f)
                box(p.x + 2.1f * sc, y + 1.8f * sc, p.z, 0.85f * sc, 3.8f * sc, 0.85f * sc, p.yawDeg, 0f, 0.32f, 0.62f, 0.72f, 0.96f, 0.14f, 0.35f)
                box(p.x, y + 3.9f * sc, p.z, 5.4f * sc, 0.85f * sc, 1.0f * sc, p.yawDeg, 0f, 0.38f, 0.72f, 0.80f, 0.96f, 0.18f, 0.4f)
            }
            WorldTerrain.PropKind.CORAL_CLUSTER -> {
                // Vibrant pink, orange & purple reef coral!
                val cIdx = (p.seed * 3f).toInt() % 3
                val (r, g, b) = when (cIdx) {
                    0 -> Triple(0.98f, 0.42f, 0.68f) // pink
                    1 -> Triple(1.0f, 0.54f, 0.22f)  // orange
                    else -> Triple(0.72f, 0.42f, 0.98f) // purple
                }
                cone(p.x, y, p.z, 0.42f * sc, 1.35f * sc, 12f, r, g, b, 1f, 0.22f, 0.35f)
                cone(p.x + 0.42f * sc, y, p.z + 0.2f * sc, 0.34f * sc, 1.05f * sc, -18f, r, g, b, 1f, 0.22f, 0.35f)
                cone(p.x - 0.38f * sc, y, p.z - 0.18f * sc, 0.30f * sc, 0.90f * sc, 24f, r, g, b, 1f, 0.22f, 0.35f)
            }
            WorldTerrain.PropKind.VILLAGE_HUT -> {
                // Coastal wooden stilt hut with bright terracotta orange roof
                box(p.x, y + 0.7f * sc, p.z, 2.5f * sc, 1.5f * sc, 2.2f * sc, p.yawDeg, 0f, 0.86f, 0.76f, 0.58f, 1f, 0f, 0.1f)
                cone(p.x, y + 1.4f * sc, p.z, 2.35f * sc, 1.5f * sc, 0f, 0.88f, 0.38f, 0.18f, 1f, 0f, 0.18f)
                // Warm lantern glow
                box(p.x + 0.7f * sc, y + 0.7f * sc, p.z + 1.12f * sc, 0.28f * sc, 0.36f * sc, 0.12f, 0f, 0f, 1.0f, 0.86f, 0.32f, 1f, 0.9f, 0.5f)
            }
            WorldTerrain.PropKind.OBSIDIAN_CRAG -> {
                cone(p.x, y - 0.2f, p.z, 1.45f * sc, 4.6f * sc, 12f, 0.13f, 0.11f, 0.14f, 1f, 0f, 0.72f)
                cone(p.x + 0.55f * sc, y, p.z - 0.35f * sc, 0.92f * sc, 2.8f * sc, -16f, 0.18f, 0.13f, 0.15f, 1f, 0.08f, 0.75f)
            }
            WorldTerrain.PropKind.VOLCANIC_ROCK -> {
                cone(p.x, y, p.z, 1.25f * sc, 2.8f * sc, 0f, 0.18f, 0.14f, 0.15f, 1f, 0f, 0.35f)
                box(p.x + 0.2f * sc, y + 0.35f * sc, p.z, 0.72f * sc, 0.55f * sc, 0.72f * sc, 0f, 0f, 1.0f, 0.42f, 0.08f, 1f, 0.88f, 0.5f)
            }
            WorldTerrain.PropKind.VORTEX_SPIRE -> {
                // Towering purple-white lightning maelstrom tornado!
                val spin = t * 180f
                for (i in 0 until 6) {
                    val h = 1.6f + i * 2.1f
                    val r = 1.2f + i * 0.65f
                    val ox = cos(t * 2.5f + i * 0.9f) * 0.65f
                    val oz = sin(t * 2.5f + i * 0.9f) * 0.65f
                    box(p.x + ox, y + h, p.z + oz, r * 1.4f, 0.8f, r * 1.4f, spin + i * 35f, 8f, 0.62f, 0.40f, 1.0f, 0.36f, 0.90f, 0.9f)
                }
                cone(p.x, y + 0.2f, p.z, 1.0f * sc, 13f * sc, 0f, 0.85f, 0.72f, 1.0f, 0.42f, 0.95f, 1f)
            }
            WorldTerrain.PropKind.FLOATING_SHARD -> {
                val hover = 2.8f + sin(t * 2.2f + p.seed) * 0.85f
                val orbX = p.x + cos(t * 0.45f + p.seed) * 1.4f
                val orbZ = p.z + sin(t * 0.45f + p.seed) * 1.4f
                box(orbX, y + hover, orbZ, 0.9f * sc, 1.35f * sc, 0.85f * sc, t * 28f + p.seed * 40f, 14f, 0.22f, 0.23f, 0.29f, 1f, 0.08f, 0.55f)
                box(orbX, y + hover - 0.5f, orbZ, 0.32f * sc, 0.32f * sc, 0.32f * sc, 0f, 0f, 0.72f, 0.48f, 1.0f, 0.9f, 0.92f, 0.9f)
            }
            WorldTerrain.PropKind.AMETHYST_CLUSTER -> {
                val pulse = 0.80f + 0.20f * sin(t * 2.4f + p.seed)
                cone(p.x, y, p.z, 0.82f * sc, 3.6f * sc, 0f, 0.72f, 0.34f, 0.98f, 0.96f, 0.52f * pulse, 0.92f)
                cone(p.x + 0.5f * sc, y, p.z - 0.3f * sc, 0.52f * sc, 2.3f * sc, 16f, 0.86f, 0.58f, 1.0f, 0.94f, 0.48f * pulse, 0.95f)
                cone(p.x - 0.45f * sc, y, p.z + 0.25f * sc, 0.45f * sc, 1.9f * sc, -20f, 0.58f, 0.22f, 0.88f, 0.96f, 0.44f * pulse, 0.90f)
            }
            WorldTerrain.PropKind.MEGA_CRYSTAL -> {
                // Cyan-to-magenta glowing crystal crown!
                val pulse = 0.80f + 0.20f * sin(t * 2.8f + p.seed)
                cone(p.x, y, p.z, 1.1f * sc, 5.2f * sc, 0f, 0.92f, 0.32f, 0.88f, 0.98f, 0.72f * pulse, 0.95f)
                cone(p.x + 0.8f * sc, y, p.z + 0.3f * sc, 0.70f * sc, 3.4f * sc, 18f, 0.22f, 0.88f, 1.0f, 0.96f, 0.78f * pulse, 0.95f)
                cone(p.x - 0.7f * sc, y, p.z - 0.4f * sc, 0.65f * sc, 3.1f * sc, -16f, 0.68f, 0.36f, 1.0f, 0.96f, 0.68f * pulse, 0.95f)
            }
            WorldTerrain.PropKind.GOTHIC_SPIRE -> {
                // Dark jagged gothic castle spire bathed in violet-pink twilight mist
                box(p.x, y + 2.8f * sc, p.z, 2.2f * sc, 5.8f * sc, 2.2f * sc, 0f, 0f, 0.16f, 0.13f, 0.22f, 1f, 0.04f, 0.25f)
                cone(p.x, y + 5.6f * sc, p.z, 1.5f * sc, 4.8f * sc, 0f, 0.22f, 0.16f, 0.30f, 1f, 0.08f, 0.35f)
                // Glowing magenta slit window
                box(p.x, y + 3.2f * sc, p.z + 1.14f * sc, 0.32f * sc, 1.1f * sc, 0.08f, 0f, 0f, 0.92f, 0.42f, 0.96f, 1f, 0.92f, 0.6f)
            }
            WorldTerrain.PropKind.TORCH_BRAZIER -> {
                box(p.x, y + 0.7f * sc, p.z, 0.42f * sc, 1.4f * sc, 0.42f * sc, 0f, 0f, 0.24f, 0.24f, 0.28f, 1f, 0f, 0.4f)
                val fl = 0.85f + 0.22f * sin(t * 14f + p.seed)
                cone(p.x, y + 1.4f * sc, p.z, 0.30f * sc, 0.78f * sc * fl, 0f, 1.0f, 0.56f, 0.12f, 0.96f, 0.98f, 0.8f)
            }
            WorldTerrain.PropKind.AQUEDUCT_ARCH -> {
                // Weathered golden desert stone aqueduct arches
                box(p.x - 2.4f * sc, y + 2.2f * sc, p.z, 0.9f * sc, 4.6f * sc, 0.9f * sc, p.yawDeg, 0f, 0.78f, 0.64f, 0.42f, 1f, 0f, 0.18f)
                box(p.x + 2.4f * sc, y + 2.2f * sc, p.z, 0.9f * sc, 4.6f * sc, 0.9f * sc, p.yawDeg, 0f, 0.78f, 0.64f, 0.42f, 1f, 0f, 0.18f)
                box(p.x, y + 4.6f * sc, p.z, 6.2f * sc, 0.95f * sc, 1.2f * sc, p.yawDeg, 0f, 0.82f, 0.68f, 0.46f, 1f, 0f, 0.18f)
            }
            WorldTerrain.PropKind.FLOATING_ISLAND -> {
                val hover = 4.6f + sin(t * 1.15f + p.seed) * 0.55f
                val isMega = biome == Biome.MEGA_ISLAND
                // Underside rocky spire
                cone(p.x, y + hover, p.z, 2.4f * sc, 3.6f * sc, 180f, 0.36f, 0.32f, 0.42f, 1f, 0f, 0.2f)
                // Flat mossy/crystal crown
                box(p.x, y + hover + 0.3f * sc, p.z, 4.2f * sc, 0.8f * sc, 4.0f * sc, 0f, 0f, if (isMega) 0.52f else 0.26f, if (isMega) 0.32f else 0.62f, if (isMega) 0.86f else 0.34f, 1f, if (isMega) 0.16f else 0f, 0.25f)
                // Cascading sky waterfall (GOLDEN at night/starlight on Mega Stone Island!)
                val golden = isMega && weather == Weather.STARLIGHT
                box(p.x, y + hover - 2.6f * sc, p.z + 1.8f * sc, 0.95f * sc, 5.8f * sc, 0.22f, 0f, 0f,
                    if (golden) 1.0f else 0.42f, if (golden) 0.82f else 0.90f, if (golden) 0.24f else 1.0f, 0.78f, if (golden) 0.85f else 0.45f, 0.9f)
            }
            WorldTerrain.PropKind.STEEL_PIPE -> {
                // Industrial Steel Ruin Factory pipes with venting steam
                box(p.x, y + 1.8f * sc, p.z, 0.95f * sc, 3.8f * sc, 0.95f * sc, 0f, 0f, 0.44f, 0.46f, 0.50f, 1f, 0f, 0.75f)
                box(p.x + 1.0f * sc, y + 2.8f * sc, p.z, 2.2f * sc, 0.65f * sc, 0.65f * sc, 0f, 0f, 0.58f, 0.38f, 0.26f, 1f, 0f, 0.55f)
            }
            WorldTerrain.PropKind.LIGHT_BRIDGE -> {
                val pulse = 0.75f + 0.25f * sin(t * 2.5f + p.seed)
                box(p.x, y + 0.35f, p.z, 1.5f * sc, 0.14f, 5.6f * sc, p.yawDeg, 0f, 1.0f, 0.85f, 0.32f, 0.76f, 0.92f * pulse, 0.9f)
            }
            WorldTerrain.PropKind.EGG_STUMP -> {
                // Mossy tree stump holding a speckled elemental egg among red & blue mushrooms!
                box(p.x, y + 0.38f, p.z, 1.25f, 0.76f, 1.25f, 0f, 0f, 0.42f, 0.28f, 0.16f, 1f, 0f, 0.08f)
                val pulse = 0.85f + 0.15f * sin(t * 3.8f + p.seed)
                val (er, eg, eb) = when (biome) {
                    Biome.FIRE -> Triple(1.0f, 0.50f, 0.18f)
                    Biome.WATER -> Triple(0.24f, 0.82f, 1.0f)
                    Biome.ELECTRIC -> Triple(1.0f, 0.90f, 0.22f)
                    Biome.CRYSTAL -> Triple(0.76f, 0.92f, 1.0f)
                    Biome.DARK -> Triple(0.78f, 0.36f, 1.0f)
                    else -> Triple(0.46f, 0.94f, 0.52f)
                }
                cone(p.x, y + 0.74f, p.z, 0.34f, 0.72f, sin(t * 5f + p.seed) * 4f, er, eg, eb, 1f, 0.45f * pulse, 0.78f)
                // Red & blue glowing forest mushrooms
                cone(p.x - 0.65f, y, p.z + 0.35f, 0.22f, 0.36f, 0f, 0.95f, 0.24f, 0.28f, 1f, 0.42f, 0.4f)
                cone(p.x + 0.62f, y, p.z - 0.28f, 0.20f, 0.32f, 0f, 0.22f, 0.68f, 1.0f, 1f, 0.52f, 0.4f)
            }
            WorldTerrain.PropKind.CRYSTAL_SPIRE -> {
                val cr = if (biome == Biome.MEGA_ISLAND) 0.78f else 0.45f
                val cg = if (biome == Biome.MEGA_ISLAND) 0.36f else 0.86f
                val cb = if (biome == Biome.ELECTRIC) 0.25f else 0.98f
                val pulse = 0.86f + 0.14f * sin(t * 2.8f + p.seed)
                cone(p.x, y, p.z, 0.82f * sc, 3.6f * sc, 0f, cr * pulse, cg * pulse, cb * pulse, 0.96f, 0.45f, 0.9f)
                cone(p.x + 0.5f * sc, y, p.z - 0.3f * sc, 0.5f * sc, 2.0f * sc, 8f, cr, cg, cb, 0.95f, 0.42f, 0.9f)
            }
            WorldTerrain.PropKind.BOULDER -> {
                box(p.x, y + 0.55f * sc, p.z, 1.6f * sc, 1.2f * sc, 1.4f * sc, 0f, 0f, 0.48f, 0.49f, 0.52f, 1f, 0f, 0.22f)
            }
            WorldTerrain.PropKind.RUIN_PILLAR -> {
                box(p.x, y + 1.8f * sc, p.z, 0.95f * sc, 3.8f * sc, 0.95f * sc, 0f, 0f, 0.70f, 0.72f, 0.76f, 1f, 0f, 0.18f)
                box(p.x, y + 3.8f * sc, p.z, 1.35f * sc, 0.42f * sc, 1.35f * sc, 0f, 0f, 0.62f, 0.64f, 0.68f, 1f, 0f, 0.18f)
            }
            WorldTerrain.PropKind.DUNGEON_ARCH -> {
                box(p.x - 1.9f, y + 2.4f, p.z, 1.1f, 5.0f, 1.1f, 0f, 0f, 0.50f, 0.52f, 0.58f, 1f, 0f, 0.2f)
                box(p.x + 1.9f, y + 2.4f, p.z, 1.1f, 5.0f, 1.1f, 0f, 0f, 0.50f, 0.52f, 0.58f, 1f, 0f, 0.2f)
                box(p.x, y + 5.0f, p.z, 5.4f, 1.0f, 1.4f, 0f, 0f, 0.58f, 0.60f, 0.66f, 1f, 0f, 0.2f)
                val pulse = 0.75f + 0.25f * sin(t * 3.5f)
                val (pr, pg, pb) = when (biome) {
                    Biome.CRYSTAL -> Triple(0.74f, 0.36f, 1.0f)
                    Biome.DARK -> Triple(0.18f, 0.96f, 0.88f)
                    Biome.MEGA_ISLAND -> Triple(1.0f, 0.42f, 0.92f)
                    else -> Triple(0.22f, 0.85f, 0.98f)
                }
                box(p.x, y + 2.4f, p.z, 2.5f, 3.8f, 0.16f, 0f, 0f, pr * pulse, pg * pulse, pb * pulse, 0.72f, 0.85f, 0.8f)
            }
        }
    }
}

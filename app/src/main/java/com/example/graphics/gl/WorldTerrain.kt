package com.example.graphics.gl

import com.example.data.Biome
import com.example.data.GameCatalog
import com.example.data.SpeedFluxPad
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Deterministic 3D world heightmap, reference-matched island sculpting, hero landmarks,
 * cave/underwater zone detection, egg stumps, and collision math shared identically by
 * GameViewModel (physics/AI) and ForestGlRenderer (OpenGL ES 2.0 meshes).
 */
object WorldTerrain {
    const val ISLAND_RADIUS = 38f
    const val WORLD_BOUND = 36f
    const val WATER_LEVEL = 0.0f

    enum class PropKind {
        PINE_TREE,
        OAK_TREE,
        PALM_TREE,
        SNOW_PINE,
        DEADWOOD_TREE,
        CRYSTAL_TREE,
        SHRINE_TREE,
        BOULDER,
        VOLCANIC_ROCK,
        OBSIDIAN_CRAG,
        CRYSTAL_SPIRE,
        AMETHYST_CLUSTER,
        MEGA_CRYSTAL,
        RUIN_PILLAR,
        DUNGEON_ARCH,
        WATERFALL_ARCH,
        FROZEN_FALLS,
        SEA_STACK,
        ATLANTIS_ARCH,
        CORAL_CLUSTER,
        VILLAGE_HUT,
        GOTHIC_SPIRE,
        TORCH_BRAZIER,
        AQUEDUCT_ARCH,
        FLOATING_ISLAND,
        FLOATING_SHARD,
        VORTEX_SPIRE,
        STEEL_PIPE,
        LIGHT_BRIDGE,
        EGG_STUMP
    }

    data class WorldProp(
        val x: Float,
        val z: Float,
        val scale: Float,
        val radius: Float,
        val kind: PropKind,
        val seed: Float,
        val yawDeg: Float = 0f
    )

    fun heightAt(biome: Biome, x: Float, z: Float): Float {
        val dist = hypot(x, z)
        val edge = (1f - (dist / ISLAND_RADIUS)).coerceIn(-0.45f, 1.0f)
        val islandBase = if (edge > 0f) sqrt(edge) * 3.1f else edge * 4.4f

        val wave1 = sin(x * 0.11f) * cos(z * 0.09f) * 1.4f
        val wave2 = sin((x + z) * 0.07f + 0.8f) * 1.0f
        val detail = cos(x * 0.25f - z * 0.22f) * 0.26f

        val landform = when (biome) {
            Biome.VIRIDIAN -> {
                val hillN = exp(-(((x - 10f) * (x - 10f) + (z + 15f) * (z + 15f)) / 150f)) * 5.6f
                val hillW = exp(-(((x + 17f) * (x + 17f) + (z - 3f) * (z - 3f)) / 120f)) * 3.8f
                val clearing = exp(-((x * x + (z - 6f) * (z - 6f)) / 52f)) * -1.0f
                val riverDist = abs(x - sin(z * 0.14f) * 5.2f - 7.5f)
                val riverCarve = if (riverDist < 3.4f) -(1f - riverDist / 3.4f) * 2.5f else 0f
                hillN + hillW + clearing + riverCarve
            }
            Biome.WATER -> {
                val lagoon = exp(-((x - 10f) * (x - 10f) + (z - 7f) * (z - 7f)) / 110f) * -4.2f
                val cove = exp(-((x + 10f) * (x + 10f) + (z - 10f) * (z - 10f)) / 90f) * -3.6f
                val beachRing = exp(-(((dist - 12f) * (dist - 12f)) / 24f)) * 1.3f
                val ridge = exp(-((x + 13f) * (x + 13f) + (z + 13f) * (z + 13f)) / 115f) * 4.8f
                lagoon + cove + beachRing + ridge - 0.65f
            }
            Biome.FIRE -> {
                val caldera = hypot(x + 2f, z + 15f)
                val volcano = exp(-(caldera * caldera) / 145f) * 11.2f
                val crater = exp(-(caldera * caldera) / 24f) * -6.4f
                val lavaChannel1 = abs(x - sin(z * 0.16f) * 4.2f + 1.5f)
                val lavaChannel2 = abs(x + z * 0.55f - 2f)
                val carve1 = if (z > -12f && lavaChannel1 < 2.6f) -(1f - lavaChannel1 / 2.6f) * 3.1f else 0f
                val carve2 = if (z > -6f && lavaChannel2 < 2.3f) -(1f - lavaChannel2 / 2.3f) * 2.7f else 0f
                volcano + crater + carve1 + carve2
            }
            Biome.ELECTRIC -> {
                val plateau = exp(-((x + 8f) * (x + 8f) + (z + 12f) * (z + 12f)) / 155f) * 6.0f
                val spike = exp(-((x - 14f) * (x - 14f) + (z + 6f) * (z + 6f)) / 50f) * 5.4f
                val cliffW = exp(-((x + 18f) * (x + 18f) + (z - 8f) * (z - 8f)) / 70f) * 4.2f
                plateau + spike + cliffW
            }
            Biome.CRYSTAL -> {
                val peak1 = exp(-((x - 13f) * (x - 13f) + (z + 14f) * (z + 14f)) / 115f) * 9.0f
                val peak2 = exp(-((x + 15f) * (x + 15f) + (z + 6f) * (z + 6f)) / 95f) * 7.6f
                val peak3 = exp(-((x + 2f) * (x + 2f) + (z + 20f) * (z + 20f)) / 100f) * 8.2f
                val iceRiver = abs(x - cos(z * 0.13f) * 4.0f - 4.0f)
                val riverBed = if (iceRiver < 3.0f) -(1f - iceRiver / 3.0f) * 2.4f else 0f
                peak1 + peak2 + peak3 + riverBed
            }
            Biome.DRAGON -> {
                val spire = exp(-(x * x + (z + 16f) * (z + 16f)) / 125f) * 6.8f
                val dunes = sin(x * 0.22f + z * 0.15f) * 1.15f
                val oasisDist = hypot(x - 8f, z - 4f)
                val oasisPool = if (oasisDist < 7.2f) -(1f - oasisDist / 7.2f) * 2.8f else 0f
                spire + dunes + oasisPool
            }
            Biome.DARK -> {
                val bowl = exp(-(x * x + (z + 6f) * (z + 6f)) / 95f) * -1.6f
                val rim = if (dist > 14f && dist < 30f) 3.6f else 0f
                val citadelMount = exp(-((x - 12f) * (x - 12f) + (z + 16f) * (z + 16f)) / 90f) * 6.2f
                bowl + rim + citadelMount
            }
            Biome.MEGA_ISLAND -> {
                val altar = exp(-(x * x + (z + 14f) * (z + 14f)) / 125f) * 5.8f
                val sunkenRing = if (hypot(x, z + 2f) in 4.2f..7.0f) -0.9f else 0f
                val ring = sin(dist * 0.3f) * 0.7f
                altar + sunkenRing + ring + 0.7f
            }
        }

        val raw = islandBase + (wave1 + wave2 + detail) * (edge.coerceAtLeast(0.15f)) + landform * edge.coerceAtLeast(0f)
        return raw.coerceIn(-2.4f, 12.0f)
    }

    fun slopeAt(biome: Biome, x: Float, z: Float): Float {
        val eps = 0.65f
        val hx = (heightAt(biome, x + eps, z) - heightAt(biome, x - eps, z)) / (2f * eps)
        val hz = (heightAt(biome, x, z + eps) - heightAt(biome, x, z - eps)) / (2f * eps)
        return hypot(hx, hz)
    }

    fun isWater(biome: Biome, x: Float, z: Float): Boolean =
        heightAt(biome, x, z) < WATER_LEVEL - 0.12f

    fun isUnderwater(biome: Biome, x: Float, z: Float): Boolean =
        biome == Biome.WATER && heightAt(biome, x, z) < WATER_LEVEL - 0.85f

    fun isInCaveZone(biome: Biome, x: Float, z: Float): Boolean =
        hypot(x + 12f, z + 14f) < 5.6f && (biome == Biome.CRYSTAL || biome == Biome.DARK || biome == Biome.VIRIDIAN)

    fun isLavaChannel(biome: Biome, x: Float, z: Float): Boolean {
        if (biome != Biome.FIRE) return false
        val ch1 = abs(x - sin(z * 0.16f) * 4.2f + 1.5f)
        val ch2 = abs(x + z * 0.55f - 2f)
        return (z > -14f && ch1 < 1.85f) || (z > -8f && ch2 < 1.55f)
    }

    fun isToxicFissure(biome: Biome, x: Float, z: Float): Boolean {
        if (biome != Biome.DARK) return false
        val n = sin(x * 0.42f + cos(z * 0.35f) * 1.6f) * cos(z * 0.38f - sin(x * 0.25f) * 1.4f)
        return n > 0.72f && hypot(x, z) < 28f
    }

    fun propsFor(biome: Biome): List<WorldProp> {
        val list = mutableListOf<WorldProp>()

        // Shared Dungeon Archway at (-12, -14)
        list.add(WorldProp(-12f, -14f, 1.42f, 1.6f, PropKind.DUNGEON_ARCH, 0.5f))

        // Elemental Egg Discovery Stumps on every island
        GameCatalog.eggStumpCoordsFor(biome).forEachIndexed { idx, (ex, ez) ->
            if (heightAt(biome, ex, ez) > WATER_LEVEL + 0.15f) {
                list.add(WorldProp(ex, ez, 1.0f, 0.85f, PropKind.EGG_STUMP, idx * 2.1f))
            }
        }

        // ---- Reference-Matched Hero Landmarks Per Island ----
        when (biome) {
            Biome.VIRIDIAN -> {
                // Iconic mossy stone twin-waterfall archway framing distant temple
                list.add(WorldProp(0f, -15f, 1.65f, 1.8f, PropKind.WATERFALL_ARCH, 0f))
                // Giant ancient glowing golden-orb shrine tree
                list.add(WorldProp(14f, -12f, 1.85f, 1.7f, PropKind.SHRINE_TREE, 1.2f))
                // Bioluminescent crystal trees lining the forest stream
                list.add(WorldProp(5.5f, -4f, 1.3f, 0.9f, PropKind.CRYSTAL_TREE, 0.4f))
                list.add(WorldProp(10.5f, 1.5f, 1.35f, 0.9f, PropKind.CRYSTAL_TREE, 1.7f))
                list.add(WorldProp(-6.5f, 2f, 1.25f, 0.9f, PropKind.CRYSTAL_TREE, 2.9f))
                list.add(WorldProp(4.5f, 12f, 1.2f, 0.9f, PropKind.CRYSTAL_TREE, 3.8f))
            }
            Biome.WATER -> {
                // Mossy karst sea stacks framing the turquoise lagoon
                list.add(WorldProp(17f, 12f, 1.6f, 2.2f, PropKind.SEA_STACK, 0.3f))
                list.add(WorldProp(-16f, 14f, 1.45f, 2.0f, PropKind.SEA_STACK, 1.4f))
                list.add(WorldProp(14f, -15f, 1.7f, 2.4f, PropKind.SEA_STACK, 2.7f))
                // Coastal stilt boardwalk village huts
                list.add(WorldProp(-7f, 14f, 1.25f, 1.8f, PropKind.VILLAGE_HUT, 0f, yawDeg = 25f))
                list.add(WorldProp(-1.5f, 15.5f, 1.15f, 1.6f, PropKind.VILLAGE_HUT, 1.1f, yawDeg = -18f))
                // Underwater Atlantis Ruins & Coral Clusters right in the lagoon
                list.add(WorldProp(9.5f, 6.5f, 1.4f, 1.5f, PropKind.ATLANTIS_ARCH, 0f, yawDeg = 35f))
                list.add(WorldProp(12.5f, 9.0f, 1.2f, 0.9f, PropKind.CORAL_CLUSTER, 0.6f))
                list.add(WorldProp(6.8f, 9.5f, 1.3f, 0.9f, PropKind.CORAL_CLUSTER, 1.8f))
                list.add(WorldProp(11.0f, 3.5f, 1.15f, 0.9f, PropKind.CORAL_CLUSTER, 3.0f))
                list.add(WorldProp(-9.5f, 10.5f, 1.25f, 0.9f, PropKind.CORAL_CLUSTER, 4.1f))
            }
            Biome.FIRE -> {
                // Towering obsidian crags flanking the volcanic caldera & magma rivers
                list.add(WorldProp(-10f, -8f, 1.8f, 1.8f, PropKind.OBSIDIAN_CRAG, 0.2f))
                list.add(WorldProp(11f, -9f, 1.9f, 1.8f, PropKind.OBSIDIAN_CRAG, 1.5f))
                list.add(WorldProp(15f, 4f, 1.55f, 1.6f, PropKind.OBSIDIAN_CRAG, 2.8f))
                list.add(WorldProp(-15f, 6f, 1.65f, 1.7f, PropKind.OBSIDIAN_CRAG, 3.9f))
                list.add(WorldProp(0f, -15f, 2.2f, 2.2f, PropKind.OBSIDIAN_CRAG, 5.1f))
                list.add(WorldProp(-6f, 1f, 1.2f, 0.8f, PropKind.TORCH_BRAZIER, 0f))
                list.add(WorldProp(6f, 1f, 1.2f, 0.8f, PropKind.TORCH_BRAZIER, 1.5f))
            }
            Biome.ELECTRIC -> {
                // Towering purple-white lightning vortex maelstrom center-north
                list.add(WorldProp(2f, -12f, 1.9f, 2.1f, PropKind.VORTEX_SPIRE, 0f))
                // Orbiting floating shattered basalt shards around storm cliffs
                for (i in 0 until 7) {
                    val ang = (i / 7f) * 6.28318f
                    list.add(
                        WorldProp(
                            2f + cos(ang) * 9.5f,
                            -12f + sin(ang) * 9.5f,
                            0.9f + (i % 3) * 0.25f,
                            0.7f,
                            PropKind.FLOATING_SHARD,
                            i * 0.9f
                        )
                    )
                }
                list.add(WorldProp(-13f, -2f, 1.5f, 1.5f, PropKind.OBSIDIAN_CRAG, 0.8f))
                list.add(WorldProp(15f, 2f, 1.45f, 1.4f, PropKind.OBSIDIAN_CRAG, 2.1f))
            }
            Biome.CRYSTAL -> {
                // Terraced frozen cliff waterfalls plunging into the icy river
                list.add(WorldProp(3f, -16f, 1.85f, 2.0f, PropKind.FROZEN_FALLS, 0f))
                list.add(WorldProp(12f, -10f, 1.55f, 1.8f, PropKind.FROZEN_FALLS, 1.4f))
                // Amethyst Crystal Cave spires ringing the dungeon entrance
                list.add(WorldProp(-15f, -11f, 1.4f, 0.9f, PropKind.AMETHYST_CLUSTER, 0.3f))
                list.add(WorldProp(-8.5f, -12f, 1.5f, 0.9f, PropKind.AMETHYST_CLUSTER, 1.7f))
                list.add(WorldProp(-12f, -8.5f, 1.3f, 0.8f, PropKind.AMETHYST_CLUSTER, 2.9f))
                list.add(WorldProp(7f, 6f, 1.35f, 0.9f, PropKind.AMETHYST_CLUSTER, 4.1f))
            }
            Biome.DRAGON -> {
                // Floating sky waterfall pillars soaring above the desert & clouds
                list.add(WorldProp(-11f, -13f, 1.65f, 1.4f, PropKind.FLOATING_ISLAND, 0.2f))
                list.add(WorldProp(13f, -14f, 1.8f, 1.4f, PropKind.FLOATING_ISLAND, 1.9f))
                list.add(WorldProp(0f, -20f, 2.0f, 1.6f, PropKind.FLOATING_ISLAND, 3.3f))
                // Classical Golden Desert Aqueduct Arches flanking the turquoise oasis
                list.add(WorldProp(8f, -3f, 1.45f, 1.5f, PropKind.AQUEDUCT_ARCH, 0.4f, yawDeg = 22f))
                list.add(WorldProp(16f, 5f, 1.35f, 1.4f, PropKind.AQUEDUCT_ARCH, 1.6f, yawDeg = -35f))
                // Steel Ruin Factory pipes wing on the west ridge
                list.add(WorldProp(-16f, 8f, 1.35f, 1.2f, PropKind.STEEL_PIPE, 0f))
                list.add(WorldProp(-19f, 3f, 1.2f, 1.1f, PropKind.STEEL_PIPE, 1.2f))
            }
            Biome.DARK -> {
                // Jagged dark gothic citadel spires overlooking the swamp & crypt
                list.add(WorldProp(12f, -16f, 2.1f, 2.2f, PropKind.GOTHIC_SPIRE, 0f))
                list.add(WorldProp(17f, -11f, 1.7f, 1.8f, PropKind.GOTHIC_SPIRE, 1.3f))
                list.add(WorldProp(7f, -18f, 1.6f, 1.6f, PropKind.GOTHIC_SPIRE, 2.6f))
                // Torchlit dungeon braziers guiding toward the crypt arch
                list.add(WorldProp(-9f, -10f, 1.1f, 0.6f, PropKind.TORCH_BRAZIER, 0f))
                list.add(WorldProp(-15f, -10f, 1.1f, 0.6f, PropKind.TORCH_BRAZIER, 1.1f))
                list.add(WorldProp(-4f, -4f, 1.1f, 0.6f, PropKind.TORCH_BRAZIER, 2.2f))
                list.add(WorldProp(4f, -4f, 1.1f, 0.6f, PropKind.TORCH_BRAZIER, 3.3f))
            }
            Biome.MEGA_ISLAND -> {
                // Towering cyan-to-magenta crystal crown framing the cosmic prism altar
                list.add(WorldProp(0f, -15f, 2.3f, 2.0f, PropKind.MEGA_CRYSTAL, 0f))
                list.add(WorldProp(-8f, -14f, 1.7f, 1.3f, PropKind.MEGA_CRYSTAL, 1.2f))
                list.add(WorldProp(8f, -14f, 1.7f, 1.3f, PropKind.MEGA_CRYSTAL, 2.4f))
                // Four golden light bridges radiating out from the prism altar
                list.add(WorldProp(0f, -7.5f, 1.35f, 0.3f, PropKind.LIGHT_BRIDGE, 0f, yawDeg = 0f))
                list.add(WorldProp(-7.5f, -1.5f, 1.25f, 0.3f, PropKind.LIGHT_BRIDGE, 1.1f, yawDeg = 90f))
                list.add(WorldProp(7.5f, -1.5f, 1.25f, 0.3f, PropKind.LIGHT_BRIDGE, 2.2f, yawDeg = 90f))
                // Floating crystal islands in the nebula perimeter
                list.add(WorldProp(-15f, 8f, 1.45f, 1.3f, PropKind.FLOATING_ISLAND, 0.8f))
                list.add(WorldProp(15f, 9f, 1.5f, 1.3f, PropKind.FLOATING_ISLAND, 2.5f))
                // Four torchlit altar braziers
                for (i in 0 until 4) {
                    val ang = i * 1.5708f + 0.785f
                    list.add(WorldProp(cos(ang) * 6.5f, -1.5f + sin(ang) * 6.5f, 1.1f, 0.55f, PropKind.TORCH_BRAZIER, i * 0.8f))
                }
            }
        }

        // Ruin pillars circling central clearing / altar
        val pillarRadius = if (biome == Biome.MEGA_ISLAND) 11.5f else 18f
        val pillarCount = if (biome == Biome.MEGA_ISLAND) 6 else 4
        for (i in 0 until pillarCount) {
            val ang = (i.toFloat() / pillarCount) * 6.28318f + 0.4f
            val px = cos(ang) * pillarRadius
            val pz = sin(ang) * pillarRadius - 8f
            if (heightAt(biome, px, pz) > WATER_LEVEL + 0.3f) {
                list.add(WorldProp(px, pz, 1.1f + (i % 2) * 0.25f, 0.85f, PropKind.RUIN_PILLAR, i * 1.1f))
            }
        }

        // Deterministic ring-scattered organic flora & rocks
        var seed = biome.ordinal * 917 + 13
        fun nextRand(): Float {
            seed = (seed * 1103515245 + 12345) and 0x7FFFFFFF
            return (seed and 0xFFFF) / 65535f
        }

        val targetCount = 54
        var attempts = 0
        while (list.size < targetCount && attempts < 260) {
            attempts++
            val ang = nextRand() * 6.28318f
            val r = 6.5f + nextRand() * 26.0f
            val px = cos(ang) * r
            val pz = sin(ang) * r

            if (hypot(px, pz - 6f) < 5.6f) continue
            if (hypot(px + 12f, pz + 14f) < 4.5f) continue
            if (hypot(px - 15f, pz + 8f) < 3.5f) continue

            val h = heightAt(biome, px, pz)
            if (h < WATER_LEVEL + 0.35f) continue
            if (list.any { hypot(it.x - px, it.z - pz) < 3.3f }) continue

            val pick = nextRand()
            val kind = when (biome) {
                Biome.VIRIDIAN -> when {
                    pick < 0.24f -> PropKind.CRYSTAL_TREE
                    pick < 0.58f -> PropKind.PINE_TREE
                    pick < 0.86f -> PropKind.OAK_TREE
                    else -> PropKind.BOULDER
                }
                Biome.WATER -> if (pick < 0.65f) PropKind.PALM_TREE else PropKind.BOULDER
                Biome.FIRE -> if (pick < 0.55f) PropKind.VOLCANIC_ROCK else PropKind.OBSIDIAN_CRAG
                Biome.CRYSTAL -> when {
                    pick < 0.42f -> PropKind.AMETHYST_CLUSTER
                    pick < 0.82f -> PropKind.SNOW_PINE
                    else -> PropKind.BOULDER
                }
                Biome.ELECTRIC -> when {
                    pick < 0.40f -> PropKind.CRYSTAL_SPIRE
                    pick < 0.72f -> PropKind.OBSIDIAN_CRAG
                    else -> PropKind.BOULDER
                }
                Biome.DARK -> when {
                    pick < 0.62f -> PropKind.DEADWOOD_TREE
                    pick < 0.85f -> PropKind.BOULDER
                    else -> PropKind.TORCH_BRAZIER
                }
                Biome.DRAGON -> when {
                    pick < 0.40f -> PropKind.PALM_TREE
                    pick < 0.75f -> PropKind.BOULDER
                    else -> PropKind.RUIN_PILLAR
                }
                Biome.MEGA_ISLAND -> when {
                    pick < 0.55f -> PropKind.MEGA_CRYSTAL
                    pick < 0.82f -> PropKind.CRYSTAL_SPIRE
                    else -> PropKind.RUIN_PILLAR
                }
            }
            val sc = 0.8f + nextRand() * 0.72f
            val colR = when (kind) {
                PropKind.BOULDER, PropKind.VOLCANIC_ROCK, PropKind.OBSIDIAN_CRAG -> 1.0f * sc
                PropKind.CRYSTAL_SPIRE, PropKind.AMETHYST_CLUSTER, PropKind.MEGA_CRYSTAL -> 0.85f * sc
                else -> 0.68f * sc
            }
            list.add(WorldProp(px, pz, sc, colR, kind, nextRand() * 6.28f))
        }
        return list
    }

    fun terrainRgb(biome: Biome, x: Float, z: Float, y: Float, slope: Float): Triple<Float, Float, Float> {
        val noise = (sin(x * 0.37f) * cos(z * 0.41f)) * 0.045f
        val (r, g, b) = when {
            isLavaChannel(biome, x, z) -> Triple(1.0f, 0.42f + 0.12f * sin(x + z), 0.05f)
            isToxicFissure(biome, x, z) -> Triple(0.16f, 0.96f, 0.48f)
            y < WATER_LEVEL + 0.58f -> when (biome) {
                Biome.FIRE -> Triple(0.16f, 0.12f, 0.13f) // dark obsidian coast
                Biome.CRYSTAL -> Triple(0.76f, 0.90f, 0.96f) // glacial ice shelf
                Biome.DARK -> Triple(0.14f, 0.18f, 0.22f) // swamp bog edge
                Biome.WATER -> Triple(0.95f, 0.90f, 0.74f) // bright white-sand beach
                Biome.DRAGON -> Triple(0.86f, 0.72f, 0.40f) // golden oasis shoreline
                else -> Triple(0.84f, 0.76f, 0.56f)
            }
            slope > 0.72f -> when (biome) {
                Biome.FIRE -> Triple(0.20f, 0.15f, 0.16f)
                Biome.CRYSTAL -> Triple(0.62f, 0.76f, 0.88f)
                Biome.ELECTRIC -> Triple(0.26f, 0.28f, 0.34f)
                Biome.DARK -> Triple(0.20f, 0.16f, 0.30f)
                Biome.DRAGON -> Triple(0.68f, 0.56f, 0.38f)
                Biome.MEGA_ISLAND -> Triple(0.32f, 0.22f, 0.58f)
                else -> Triple(0.42f, 0.44f, 0.38f)
            }
            y > 6.2f -> when (biome) {
                Biome.FIRE -> Triple(0.22f, 0.12f, 0.13f)
                Biome.CRYSTAL -> Triple(0.95f, 0.98f, 1.0f)
                Biome.DRAGON -> Triple(0.74f, 0.65f, 0.48f)
                Biome.MEGA_ISLAND -> Triple(0.72f, 0.42f, 0.98f)
                else -> Triple(0.86f, 0.90f, 0.92f)
            }
            else -> when (biome) {
                Biome.VIRIDIAN -> {
                    val path = abs(x - sin(z * 0.12f) * 3.5f) < 2.25f && z > -16f && z < 16f
                    val border = abs(abs(x - sin(z * 0.12f) * 3.5f) - 2.25f) < 0.35f && z > -16f && z < 16f
                    when {
                        border -> Triple(0.46f, 0.88f, 0.96f) // bioluminescent flower trim
                        path -> Triple(0.48f, 0.52f, 0.46f) // cobblestone shrine trail
                        else -> Triple(0.16f + noise, 0.56f + noise * 1.4f, 0.24f + noise)
                    }
                }
                Biome.WATER -> Triple(0.22f + noise, 0.68f + noise, 0.46f + noise)
                Biome.ELECTRIC -> Triple(0.26f + noise, 0.29f + noise, 0.35f + noise)
                Biome.FIRE -> Triple(0.24f + noise, 0.16f + noise, 0.15f + noise)
                Biome.CRYSTAL -> Triple(0.84f + noise, 0.94f + noise, 1.0f)
                Biome.DRAGON -> Triple(0.84f + noise * 1.4f, 0.67f + noise, 0.32f + noise)
                Biome.DARK -> Triple(0.14f + noise, 0.17f + noise, 0.22f + noise)
                Biome.MEGA_ISLAND -> Triple(0.28f + noise, 0.20f + noise, 0.54f + noise)
            }
        }
        return Triple(r.coerceIn(0f, 1f), g.coerceIn(0f, 1f), b.coerceIn(0f, 1f))
    }

    fun speedFluxPadsFor(biome: Biome): List<SpeedFluxPad> = listOf(
        SpeedFluxPad(x = 0f, z = 0f, yawDeg = 0f),
        SpeedFluxPad(x = -6.5f, z = -7.5f, yawDeg = 35f),
        SpeedFluxPad(x = 7.5f, z = -3.5f, yawDeg = -45f),
        SpeedFluxPad(x = 1.5f, z = 11.5f, yawDeg = 180f)
    )

    fun resolveCollision(biome: Biome, x: Float, z: Float, props: List<WorldProp>, entityRadius: Float = 0.55f): Pair<Float, Float> {
        var nx = x
        var nz = z
        val dist = hypot(nx, nz)
        if (dist > WORLD_BOUND) {
            val s = WORLD_BOUND / dist
            nx *= s; nz *= s
        }
        for (p in props) {
            if (p.kind == PropKind.DUNGEON_ARCH || p.kind == PropKind.WATERFALL_ARCH ||
                p.kind == PropKind.ATLANTIS_ARCH || p.kind == PropKind.AQUEDUCT_ARCH ||
                p.kind == PropKind.LIGHT_BRIDGE || p.kind == PropKind.FLOATING_SHARD ||
                p.kind == PropKind.CORAL_CLUSTER
            ) continue
            val dx = nx - p.x
            val dz = nz - p.z
            val d = hypot(dx, dz)
            val minD = p.radius + entityRadius
            if (d in 0.0001f..minD) {
                val push = (minD - d) / d
                nx += dx * push
                nz += dz * push
            }
        }
        return nx to nz
    }
}

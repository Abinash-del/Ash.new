package com.example.graphics.gl

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import androidx.compose.ui.graphics.Color
import com.example.data.*
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class World3DSnapshot(
    val biome: Biome = Biome.VIRIDIAN,
    val weather: Weather = Weather.SUNNY,
    val timeOfDay: TimeOfDay = TimeOfDay.DAY,
    val quality: GraphicsQuality = GraphicsQuality.HIGH,
    val trainerX: Float = 0f,
    val trainerZ: Float = 6f,
    val trainerY: Float = 0f,
    val trainerYawDeg: Float = 180f,
    val trainerAction: TrainerActionState = TrainerActionState.IDLE,
    val cameraYawDeg: Float = 0f,
    val cameraPitchDeg: Float = 24f,
    val cameraDistance: Float = 12.5f,
    val hairColor: Color = Color(0xFF78350F),
    val outfitColor: Color = Color(0xFF10B981),
    val capColor: Color = Color(0xFF047857),
    val appearance: TrainerAppearance = TrainerAppearance(),
    val speedBoostActive: Boolean = false,
    val partnerSpeciesId: Int = 25,
    val partnerShiny: Boolean = false,
    val partnerX: Float = 1.6f,
    val partnerZ: Float = 7.4f,
    val spawns: List<WildSpawn> = emptyList(),
    val treasures: List<DungeonTreasure> = emptyList(),
    val openedTreasureIds: Set<String> = emptySet(),
    val speedFluxPads: List<SpeedFluxPad> = emptyList(),
    val thrownBall: ThrownBall3D = ThrownBall3D(),
    val dustPuffs: List<DustPuff3D> = emptyList(),
    val impactFlashes: List<ImpactFlash3D> = emptyList(),
    val targetedSpawnId: String? = null,
    val radarPulse: Float = 0f,
    val underwater: Boolean = false,
    val inCave: Boolean = false,
    val useArticulatedRigs: Boolean = false
)

class ForestGlRenderer(
    private val context: Context
) : GLSurfaceView.Renderer {

    @Volatile
    var snapshot: World3DSnapshot = World3DSnapshot()

    // Shaders
    private var litColorProg = 0
    private var spriteProg = 0

    // Lit Color Uniforms & Attribs
    private var uMvp = 0
    private var uModel = 0
    private var uLightDir = 0
    private var uFogColor = 0
    private var uFogDensity = 0
    private var uAmbient = 0
    private var uTint = 0
    private var uAlpha = 0
    private var uEmissive = 0
    private var uSpecStrength = 0
    private var uViewPos = 0
    private var aPos = 0
    private var aNormal = 0
    private var aColor = 0

    // Sprite Uniforms & Attribs
    private var sMvp = 0
    private var sTex = 0
    private var sTint = 0
    private var sAlpha = 0
    private var sShinyShift = 0
    private var sPos = 0
    private var sUv = 0

    // Cached meshes
    private var terrainBiome: Biome? = null
    private var terrainQuality: GraphicsQuality? = null
    private var terrainPosBuf: FloatBuffer? = null
    private var terrainNormBuf: FloatBuffer? = null
    private var terrainColBuf: FloatBuffer? = null
    private var terrainIdxBuf: ShortBuffer? = null
    private var terrainIdxCount = 0
    private var currentProps: List<WorldTerrain.WorldProp> = emptyList()

    // Unit primitive buffers (pos, normal)
    private lateinit var boxPos: FloatBuffer
    private lateinit var boxNorm: FloatBuffer
    private lateinit var boxColWhite: FloatBuffer
    private var boxVertCount = 0

    private lateinit var conePos: FloatBuffer
    private lateinit var coneNorm: FloatBuffer
    private lateinit var coneColWhite: FloatBuffer
    private var coneVertCount = 0

    private lateinit var quadPos: FloatBuffer
    private lateinit var quadUv: FloatBuffer

    private lateinit var discPos: FloatBuffer
    private lateinit var discNorm: FloatBuffer
    private lateinit var discColWhite: FloatBuffer
    private var discVertCount = 0

    private lateinit var ringPos: FloatBuffer
    private lateinit var ringNorm: FloatBuffer
    private lateinit var ringColWhite: FloatBuffer
    private var ringVertCount = 0

    // Water plane mesh
    private lateinit var waterPos: FloatBuffer
    private lateinit var waterNorm: FloatBuffer
    private lateinit var waterCol: FloatBuffer
    private var waterVertCount = 0

    // Textures per species ID (plus async downloaded artwork cache for 1,300+ Pokémon)
    private val speciesTextures = mutableMapOf<Int, Int>()
    private val remotePendingBitmaps = java.util.concurrent.ConcurrentHashMap<Int, Bitmap>()
    private val remoteFetchingIds = java.util.concurrent.ConcurrentHashMap.newKeySet<Int>()
    private val remoteFailedIds = java.util.concurrent.ConcurrentHashMap.newKeySet<Int>()
    private val artworkExecutor = java.util.concurrent.Executors.newFixedThreadPool(3)

    // Reusable matrices
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    // Weather particles
    private data class Particle(var x: Float, var y: Float, var z: Float, var speed: Float, val seed: Float)
    private val particles = ArrayList<Particle>(140)

    private var startTimeNs = System.nanoTime()
    private var lastFrameNs = System.nanoTime()

    fun shutdown() {
        artworkExecutor.shutdownNow()
        remotePendingBitmaps.values.forEach { if (!it.isRecycled) it.recycle() }
        remotePendingBitmaps.clear()
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        litColorProg = GlMath.compileProgram(LIT_VERT_SHADER, LIT_FRAG_SHADER)
        uMvp = GLES20.glGetUniformLocation(litColorProg, "uMvp")
        uModel = GLES20.glGetUniformLocation(litColorProg, "uModel")
        uLightDir = GLES20.glGetUniformLocation(litColorProg, "uLightDir")
        uFogColor = GLES20.glGetUniformLocation(litColorProg, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(litColorProg, "uFogDensity")
        uAmbient = GLES20.glGetUniformLocation(litColorProg, "uAmbient")
        uTint = GLES20.glGetUniformLocation(litColorProg, "uTint")
        uAlpha = GLES20.glGetUniformLocation(litColorProg, "uAlpha")
        uEmissive = GLES20.glGetUniformLocation(litColorProg, "uEmissive")
        uSpecStrength = GLES20.glGetUniformLocation(litColorProg, "uSpecStrength")
        uViewPos = GLES20.glGetUniformLocation(litColorProg, "uViewPos")
        aPos = GLES20.glGetAttribLocation(litColorProg, "aPos")
        aNormal = GLES20.glGetAttribLocation(litColorProg, "aNormal")
        aColor = GLES20.glGetAttribLocation(litColorProg, "aColor")

        spriteProg = GlMath.compileProgram(SPRITE_VERT_SHADER, SPRITE_FRAG_SHADER)
        sMvp = GLES20.glGetUniformLocation(spriteProg, "uMvp")
        sTex = GLES20.glGetUniformLocation(spriteProg, "uTex")
        sTint = GLES20.glGetUniformLocation(spriteProg, "uTint")
        sAlpha = GLES20.glGetUniformLocation(spriteProg, "uAlpha")
        sShinyShift = GLES20.glGetUniformLocation(spriteProg, "uShinyShift")
        sPos = GLES20.glGetAttribLocation(spriteProg, "aPos")
        sUv = GLES20.glGetAttribLocation(spriteProg, "aUv")

        buildPrimitiveMeshes()
        initParticles()
        speciesTextures.clear()
        terrainBiome = null
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 52f, aspect, 0.4f, 190f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.06f)
        lastFrameNs = now
        val t = (now - startTimeNs) / 1_000_000_000f

        val snap = snapshot
        if (terrainBiome != snap.biome || terrainQuality != snap.quality) {
            rebuildTerrain(snap.biome, snap.quality)
        }

        // Dynamic sky, sun & fog lighting based on biome + weather + time of day
        val dayFactor = when (snap.timeOfDay) {
            TimeOfDay.DAY -> 1.0f
            TimeOfDay.DUSK -> 0.68f
            TimeOfDay.NIGHT -> 0.34f
        }
        val lightningPulse = (snap.weather == Weather.THUNDERSTORM || snap.biome == Biome.ELECTRIC) &&
            sin(t * 7.3f) > 0.94f && cos(t * 19.1f) > 0.55f
        val lightningFlash = if (lightningPulse) 0.52f else 0f
        val stormDim = when {
            snap.weather == Weather.RAIN || snap.weather == Weather.THUNDERSTORM -> 0.76f
            snap.weather == Weather.STARLIGHT -> 0.62f
            else -> 1.0f
        }
        val heatR = if (snap.weather == Weather.HEAT_HAZE) 0.14f else 0f
        val heatG = if (snap.weather == Weather.HEAT_HAZE) 0.05f else 0f
        val auroraR = if (snap.weather == Weather.STARLIGHT) 0.10f else 0f
        val auroraB = if (snap.weather == Weather.STARLIGHT) 0.18f else 0f

        var skyR = (snap.biome.skyHorizonColor.red * dayFactor * stormDim + lightningFlash + heatR + auroraR).coerceIn(0f, 1f)
        var skyG = (snap.biome.skyHorizonColor.green * dayFactor * stormDim + lightningFlash + heatG).coerceIn(0f, 1f)
        var skyB = (snap.biome.skyHorizonColor.blue * dayFactor * stormDim + lightningFlash + auroraB).coerceIn(0f, 1f)
        var fogR = (snap.biome.fogColor.red * dayFactor * stormDim + lightningFlash * 0.6f + heatR + auroraR).coerceIn(0f, 1f)
        var fogG = (snap.biome.fogColor.green * dayFactor * stormDim + lightningFlash * 0.6f + heatG).coerceIn(0f, 1f)
        var fogB = (snap.biome.fogColor.blue * dayFactor * stormDim + lightningFlash * 0.6f + auroraB).coerceIn(0f, 1f)

        // Underwater Atlantis & Cave/Crypt atmospheric overrides
        if (snap.underwater) {
            skyR = 0.04f; skyG = 0.34f; skyB = 0.46f
            fogR = 0.05f; fogG = 0.40f; fogB = 0.54f
        } else if (snap.inCave) {
            skyR = (skyR * 0.32f + 0.06f).coerceIn(0f, 1f)
            skyG = (skyG * 0.32f + 0.05f).coerceIn(0f, 1f)
            skyB = (skyB * 0.42f + 0.11f).coerceIn(0f, 1f)
            fogR = skyR; fogG = skyG; fogB = skyB
        }

        GLES20.glClearColor(skyR, skyG, skyB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Third-person free-orbit camera
        val camYawRad = Math.toRadians(snap.cameraYawDeg.toDouble()).toFloat()
        val camPitchRad = Math.toRadians(snap.cameraPitchDeg.toDouble()).toFloat()
        val horizDist = snap.cameraDistance * cos(camPitchRad)
        val camX = snap.trainerX + sin(camYawRad) * horizDist
        val camZ = snap.trainerZ + cos(camYawRad) * horizDist
        val groundUnderCam = WorldTerrain.heightAt(snap.biome, camX, camZ).coerceAtLeast(WorldTerrain.WATER_LEVEL)
        val camY = (snap.trainerY + 1.9f + snap.cameraDistance * sin(camPitchRad)).coerceAtLeast(groundUnderCam + 1.4f)

        Matrix.setLookAtM(
            viewMatrix, 0,
            camX, camY, camZ,
            snap.trainerX, snap.trainerY + 1.55f, snap.trainerZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val sunAngle = when (snap.timeOfDay) {
            TimeOfDay.DAY -> 0.55f
            TimeOfDay.DUSK -> 1.35f
            TimeOfDay.NIGHT -> 2.15f
        }
        val lightDirX = sin(sunAngle) * 0.65f
        val lightDirY = cos(sunAngle).coerceAtLeast(0.32f)
        val lightDirZ = 0.52f
        val lLen = sqrt(lightDirX * lightDirX + lightDirY * lightDirY + lightDirZ * lightDirZ)
        val ambient = when {
            snap.underwater -> 0.54f
            snap.inCave -> 0.30f
            else -> (0.38f + dayFactor * 0.25f + lightningFlash * 0.35f).coerceIn(0.28f, 0.9f)
        }
        val fogDensity = when {
            snap.underwater -> 0.036f
            snap.inCave -> 0.028f
            snap.weather == Weather.RAIN || snap.weather == Weather.THUNDERSTORM -> 0.022f
            snap.weather == Weather.SNOW -> 0.021f
            snap.weather == Weather.HEAT_HAZE -> 0.019f
            else -> if (snap.quality == GraphicsQuality.LOW) 0.017f else 0.012f
        }

        // ---- 1. Render Lit Solid 3D World ----
        GLES20.glUseProgram(litColorProg)
        GLES20.glUniform3f(uLightDir, lightDirX / lLen, lightDirY / lLen, lightDirZ / lLen)
        GLES20.glUniform3f(uFogColor, fogR, fogG, fogB)
        GLES20.glUniform1f(uFogDensity, fogDensity)
        GLES20.glUniform1f(uAmbient, ambient)
        GLES20.glUniform1f(uAlpha, 1.0f)
        GLES20.glUniform1f(uEmissive, 0.0f)
        GLES20.glUniform1f(uSpecStrength, 0.12f)
        GLES20.glUniform3f(uViewPos, camX, camY, camZ)

        // Terrain heightmap
        val tp = terrainPosBuf
        val tn = terrainNormBuf
        val tc = terrainColBuf
        val ti = terrainIdxBuf
        if (tp != null && tn != null && tc != null && ti != null) {
            Matrix.setIdentityM(modelMatrix, 0)
            uploadModel(1f, 1f, 1f, 1f, emissive = 0f, spec = if (snap.biome == Biome.CRYSTAL || snap.weather == Weather.RAIN) 0.38f else 0.10f)
            drawIndexedMesh(tp, tn, tc, ti, terrainIdxCount)
        }

        // Distant Horizon Archipelago Ring (scenic mountains, volcanic cones, crystal spires)
        drawHorizonArchipelago(snap.biome, t)

        // Reference-Matched 3D Landmarks, Trees, Waterfalls, Ruins, Shrines & Egg Stumps
        for (p in currentProps) {
            val py = WorldTerrain.heightAt(snap.biome, p.x, p.z)
            WorldLandmarksRenderer.drawProp(
                biome = snap.biome,
                weather = snap.weather,
                p = p,
                y = py,
                t = t,
                box = { x, y, z, sx, sy, sz, rotY, rotZ, r, g, b, a, em, spec ->
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, y, z)
                    if (rotY != 0f) Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
                    if (rotZ != 0f) Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
                    Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
                    uploadModel(r, g, b, a, em, spec)
                    drawArrayMesh(boxPos, boxNorm, boxColWhite, boxVertCount)
                },
                cone = { x, y, z, rad, h, swayDeg, r, g, b, a, em, spec ->
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, x, y, z)
                    if (swayDeg != 0f) Matrix.rotateM(modelMatrix, 0, swayDeg, 0f, 0f, 1f)
                    Matrix.scaleM(modelMatrix, 0, rad, h, rad)
                    uploadModel(r, g, b, a, em, spec)
                    drawArrayMesh(conePos, coneNorm, coneColWhite, coneVertCount)
                }
            )
        }

        // Dungeon Treasures (animated floating golden chests!)
        for (tr in snap.treasures) {
            if (tr.id in snap.openedTreasureIds) continue
            val ty = WorldTerrain.heightAt(snap.biome, tr.x, tr.z)
            drawTreasureChest(tr.x, ty, tr.z, t)
        }

        // UNITE-style luminous Goal Zones & Speed-Flux Chevron Boost Pads
        drawUniteGoalZone(0f, WorldTerrain.heightAt(snap.biome, 0f, 6f) + 0.14f, 6f, 4.2f, 0.14f, 0.90f, 0.68f, t)
        drawUniteGoalZone(-12f, WorldTerrain.heightAt(snap.biome, -12f, -14f) + 0.14f, -14f, 3.8f, 0.96f, 0.78f, 0.22f, t + 1.2f)
        for (pad in snap.speedFluxPads) {
            val py = WorldTerrain.heightAt(snap.biome, pad.x, pad.z).coerceAtLeast(WorldTerrain.WATER_LEVEL)
            drawSpeedFluxPad(pad.x, py + 0.16f, pad.z, pad.yawDeg, t)
        }

        // Radar Pulse Expanding Ring
        if (snap.radarPulse > 0f && snap.radarPulse < 1f) {
            val rRadius = 1.5f + snap.radarPulse * 28f
            val rAlpha = (1f - snap.radarPulse) * 0.72f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, snap.trainerX, snap.trainerY + 0.35f, snap.trainerZ)
            Matrix.scaleM(modelMatrix, 0, rRadius, 1f, rRadius)
            uploadModel(0.13f, 0.83f, 0.63f, rAlpha)
            drawArrayMesh(ringPos, ringNorm, ringColWhite, ringVertCount)
        }

        // Speed-Boost Aura Ring under Trainer
        if (snap.speedBoostActive) {
            val pulse = 1.15f + 0.2f * sin(t * 14f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, snap.trainerX, snap.trainerY + 0.18f, snap.trainerZ)
            Matrix.scaleM(modelMatrix, 0, pulse, 1f, pulse)
            uploadModel(0.22f, 0.92f, 1.0f, 0.88f)
            drawArrayMesh(ringPos, ringNorm, ringColWhite, ringVertCount)
        }

        // Dust Puffs (from sprinting Trainer & fleeing Pokémon!)
        for (puff in snap.dustPuffs) {
            val sc = puff.scale * (0.65f + puff.age * 1.1f)
            val alpha = (1f - puff.age).coerceIn(0f, 1f) * 0.65f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, puff.x, puff.y + puff.age * 0.55f, puff.z)
            Matrix.scaleM(modelMatrix, 0, sc, sc * 0.72f, sc)
            uploadModel(puff.color.red, puff.color.green, puff.color.blue, alpha)
            drawArrayMesh(boxPos, boxNorm, boxColWhite, boxVertCount)
        }

        // Impact Flash Rings (Poké Ball hit / Speed-Flux trigger)
        for (fx in snap.impactFlashes) {
            val r = 0.8f + fx.age * 3.8f
            val alpha = (1f - fx.age).coerceIn(0f, 1f) * 0.92f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, fx.x, fx.y, fx.z)
            Matrix.scaleM(modelMatrix, 0, r, 1f, r)
            uploadModel(fx.color.red, fx.color.green, fx.color.blue, alpha)
            drawArrayMesh(ringPos, ringNorm, ringColWhite, ringVertCount)
        }

        // Homing 3D Arcing Spinning Poké Ball Projectile!
        if (snap.thrownBall.active) {
            drawThrownBall3D(snap.thrownBall, t)
        }

        // Articulated 3D Human Trainer (customized gender/skin/eyes/hair/outfit!)
        drawTrainer3D(snap, t)

        // Water / Lava Animated Plane (translucent + specular shimmer)
        GLES20.glDepthMask(false)
        val waveBob = sin(t * 1.4f) * 0.08f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, WorldTerrain.WATER_LEVEL + waveBob, 0f)
        val wc = snap.biome.waterColor
        val waterAlpha = if (snap.underwater) 0.38f else if (snap.biome.lavaWater) 0.94f else 0.72f
        val shimmer = if (snap.biome.lavaWater) 0.9f + 0.12f * sin(t * 3.1f) else 1f
        val waterEm = if (snap.biome.lavaWater) 0.68f else if (snap.biome == Biome.DARK) 0.35f else 0.05f
        uploadModel(wc.red * shimmer, wc.green * shimmer, wc.blue * shimmer, waterAlpha, emissive = waterEm, spec = 0.88f)
        drawArrayMesh(waterPos, waterNorm, waterCol, waterVertCount)

        // Volumetric sunbeam shafts over Dungeon Shrine & Atlantis Reef (High/Medium quality)
        if (snap.quality.showSunbeams) {
            drawVolumetricBeacon(-12f, WorldTerrain.heightAt(snap.biome, -12f, -14f), -14f, snap.biome.isIsland, t)
            if (snap.biome == Biome.MEGA_ISLAND) {
                drawVolumetricBeacon(0f, WorldTerrain.heightAt(snap.biome, 0f, -14f), -14f, true, t + 1f)
            }
            if (snap.underwater || snap.biome == Biome.WATER) {
                drawVolumetricBeacon(9.5f, -1.5f, 6.5f, false, t + 0.4f)
                drawVolumetricBeacon(12.0f, -1.5f, 9.5f, false, t + 1.8f)
            }
        }
        // Multi-segment jagged 3D lightning bolts during Thunderstorm / Electric Island
        if (lightningPulse) {
            drawLightningBolt(snap.trainerX + sin(t * 17f) * 14f, snap.trainerZ - 14f + cos(t * 13f) * 8f, t)
            drawLightningBolt(snap.trainerX - 11f, snap.trainerZ - 8f, t + 0.9f)
        }
        GLES20.glDepthMask(true)

        // ---- 2. Render Grounded Shadows & Aura Rings ----
        GLES20.glDepthMask(false)
        // Trainer shadow
        val tGround = WorldTerrain.heightAt(snap.biome, snap.trainerX, snap.trainerZ).coerceAtLeast(WorldTerrain.WATER_LEVEL)
        drawGroundShadow(snap.trainerX, tGround + 0.08f, snap.trainerZ, 0.75f, 0.34f)
        if (snap.trainerAction == TrainerActionState.SWIM) {
            val ripple = 0.8f + (t % 1f) * 1.4f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, snap.trainerX, WorldTerrain.WATER_LEVEL + 0.12f, snap.trainerZ)
            Matrix.scaleM(modelMatrix, 0, ripple, 1f, ripple)
            uploadModel(0.85f, 0.97f, 1.0f, (1f - (t % 1f)) * 0.6f)
            drawArrayMesh(ringPos, ringNorm, ringColWhite, ringVertCount)
        }

        // Partner shadow
        val pGround = WorldTerrain.heightAt(snap.biome, snap.partnerX, snap.partnerZ).coerceAtLeast(WorldTerrain.WATER_LEVEL)
        val partnerSp = GameCatalog.getSpecies(snap.partnerSpeciesId)
        drawGroundShadow(snap.partnerX, pGround + 0.08f, snap.partnerZ, 0.85f * partnerSp.worldScale, 0.32f)

        // Wild Pokémon contact shadows, Target Lock ring & Shiny / Boss / Fleeing rings
        for (sp in snap.spawns) {
            val species = GameCatalog.getSpecies(sp.speciesId)
            val gy = WorldTerrain.heightAt(snap.biome, sp.x, sp.y).coerceAtLeast(WorldTerrain.WATER_LEVEL)
            val sc = species.worldScale * (if (sp.isBoss) 1.35f else 1.0f)
            drawGroundShadow(sp.x, gy + 0.08f, sp.y, 0.95f * sc, 0.34f)
            if (sp.spawnId == snap.targetedSpawnId) {
                val lockR = sc * (1.42f + 0.12f * sin(t * 9f))
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, sp.x, gy + 0.15f, sp.y)
                Matrix.scaleM(modelMatrix, 0, lockR, 1f, lockR)
                uploadModel(0.13f, 0.94f, 0.66f, 0.88f)
                drawArrayMesh(ringPos, ringNorm, ringColWhite, ringVertCount)
            }
            if (sp.shiny || sp.isBoss) {
                val pulseR = sc * (1.2f + 0.16f * sin(t * 4f + sp.phaseOffset))
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, sp.x, gy + 0.14f, sp.y)
                Matrix.scaleM(modelMatrix, 0, pulseR, 1f, pulseR)
                if (sp.shiny) uploadModel(0.98f, 0.82f, 0.25f, 0.78f)
                else uploadModel(0.96f, 0.32f, 0.78f, 0.75f)
                drawArrayMesh(ringPos, ringNorm, ringColWhite, ringVertCount)
            }
            // Startled exclamation beacon diamond above fleeing Pokémon!
            if (sp.fleeing) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, sp.x, gy + 2.85f * sc + abs(sin(t * 10f)) * 0.22f, sp.y)
                Matrix.rotateM(modelMatrix, 0, t * 180f, 0f, 1f, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.22f, 0.52f, 0.22f)
                uploadModel(1.0f, 0.32f, 0.25f, 0.95f)
                drawArrayMesh(boxPos, boxNorm, boxColWhite, boxVertCount)
            }
        }
        GLES20.glDepthMask(true)

        // ---- 3. Render Articulated 3D Pokémon Rigs (or Billboard fallback) ----
        if (snap.useArticulatedRigs) {
            GLES20.glUseProgram(litColorProg)
            val rigBox: (FloatArray, Float, Float, Float, Float, Float) -> Unit = { mArr, r, g, b, em, spec ->
                System.arraycopy(mArr, 0, modelMatrix, 0, 16)
                uploadModel(r, g, b, 1f, em, spec)
                drawArrayMesh(boxPos, boxNorm, boxColWhite, boxVertCount)
            }
            val rigCone: (FloatArray, Float, Float, Float, Float, Float) -> Unit = { mArr, r, g, b, em, spec ->
                System.arraycopy(mArr, 0, modelMatrix, 0, 16)
                uploadModel(r, g, b, 1f, em, spec)
                drawArrayMesh(conePos, coneNorm, coneColWhite, coneVertCount)
            }

            // Partner articulated 3D rig
            val pRigY = WorldTerrain.heightAt(snap.biome, snap.partnerX, snap.partnerZ).coerceAtLeast(WorldTerrain.WATER_LEVEL)
            val pPose = when (snap.trainerAction) {
                TrainerActionState.RUN -> Creature3DRig.PoseState.RUN_FLEE
                TrainerActionState.WALK -> Creature3DRig.PoseState.WALK
                TrainerActionState.SWIM -> Creature3DRig.PoseState.SWIM
                else -> if (partnerSp.behavior == Behavior.FLY) Creature3DRig.PoseState.FLY else Creature3DRig.PoseState.IDLE
            }
            val partnerYaw = Math.toDegrees(kotlin.math.atan2((snap.trainerX - snap.partnerX).toDouble(), (snap.trainerZ - snap.partnerZ).toDouble())).toFloat()
            Creature3DRig.draw(
                species = partnerSp,
                x = snap.partnerX,
                y = pRigY,
                z = snap.partnerZ,
                yawDeg = partnerYaw,
                scale = 1.25f * partnerSp.worldScale,
                shiny = snap.partnerShiny,
                isBoss = false,
                pose = pPose,
                t = t,
                phase = 0f,
                drawBox = rigBox,
                drawCone = rigCone
            )

            // Wild Pokémon articulated 3D rigs
            for (sp in snap.spawns) {
                val species = GameCatalog.getSpecies(sp.speciesId)
                val gy = WorldTerrain.heightAt(snap.biome, sp.x, sp.y).coerceAtLeast(WorldTerrain.WATER_LEVEL)
                val moving = abs(sp.vx) + abs(sp.vy) > 0.25f
                val pose = when {
                    species.behavior == Behavior.FLY -> Creature3DRig.PoseState.FLY
                    species.behavior == Behavior.SWIM && WorldTerrain.isWater(snap.biome, sp.x, sp.y) -> Creature3DRig.PoseState.SWIM
                    sp.fleeing -> Creature3DRig.PoseState.RUN_FLEE
                    moving -> Creature3DRig.PoseState.WALK
                    species.behavior == Behavior.SLEEP -> Creature3DRig.PoseState.SLEEP
                    else -> Creature3DRig.PoseState.IDLE
                }
                val yaw = if (moving) Math.toDegrees(kotlin.math.atan2(sp.vx.toDouble(), sp.vy.toDouble())).toFloat()
                else Math.toDegrees(kotlin.math.atan2((snap.trainerX - sp.x).toDouble(), (snap.trainerZ - sp.y).toDouble())).toFloat()
                Creature3DRig.draw(
                    species = species,
                    x = sp.x,
                    y = gy,
                    z = sp.y,
                    yawDeg = yaw,
                    scale = 1.35f * species.worldScale,
                    shiny = sp.shiny,
                    isBoss = sp.isBoss,
                    pose = pose,
                    t = t,
                    phase = sp.phaseOffset,
                    drawBox = rigBox,
                    drawCone = rigCone
                )
            }
        } else {
            GLES20.glUseProgram(spriteProg)
            val drawList = ArrayList<Triple<Float, Int, () -> Unit>>(snap.spawns.size + 1)
            val pDistSq = sqDist(camX, camZ, snap.partnerX, snap.partnerZ)
            drawList.add(Triple(pDistSq, snap.partnerSpeciesId) {
                val py = WorldTerrain.heightAt(snap.biome, snap.partnerX, snap.partnerZ).coerceAtLeast(WorldTerrain.WATER_LEVEL)
                val bob = if (partnerSp.behavior == Behavior.FLY) 0.8f + sin(t * 2.5f) * 0.22f
                else abs(sin(t * 4.2f)) * (if (snap.trainerAction == TrainerActionState.RUN) 0.28f else 0.14f)
                drawCreatureBillboard(
                    speciesId = partnerSp.id,
                    x = snap.partnerX,
                    y = py + bob,
                    z = snap.partnerZ,
                    scale = 2.35f * partnerSp.worldScale,
                    camYawDeg = snap.cameraYawDeg,
                    shiny = snap.partnerShiny,
                    timeSec = t,
                    phase = 0f,
                    isBoss = false,
                    lightBoost = (0.72f + dayFactor * 0.35f).coerceAtMost(1.08f)
                )
            })
            for (sp in snap.spawns) {
                val species = GameCatalog.getSpecies(sp.speciesId)
                val dSq = sqDist(camX, camZ, sp.x, sp.y)
                drawList.add(Triple(dSq, sp.speciesId) {
                    val gy = WorldTerrain.heightAt(snap.biome, sp.x, sp.y).coerceAtLeast(WorldTerrain.WATER_LEVEL)
                    val moving = abs(sp.vx) + abs(sp.vy) > 0.25f
                    val hover = when {
                        species.behavior == Behavior.FLY -> 1.05f + sin(t * 3.0f + sp.phaseOffset) * 0.36f
                        sp.fleeing -> abs(sin(t * 14f + sp.phaseOffset)) * 0.42f
                        moving -> abs(sin(t * 6.5f + sp.phaseOffset)) * 0.22f
                        species.behavior == Behavior.SLEEP -> sin(t * 1.4f + sp.phaseOffset) * 0.04f
                        else -> abs(sin(t * 2.2f + sp.phaseOffset)) * 0.09f
                    }
                    val sc = (if (sp.isBoss) 3.4f else 2.58f) * species.worldScale
                    val tiltDeg = when {
                        sp.fleeing -> if (sp.facingRight) 14f else -14f
                        moving -> if (sp.facingRight) 6f else -6f
                        else -> 0f
                    }
                    drawCreatureBillboard(
                        speciesId = sp.speciesId,
                        x = sp.x,
                        y = gy + hover,
                        z = sp.y,
                        scale = sc,
                        camYawDeg = snap.cameraYawDeg,
                        shiny = sp.shiny,
                        timeSec = t,
                        phase = sp.phaseOffset,
                        isBoss = sp.isBoss,
                        lightBoost = (0.80f + dayFactor * 0.28f + lightningFlash * 0.16f).coerceAtMost(1.12f),
                        tiltDeg = tiltDeg,
                        squash = if (sp.fleeing) 1.08f + abs(sin(t * 14f)) * 0.08f else 1.0f,
                        flipX = !sp.facingRight
                    )
                })
            }
            drawList.sortByDescending { it.first }
            for (item in drawList) item.third()
        }

        // ---- 4. Weather, Bubbles, Heat Haze Embers & Shiny Sparkle Particles ----
        GLES20.glUseProgram(litColorProg)
        GLES20.glDepthMask(false)
        renderParticles(snap, dt, t)
        GLES20.glDepthMask(true)
    }

    private fun drawCreatureBillboard(
        speciesId: Int,
        x: Float,
        y: Float,
        z: Float,
        scale: Float,
        camYawDeg: Float,
        shiny: Boolean,
        timeSec: Float,
        phase: Float,
        isBoss: Boolean,
        lightBoost: Float,
        tiltDeg: Float = 0f,
        squash: Float = 1f,
        flipX: Boolean = false
    ) {
        val texId = getOrCreateSpeciesTexture(speciesId)
        val breathe = 1f + sin(timeSec * 3.1f + phase) * 0.035f
        val sx = (if (flipX) -1f else 1f) * scale * squash * (1f + (1f - breathe) * 0.6f)
        val sy = scale * (breathe / squash.coerceAtLeast(0.85f))

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, camYawDeg, 0f, 1f, 0f)
        if (tiltDeg != 0f) Matrix.rotateM(modelMatrix, 0, tiltDeg, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(sTex, 0)
        GLES20.glUniformMatrix4fv(sMvp, 1, false, mvpMatrix, 0)
        if (shiny) {
            GLES20.glUniform3f(sTint, lightBoost * 1.08f, lightBoost * 1.02f, lightBoost * 1.15f)
            GLES20.glUniform1f(sShinyShift, 1.0f)
        } else if (isBoss) {
            GLES20.glUniform3f(sTint, lightBoost * 1.12f, lightBoost * 0.92f, lightBoost * 1.12f)
            GLES20.glUniform1f(sShinyShift, 0.0f)
        } else {
            GLES20.glUniform3f(sTint, lightBoost, lightBoost, lightBoost)
            GLES20.glUniform1f(sShinyShift, 0.0f)
        }
        GLES20.glUniform1f(sAlpha, 1.0f)

        GLES20.glEnableVertexAttribArray(sPos)
        GLES20.glEnableVertexAttribArray(sUv)
        GLES20.glVertexAttribPointer(sPos, 3, GLES20.GL_FLOAT, false, 0, quadPos)
        GLES20.glVertexAttribPointer(sUv, 2, GLES20.GL_FLOAT, false, 0, quadUv)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        GLES20.glDisableVertexAttribArray(sPos)
        GLES20.glDisableVertexAttribArray(sUv)
    }

    private fun drawTrainer3D(snap: World3DSnapshot, t: Float) {
        val x = snap.trainerX
        val y = snap.trainerY
        val z = snap.trainerZ
        val yaw = snap.trainerYawDeg
        val ap = snap.appearance
        val isFemale = ap.gender == TrainerGender.FEMALE

        val swing = when (snap.trainerAction) {
            TrainerActionState.RUN -> sin(t * 16f) * 44f
            TrainerActionState.WALK -> sin(t * 9f) * 24f
            TrainerActionState.SNEAK -> sin(t * 6f) * 14f
            TrainerActionState.SWIM -> sin(t * 8f) * 32f
            TrainerActionState.CLIMB -> sin(t * 10f) * 28f
            TrainerActionState.JUMP -> 28f
            TrainerActionState.THROW -> -55f
            else -> 0f
        }
        val bob = when (snap.trainerAction) {
            TrainerActionState.RUN -> abs(sin(t * 16f)) * 0.16f
            TrainerActionState.WALK -> abs(sin(t * 9f)) * 0.08f
            TrainerActionState.SNEAK -> -0.22f + abs(sin(t * 6f)) * 0.04f
            TrainerActionState.SWIM -> -0.52f + sin(t * 4f) * 0.08f
            else -> sin(t * 2.2f) * 0.03f
        }
        val tiltX = when (snap.trainerAction) {
            TrainerActionState.SWIM -> 62f
            TrainerActionState.CLIMB -> 18f
            TrainerActionState.RUN -> 14f
            TrainerActionState.SNEAK -> 20f
            TrainerActionState.THROW -> 12f
            else -> 0f
        }

        val hair = snap.hairColor
        val outfit = snap.outfitColor
        val cap = snap.capColor
        val skin = GameCatalog.skinTones.getOrElse(ap.skinToneIdx) { GameCatalog.skinTones[1] }
        val eyes = GameCatalog.eyeColors.getOrElse(ap.eyeColorIdx) { GameCatalog.eyeColors[0] }
        val shoulderW = if (isFemale) 0.48f else 0.58f
        val armOff = if (isFemale) 0.34f else 0.39f

        fun part(ox: Float, oy: Float, oz: Float, sx: Float, sy: Float, sz: Float, rotX: Float, r: Float, g: Float, b: Float) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, y + bob + 0.9f, z)
            Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, tiltX, 1f, 0f, 0f)
            Matrix.translateM(modelMatrix, 0, ox, oy, oz)
            if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            uploadModel(r, g, b, 1f)
            drawArrayMesh(boxPos, boxNorm, boxColWhite, boxVertCount)
        }

        // Legs (with skirt/tunic flair for Girl + UNITE Coat style)
        part(-0.17f, -0.46f, 0f, 0.21f, 0.62f, 0.23f, swing, 0.16f, 0.20f, 0.34f)
        part(0.17f, -0.46f, 0f, 0.21f, 0.62f, 0.23f, -swing, 0.16f, 0.20f, 0.34f)
        if (isFemale || ap.outfitStyleIdx == 3) {
            part(0f, -0.22f, 0f, 0.58f, 0.26f, 0.40f, 0f, outfit.red * 0.85f, outfit.green * 0.85f, outfit.blue * 0.85f)
        }
        // Boots
        part(-0.17f, -0.78f, 0.06f, 0.23f, 0.18f, 0.33f, swing * 0.4f, 0.24f, 0.16f, 0.12f)
        part(0.17f, -0.78f, 0.06f, 0.23f, 0.18f, 0.33f, -swing * 0.4f, 0.24f, 0.16f, 0.12f)
        // Torso jacket / UNITE Hoodie / Ace Vest / Coat
        part(0f, 0.14f, 0f, shoulderW, 0.70f, 0.34f, 0f, outfit.red, outfit.green, outfit.blue)
        // Outfit accent trim
        val trimR = if (ap.outfitStyleIdx == 1) 0.98f else 0.96f
        val trimG = if (ap.outfitStyleIdx == 1) 0.82f else 0.96f
        val trimB = if (ap.outfitStyleIdx == 1) 0.24f else 0.96f
        part(0f, 0.20f, 0.18f, if (ap.outfitStyleIdx == 2) 0.28f else 0.18f, 0.50f, 0.04f, 0f, trimR, trimG, trimB)
        // Explorer backpack
        part(0f, 0.18f, -0.26f, 0.42f, 0.48f, 0.22f, 0f, 0.96f, 0.74f, 0.18f)
        // Arms (Ace Vest uses skin sleeves!)
        val armCol = if (ap.outfitStyleIdx == 2) skin else outfit
        part(-armOff, 0.15f, 0f, 0.18f, 0.56f, 0.19f, -swing * 0.9f, armCol.red, armCol.green, armCol.blue)
        part(armOff, 0.15f, 0f, 0.18f, 0.56f, 0.19f, if (snap.trainerAction == TrainerActionState.THROW) -110f else swing * 0.9f, armCol.red, armCol.green, armCol.blue)
        // Hands (customized skin tone)
        part(-armOff, -0.14f, 0f, 0.17f, 0.18f, 0.17f, -swing * 0.9f, skin.red, skin.green, skin.blue)
        part(armOff, -0.14f, 0f, 0.17f, 0.18f, 0.17f, if (snap.trainerAction == TrainerActionState.THROW) -110f else swing * 0.9f, skin.red, skin.green, skin.blue)
        // Head (customized skin tone)
        part(0f, 0.74f, 0f, 0.46f, 0.46f, 0.46f, 0f, skin.red, skin.green, skin.blue)
        // Eyes on front face (+Z) using chosen Eye Color!
        part(-0.11f, 0.75f, 0.24f, 0.08f, 0.09f, 0.03f, 0f, eyes.red, eyes.green, eyes.blue)
        part(0.11f, 0.75f, 0.24f, 0.08f, 0.09f, 0.03f, 0f, eyes.red, eyes.green, eyes.blue)
        // Hair style variations: 0 Spiky, 1 Bob, 2 Ponytail, 3 Swept, 4 Flowing
        part(0f, 0.78f, -0.07f, 0.50f, 0.34f, 0.44f, 0f, hair.red, hair.green, hair.blue)
        when (ap.hairCutIdx) {
            0 -> { // Spiky
                part(-0.18f, 0.92f, 0.06f, 0.18f, 0.22f, 0.18f, 18f, hair.red, hair.green, hair.blue)
                part(0.18f, 0.92f, 0.06f, 0.18f, 0.22f, 0.18f, 18f, hair.red, hair.green, hair.blue)
            }
            1 -> { // Bob
                part(-0.26f, 0.66f, 0f, 0.12f, 0.40f, 0.34f, 0f, hair.red, hair.green, hair.blue)
                part(0.26f, 0.66f, 0f, 0.12f, 0.40f, 0.34f, 0f, hair.red, hair.green, hair.blue)
            }
            2 -> { // High Ponytail
                part(0f, 0.74f, -0.34f, 0.20f, 0.42f, 0.20f, -22f, hair.red, hair.green, hair.blue)
            }
            3 -> { // Swept bangs
                part(0.08f, 0.88f, 0.22f, 0.34f, 0.12f, 0.12f, 0f, hair.red, hair.green, hair.blue)
            }
            4 -> { // Long Flowing
                part(0f, 0.48f, -0.22f, 0.50f, 0.56f, 0.18f, 8f, hair.red, hair.green, hair.blue)
            }
        }
        // Trainer Cap + Visor
        part(0f, 1.00f, 0f, 0.50f, 0.22f, 0.50f, 0f, cap.red, cap.green, cap.blue)
        part(0f, 0.91f, 0.28f, 0.46f, 0.08f, 0.28f, 0f, cap.red * 0.82f, cap.green * 0.82f, cap.blue * 0.82f)
    }

    private fun drawUniteGoalZone(x: Float, y: Float, z: Float, radius: Float, r: Float, g: Float, b: Float, t: Float) {
        val pulse = 0.96f + 0.06f * sin(t * 3.0f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, radius * pulse, 1f, radius * pulse)
        uploadModel(r, g, b, 0.55f)
        drawArrayMesh(ringPos, ringNorm, ringColWhite, ringVertCount)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y - 0.02f, z)
        Matrix.scaleM(modelMatrix, 0, radius * 0.72f, 1f, radius * 0.72f)
        uploadModel(r, g, b, 0.26f)
        drawArrayMesh(ringPos, ringNorm, ringColWhite, ringVertCount)
    }

    private fun drawSpeedFluxPad(x: Float, y: Float, z: Float, yawDeg: Float, t: Float) {
        val pulse = 0.85f + 0.15f * sin(t * 6.5f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, 2.2f, 0.12f, 2.2f)
        uploadModel(0.16f * pulse, 0.90f * pulse, 0.98f * pulse, 0.72f)
        drawArrayMesh(discPos, discNorm, discColWhite, discVertCount)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y + 0.06f, z)
        Matrix.rotateM(modelMatrix, 0, t * 90f, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, 1.35f, 1f, 1.35f)
        uploadModel(0.98f, 0.88f, 0.26f, 0.85f)
        drawArrayMesh(ringPos, ringNorm, ringColWhite, ringVertCount)
    }

    private fun drawThrownBall3D(ball: ThrownBall3D, t: Float) {
        val p = ball.progress.coerceIn(0f, 1f)
        val arc = sin(p * 3.14159f) * 3.8f
        val bx = ball.startX + (ball.targetX - ball.startX) * p
        val by = ball.startY + (ball.targetY - ball.startY) * p + arc
        val bz = ball.startZ + (ball.targetZ - ball.startZ) * p

        // Red upper hemisphere
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, bx, by, bz)
        Matrix.rotateM(modelMatrix, 0, t * 720f, 1f, 0.5f, 0f)
        Matrix.translateM(modelMatrix, 0, 0f, 0.12f, 0f)
        Matrix.scaleM(modelMatrix, 0, 0.52f, 0.26f, 0.52f)
        uploadModel(0.96f, 0.22f, 0.22f, 1f)
        drawArrayMesh(boxPos, boxNorm, boxColWhite, boxVertCount)
        // White lower hemisphere
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, bx, by, bz)
        Matrix.rotateM(modelMatrix, 0, t * 720f, 1f, 0.5f, 0f)
        Matrix.translateM(modelMatrix, 0, 0f, -0.12f, 0f)
        Matrix.scaleM(modelMatrix, 0, 0.52f, 0.26f, 0.52f)
        uploadModel(0.98f, 0.98f, 0.98f, 1f)
        drawArrayMesh(boxPos, boxNorm, boxColWhite, boxVertCount)
        // Gold sparkle trail ring
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, bx, by, bz)
        Matrix.scaleM(modelMatrix, 0, 0.65f, 1f, 0.65f)
        uploadModel(1.0f, 0.90f, 0.30f, 0.72f)
        drawArrayMesh(ringPos, ringNorm, ringColWhite, ringVertCount)
    }

    private fun drawTreasureChest(x: Float, y: Float, z: Float, t: Float) {
        val hover = sin(t * 3.2f) * 0.12f
        placeBox(x, y + 0.55f + hover, z, 1.05f, 0.72f, 0.78f, 0.58f, 0.34f, 0.12f)
        placeBox(x, y + 0.98f + hover, z, 1.10f, 0.28f, 0.84f, 0.96f, 0.74f, 0.16f)
        // Rotating gold glow diamond
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y + 1.7f + hover, z)
        Matrix.rotateM(modelMatrix, 0, t * 75f, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, 0.35f, 0.35f, 0.35f)
        uploadModel(1.0f, 0.88f, 0.28f, 0.9f)
        drawArrayMesh(boxPos, boxNorm, boxColWhite, boxVertCount)
    }

    private fun drawVolumetricBeacon(x: Float, y: Float, z: Float, megaColor: Boolean, t: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, 1.4f + sin(t * 1.6f) * 0.18f, 16f, 1.4f + sin(t * 1.6f) * 0.18f)
        val alpha = 0.16f + 0.05f * sin(t * 2.4f)
        if (megaColor) uploadModel(0.88f, 0.40f, 0.98f, alpha)
        else uploadModel(0.28f, 0.95f, 0.82f, alpha)
        drawArrayMesh(conePos, coneNorm, coneColWhite, coneVertCount)
    }

    private fun drawGroundShadow(x: Float, y: Float, z: Float, radius: Float, alpha: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, radius, 1f, radius)
        uploadModel(0.05f, 0.07f, 0.09f, alpha)
        drawArrayMesh(discPos, discNorm, discColWhite, discVertCount)
    }

    private fun placeBox(x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        uploadModel(r, g, b, 1f)
        drawArrayMesh(boxPos, boxNorm, boxColWhite, boxVertCount)
    }

    private fun placeCone(x: Float, y: Float, z: Float, radius: Float, height: Float, swayDeg: Float, r: Float, g: Float, b: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (swayDeg != 0f) Matrix.rotateM(modelMatrix, 0, swayDeg, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, radius, height, radius)
        uploadModel(r, g, b, 1f)
        drawArrayMesh(conePos, coneNorm, coneColWhite, coneVertCount)
    }

    private fun drawHorizonArchipelago(biome: Biome, t: Float) {
        val count = 10
        val baseC = biome.canopyColor
        val em = if (biome == Biome.FIRE || biome == Biome.MEGA_ISLAND) 0.14f else 0.02f
        for (i in 0 until count) {
            val ang = (i.toFloat() / count) * 6.28318f + 0.22f
            val dist = 70f + (i % 3) * 7f
            val x = cos(ang) * dist
            val z = sin(ang) * dist
            val rad = 9.5f + (i % 4) * 3.5f
            val h = 16f + (i % 3) * 9f + (if (biome == Biome.MEGA_ISLAND) sin(t * 0.8f + i) * 1.4f else 0f)
            val yBase = if (biome == Biome.MEGA_ISLAND && i % 2 == 0) 4.0f else -2.0f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, x, yBase, z)
            Matrix.scaleM(modelMatrix, 0, rad, h, rad)
            uploadModel(baseC.red * 0.78f, baseC.green * 0.78f, baseC.blue * 0.85f, 1f, em, 0.05f)
            drawArrayMesh(conePos, coneNorm, coneColWhite, coneVertCount)
        }
    }

    private fun drawLightningBolt(baseX: Float, baseZ: Float, t: Float) {
        val segs = 5
        var cx = baseX
        var cz = baseZ
        for (s in 0 until segs) {
            val yTop = 26f - s * 4.8f
            val jitterX = sin(t * 41f + s * 2.7f) * 1.8f
            val jitterZ = cos(t * 37f + s * 3.1f) * 1.2f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, cx + jitterX * 0.5f, yTop - 2.4f, cz + jitterZ * 0.5f)
            Matrix.rotateM(modelMatrix, 0, jitterX * 12f, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, 0.34f, 5.4f, 0.34f)
            uploadModel(0.88f, 0.94f, 1.0f, 0.95f, emissive = 1.0f, spec = 1.0f)
            drawArrayMesh(boxPos, boxNorm, boxColWhite, boxVertCount)
            cx += jitterX
            cz += jitterZ
        }
    }

    private fun uploadModel(r: Float, g: Float, b: Float, a: Float, emissive: Float = 0f, spec: Float = 0.14f) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES20.glUniform3f(uTint, r, g, b)
        GLES20.glUniform1f(uAlpha, a)
        GLES20.glUniform1f(uEmissive, emissive)
        GLES20.glUniform1f(uSpecStrength, spec)
    }

    private fun drawArrayMesh(pos: FloatBuffer, norm: FloatBuffer, col: FloatBuffer, count: Int) {
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glEnableVertexAttribArray(aColor)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 0, pos)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, 0, norm)
        GLES20.glVertexAttribPointer(aColor, 3, GLES20.GL_FLOAT, false, 0, col)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, count)
        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aNormal)
        GLES20.glDisableVertexAttribArray(aColor)
    }

    private fun drawIndexedMesh(pos: FloatBuffer, norm: FloatBuffer, col: FloatBuffer, idx: ShortBuffer, count: Int) {
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glEnableVertexAttribArray(aColor)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 0, pos)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, 0, norm)
        GLES20.glVertexAttribPointer(aColor, 3, GLES20.GL_FLOAT, false, 0, col)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, count, GLES20.GL_UNSIGNED_SHORT, idx)
        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aNormal)
        GLES20.glDisableVertexAttribArray(aColor)
    }

    private fun renderParticles(snap: World3DSnapshot, dt: Float, t: Float) {
        val count = snap.quality.maxParticles.coerceAtMost(particles.size)
        val (pr, pg, pb, pa, sx, sy) = when {
            snap.underwater -> ParticleStyle(0.75f, 0.96f, 1.0f, 0.72f, 0.15f, 0.15f)
            snap.weather == Weather.RAIN || snap.weather == Weather.THUNDERSTORM -> ParticleStyle(0.70f, 0.88f, 1.0f, 0.65f, 0.05f, 0.58f)
            snap.weather == Weather.SNOW -> ParticleStyle(0.96f, 0.99f, 1.0f, 0.88f, 0.16f, 0.16f)
            snap.weather == Weather.HEAT_HAZE -> ParticleStyle(1.0f, 0.52f, 0.14f, 0.92f, 0.15f, 0.18f)
            snap.weather == Weather.STARLIGHT -> ParticleStyle(0.98f, 0.82f, 0.34f, 0.90f, 0.15f, 0.15f)
            else -> if (snap.biome == Biome.FIRE) ParticleStyle(1.0f, 0.45f, 0.12f, 0.88f, 0.14f, 0.14f)
            else ParticleStyle(0.98f, 0.96f, 0.65f, 0.48f, 0.09f, 0.09f)
        }
        val falling = !snap.underwater && (snap.weather == Weather.RAIN || snap.weather == Weather.THUNDERSTORM || snap.weather == Weather.SNOW)
        val em = if (snap.weather == Weather.HEAT_HAZE || snap.weather == Weather.STARLIGHT || snap.underwater) 0.78f else 0.15f
        for (i in 0 until count) {
            val pt = particles[i]
            if (falling) {
                pt.y -= pt.speed * dt * (if (snap.weather == Weather.SNOW) 1.8f else 7.8f)
                if (pt.y < 0f) pt.y = 18f
            } else {
                pt.y += pt.speed * dt * (if (snap.underwater || snap.weather == Weather.HEAT_HAZE) 1.15f else 0.65f)
                if (pt.y > 14f) pt.y = 1f
            }
            val wx = snap.trainerX + pt.x + sin(t + pt.seed) * 0.6f
            val wz = snap.trainerZ + pt.z + cos(t * 0.8f + pt.seed) * 0.6f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, wx, snap.trainerY + pt.y, wz)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sx)
            uploadModel(pr, pg, pb, pa, emissive = em, spec = 0.25f)
            drawArrayMesh(boxPos, boxNorm, boxColWhite, boxVertCount)
        }
    }

    private data class ParticleStyle(val r: Float, val g: Float, val b: Float, val a: Float, val sx: Float, val sy: Float)

    private fun getOrCreateSpeciesTexture(speciesId: Int): Int {
        // Upload any freshly downloaded official artwork bitmap onto the GL thread!
        remotePendingBitmaps.remove(speciesId)?.let { bmp ->
            val tex = IntArray(1)
            GLES20.glGenTextures(1, tex, 0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex[0])
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            bmp.recycle()
            speciesTextures[speciesId] = tex[0]
            return tex[0]
        }

        speciesTextures[speciesId]?.let { return it }

        val sp = GameCatalog.getSpecies(speciesId)
        if (sp.spriteRes != null) {
            val texId = GlMath.loadTextureFromDrawable(context, sp.spriteRes)
            speciesTextures[speciesId] = texId
            return texId
        }

        // Kick off async download of official PokéAPI transparent artwork PNG!
        val urlStr = sp.spriteUrl
        if (urlStr != null && !remoteFailedIds.contains(speciesId) && remoteFetchingIds.add(speciesId)) {
            artworkExecutor.execute {
                try {
                    val conn = (java.net.URL(urlStr).openConnection() as java.net.HttpURLConnection).apply {
                        connectTimeout = 5000
                        readTimeout = 6000
                    }
                    if (conn.responseCode in 200..299) {
                        conn.inputStream.use { stream ->
                            val raw = android.graphics.BitmapFactory.decodeStream(stream)
                            if (raw != null) {
                                val scaled = Bitmap.createScaledBitmap(raw, 256, 256, true)
                                if (scaled !== raw) raw.recycle()
                                remotePendingBitmaps[speciesId] = scaled
                            } else {
                                remoteFailedIds.add(speciesId)
                            }
                        }
                    } else {
                        remoteFailedIds.add(speciesId)
                    }
                    conn.disconnect()
                } catch (_: Exception) {
                    remoteFailedIds.add(speciesId)
                } finally {
                    remoteFetchingIds.remove(speciesId)
                }
            }
        }

        val fallback = createFallbackBadgeTexture(sp)
        speciesTextures[speciesId] = fallback
        return fallback
    }

    private fun createFallbackBadgeTexture(sp: PokemonSpecies): Int {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val pc = android.graphics.Color.rgb(
            (sp.primaryColor.red * 255).toInt(),
            (sp.primaryColor.green * 255).toInt(),
            (sp.primaryColor.blue * 255).toInt()
        )
        val ac = android.graphics.Color.rgb(
            (sp.accentColor.red * 255).toInt(),
            (sp.accentColor.green * 255).toInt(),
            (sp.accentColor.blue * 255).toInt()
        )
        // Clean glowing elemental Poké Ball shimmer orb while HD artwork finishes downloading
        val rOuter = 74f
        paint.color = android.graphics.Color.argb(
            64,
            android.graphics.Color.red(pc),
            android.graphics.Color.green(pc),
            android.graphics.Color.blue(pc)
        )
        canvas.drawCircle(128f, 128f, 108f, paint)
        paint.color = pc
        canvas.drawArc(128f - rOuter, 128f - rOuter, 128f + rOuter, 128f + rOuter, 180f, 180f, true, paint)
        paint.color = android.graphics.Color.rgb(245, 248, 252)
        canvas.drawArc(128f - rOuter, 128f - rOuter, 128f + rOuter, 128f + rOuter, 0f, 180f, true, paint)
        paint.color = android.graphics.Color.rgb(24, 32, 42)
        canvas.drawRect(128f - rOuter, 121f, 128f + rOuter, 135f, paint)
        canvas.drawCircle(128f, 128f, 22f, paint)
        paint.color = ac
        canvas.drawCircle(128f, 128f, 13f, paint)
        paint.color = android.graphics.Color.argb(110, 255, 255, 255)
        canvas.drawCircle(104f, 92f, 16f, paint)

        val tex = IntArray(1)
        GLES20.glGenTextures(1, tex, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        bmp.recycle()
        return tex[0]
    }

    private fun rebuildTerrain(biome: Biome, quality: GraphicsQuality) {
        terrainBiome = biome
        terrainQuality = quality
        currentProps = WorldTerrain.propsFor(biome)

        val steps = quality.meshSteps
        val span = WorldTerrain.ISLAND_RADIUS * 2.25f
        val half = span / 2f
        val cell = span / steps

        val vertCount = (steps + 1) * (steps + 1)
        val positions = FloatArray(vertCount * 3)
        val normals = FloatArray(vertCount * 3)
        val colors = FloatArray(vertCount * 3)

        var vi = 0
        for (rz in 0..steps) {
            val z = -half + rz * cell
            for (rx in 0..steps) {
                val x = -half + rx * cell
                val y = WorldTerrain.heightAt(biome, x, z)
                val eps = 0.7f
                val hx = WorldTerrain.heightAt(biome, x - eps, z) - WorldTerrain.heightAt(biome, x + eps, z)
                val hz = WorldTerrain.heightAt(biome, x, z - eps) - WorldTerrain.heightAt(biome, x, z + eps)
                val nLen = sqrt(hx * hx + 4f * eps * eps + hz * hz)
                val slope = WorldTerrain.slopeAt(biome, x, z)

                positions[vi] = x
                positions[vi + 1] = y
                positions[vi + 2] = z

                normals[vi] = hx / nLen
                normals[vi + 1] = (2f * eps) / nLen
                normals[vi + 2] = hz / nLen

                // Subtle baked Ambient Occlusion in crevices / steep cliffs
                val ao = (1f - slope * 0.16f).coerceIn(0.72f, 1.0f)
                val (r, g, b) = WorldTerrain.terrainRgb(biome, x, z, y, slope)
                colors[vi] = r * ao
                colors[vi + 1] = g * ao
                colors[vi + 2] = b * ao
                vi += 3
            }
        }

        val indices = ShortArray(steps * steps * 6)
        var ii = 0
        for (rz in 0 until steps) {
            for (rx in 0 until steps) {
                val a = (rz * (steps + 1) + rx).toShort()
                val b = (a + 1).toShort()
                val c = ((rz + 1) * (steps + 1) + rx).toShort()
                val d = (c + 1).toShort()
                indices[ii++] = a; indices[ii++] = c; indices[ii++] = b
                indices[ii++] = b; indices[ii++] = c; indices[ii++] = d
            }
        }

        terrainPosBuf = GlMath.floatBufferOf(positions)
        terrainNormBuf = GlMath.floatBufferOf(normals)
        terrainColBuf = GlMath.floatBufferOf(colors)
        terrainIdxBuf = GlMath.shortBufferOf(indices)
        terrainIdxCount = indices.size
    }

    private fun buildPrimitiveMeshes() {
        // Unit Cube (centered at origin)
        val cubeVerts = floatArrayOf(
            // Front
            -0.5f,-0.5f, 0.5f,  0.5f,-0.5f, 0.5f,  0.5f, 0.5f, 0.5f,
            -0.5f,-0.5f, 0.5f,  0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f,
            // Back
             0.5f,-0.5f,-0.5f, -0.5f,-0.5f,-0.5f, -0.5f, 0.5f,-0.5f,
             0.5f,-0.5f,-0.5f, -0.5f, 0.5f,-0.5f,  0.5f, 0.5f,-0.5f,
            // Left
            -0.5f,-0.5f,-0.5f, -0.5f,-0.5f, 0.5f, -0.5f, 0.5f, 0.5f,
            -0.5f,-0.5f,-0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f,-0.5f,
            // Right
             0.5f,-0.5f, 0.5f,  0.5f,-0.5f,-0.5f,  0.5f, 0.5f,-0.5f,
             0.5f,-0.5f, 0.5f,  0.5f, 0.5f,-0.5f,  0.5f, 0.5f, 0.5f,
            // Top
            -0.5f, 0.5f, 0.5f,  0.5f, 0.5f, 0.5f,  0.5f, 0.5f,-0.5f,
            -0.5f, 0.5f, 0.5f,  0.5f, 0.5f,-0.5f, -0.5f, 0.5f,-0.5f,
            // Bottom
            -0.5f,-0.5f,-0.5f,  0.5f,-0.5f,-0.5f,  0.5f,-0.5f, 0.5f,
            -0.5f,-0.5f,-0.5f,  0.5f,-0.5f, 0.5f, -0.5f,-0.5f, 0.5f
        )
        val cubeNorms = floatArrayOf(
            0f,0f,1f, 0f,0f,1f, 0f,0f,1f, 0f,0f,1f, 0f,0f,1f, 0f,0f,1f,
            0f,0f,-1f, 0f,0f,-1f, 0f,0f,-1f, 0f,0f,-1f, 0f,0f,-1f, 0f,0f,-1f,
            -1f,0f,0f, -1f,0f,0f, -1f,0f,0f, -1f,0f,0f, -1f,0f,0f, -1f,0f,0f,
            1f,0f,0f, 1f,0f,0f, 1f,0f,0f, 1f,0f,0f, 1f,0f,0f, 1f,0f,0f,
            0f,1f,0f, 0f,1f,0f, 0f,1f,0f, 0f,1f,0f, 0f,1f,0f, 0f,1f,0f,
            0f,-1f,0f, 0f,-1f,0f, 0f,-1f,0f, 0f,-1f,0f, 0f,-1f,0f, 0f,-1f,0f
        )
        boxPos = GlMath.floatBufferOf(cubeVerts)
        boxNorm = GlMath.floatBufferOf(cubeNorms)
        boxColWhite = GlMath.floatBufferOf(FloatArray(cubeVerts.size) { 1f })
        boxVertCount = cubeVerts.size / 3

        // Cone (10 sides, base at y=0, tip at y=1)
        val sides = 10
        val cPos = ArrayList<Float>()
        val cNorm = ArrayList<Float>()
        for (i in 0 until sides) {
            val a0 = (i.toFloat() / sides) * 6.28318f
            val a1 = ((i + 1).toFloat() / sides) * 6.28318f
            val x0 = cos(a0); val z0 = sin(a0)
            val x1 = cos(a1); val z1 = sin(a1)
            val am = (a0 + a1) * 0.5f
            val nx = cos(am) * 0.85f; val nz = sin(am) * 0.85f
            cPos.addAll(listOf(0f, 1f, 0f, x0, 0f, z0, x1, 0f, z1))
            cNorm.addAll(listOf(nx, 0.52f, nz, nx, 0.52f, nz, nx, 0.52f, nz))
        }
        conePos = GlMath.floatBufferOf(cPos.toFloatArray())
        coneNorm = GlMath.floatBufferOf(cNorm.toFloatArray())
        coneColWhite = GlMath.floatBufferOf(FloatArray(cPos.size) { 1f })
        coneVertCount = cPos.size / 3

        // Billboard Sprite Quad (feet anchored at y = 0!)
        val qPos = floatArrayOf(
            -0.5f, 0f, 0f,   0.5f, 0f, 0f,   0.5f, 1f, 0f,
            -0.5f, 0f, 0f,   0.5f, 1f, 0f,  -0.5f, 1f, 0f
        )
        val qUv = floatArrayOf(
            0f, 1f,  1f, 1f,  1f, 0f,
            0f, 1f,  1f, 0f,  0f, 0f
        )
        quadPos = GlMath.floatBufferOf(qPos)
        quadUv = GlMath.floatBufferOf(qUv)

        // Flat shadow disc
        val dPos = ArrayList<Float>()
        val dNorm = ArrayList<Float>()
        val dSides = 16
        for (i in 0 until dSides) {
            val a0 = (i.toFloat() / dSides) * 6.28318f
            val a1 = ((i + 1).toFloat() / dSides) * 6.28318f
            dPos.addAll(listOf(0f, 0f, 0f, cos(a0), 0f, sin(a0), cos(a1), 0f, sin(a1)))
            dNorm.addAll(listOf(0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f))
        }
        discPos = GlMath.floatBufferOf(dPos.toFloatArray())
        discNorm = GlMath.floatBufferOf(dNorm.toFloatArray())
        discColWhite = GlMath.floatBufferOf(FloatArray(dPos.size) { 1f })
        discVertCount = dPos.size / 3

        // Flat Ring
        val rPos = ArrayList<Float>()
        val rNorm = ArrayList<Float>()
        val rSides = 24
        val innerR = 0.86f
        for (i in 0 until rSides) {
            val a0 = (i.toFloat() / rSides) * 6.28318f
            val a1 = ((i + 1).toFloat() / rSides) * 6.28318f
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            rPos.addAll(listOf(c0 * innerR, 0f, s0 * innerR, c0, 0f, s0, c1, 0f, s1))
            rPos.addAll(listOf(c0 * innerR, 0f, s0 * innerR, c1, 0f, s1, c1 * innerR, 0f, s1 * innerR))
            repeat(6) { rNorm.addAll(listOf(0f, 1f, 0f)) }
        }
        ringPos = GlMath.floatBufferOf(rPos.toFloatArray())
        ringNorm = GlMath.floatBufferOf(rNorm.toFloatArray())
        ringColWhite = GlMath.floatBufferOf(FloatArray(rPos.size) { 1f })
        ringVertCount = rPos.size / 3

        // Ocean Plane
        val s = 135f
        val wPos = floatArrayOf(
            -s, 0f, -s,  -s, 0f, s,  s, 0f, s,
            -s, 0f, -s,   s, 0f, s,  s, 0f, -s
        )
        val wNorm = floatArrayOf(
            0f, 1f, 0f,  0f, 1f, 0f,  0f, 1f, 0f,
            0f, 1f, 0f,  0f, 1f, 0f,  0f, 1f, 0f
        )
        waterPos = GlMath.floatBufferOf(wPos)
        waterNorm = GlMath.floatBufferOf(wNorm)
        waterCol = GlMath.floatBufferOf(FloatArray(wPos.size) { 1f })
        waterVertCount = 6
    }

    private fun initParticles() {
        particles.clear()
        for (i in 0 until 135) {
            val rx = ((i * 37) % 44 - 22).toFloat()
            val ry = ((i * 19) % 18).toFloat()
            val rz = ((i * 53) % 44 - 22).toFloat()
            particles.add(Particle(rx, ry, rz, 0.8f + (i % 5) * 0.25f, i * 0.7f))
        }
    }

    private fun sqDist(ax: Float, az: Float, bx: Float, bz: Float): Float {
        val dx = ax - bx
        val dz = az - bz
        return dx * dx + dz * dz
    }

    companion object {
        private const val LIT_VERT_SHADER = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec3 vWorldPos;
            varying float vDist;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                gl_Position = uMvp * vec4(aPos, 1.0);
                vNormal = normalize((uModel * vec4(aNormal, 0.0)).xyz);
                vColor = aColor;
                vWorldPos = worldPos.xyz;
                vDist = length(gl_Position.xyz);
            }
        """

        private const val LIT_FRAG_SHADER = """
            precision mediump float;
            uniform vec3 uLightDir;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uAmbient;
            uniform vec3 uTint;
            uniform float uAlpha;
            uniform float uEmissive;
            uniform float uSpecStrength;
            uniform vec3 uViewPos;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec3 vWorldPos;
            varying float vDist;
            void main() {
                vec3 N = normalize(vNormal);
                vec3 L = normalize(uLightDir);
                vec3 V = normalize(uViewPos - vWorldPos);
                vec3 H = normalize(L + V);
                float ndl = max(dot(N, L), 0.0);
                float hemi = 0.5 + 0.5 * N.y;
                float spec = pow(max(dot(N, H), 0.0), 22.0) * uSpecStrength;
                vec3 baseCol = vColor * uTint;
                vec3 lit = baseCol * (uAmbient + hemi * 0.22 + ndl * 0.66) + vec3(spec) + baseCol * uEmissive;
                float fog = clamp(1.0 - exp(-vDist * uFogDensity), 0.0, 0.88);
                vec3 outCol = mix(lit, uFogColor, fog);
                gl_FragColor = vec4(outCol, uAlpha);
            }
        """

        private const val SPRITE_VERT_SHADER = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            attribute vec2 aUv;
            varying vec2 vUv;
            void main() {
                gl_Position = uMvp * vec4(aPos, 1.0);
                vUv = aUv;
            }
        """

        private const val SPRITE_FRAG_SHADER = """
            precision mediump float;
            uniform sampler2D uTex;
            uniform vec3 uTint;
            uniform float uAlpha;
            uniform float uShinyShift;
            varying vec2 vUv;
            void main() {
                vec4 tex = texture2D(uTex, vUv);
                if (tex.a < 0.08) discard;
                vec3 col = tex.rgb;
                if (uShinyShift > 0.5) {
                    col = vec3(col.r * 1.08 + col.g * 0.12, col.g * 0.98 + col.r * 0.08, col.b * 0.86);
                    col = mix(col, vec3(1.0, 0.92, 0.55), 0.12);
                }
                gl_FragColor = vec4(col * uTint, tex.a * uAlpha);
            }
        """
    }
}

package com.example.graphics.gl

import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * TextureView-backed OpenGL ES 2.0 host for the 3D world.
 *
 * Unlike SurfaceView/GLSurfaceView, TextureView composites inside the normal View/Compose
 * layer hierarchy and synchronizes SurfaceTexture buffer dimensions directly on layout changes,
 * avoiding BLASTBufferQueue buffer-size rejection errors under edge-to-edge WindowInsets.
 */
@Composable
fun ForestGlSurface(
    snapshot: World3DSnapshot,
    onOrbitCamera: (deltaYawDeg: Float, deltaPitchDeg: Float) -> Unit,
    onZoomCamera: (deltaDist: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnOrbit by rememberUpdatedState(onOrbitCamera)
    val currentOnZoom by rememberUpdatedState(onZoomCamera)

    val renderer = remember { ForestGlRenderer(context.applicationContext) }
    renderer.snapshot = snapshot

    val glTextureView = remember {
        ForestGlTextureView(
            context = context,
            renderer = renderer,
            onOrbit = { dx, dy -> currentOnOrbit(dx, dy) },
            onZoom = { dz -> currentOnZoom(dz) }
        )
    }

    DisposableEffect(lifecycleOwner, glTextureView, renderer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glTextureView.setPaused(false)
                Lifecycle.Event.ON_PAUSE -> glTextureView.setPaused(true)
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glTextureView.release()
            renderer.shutdown()
        }
    }

    AndroidView(
        factory = { glTextureView },
        update = {
            renderer.snapshot = snapshot
        },
        modifier = modifier
    )
}

private class ForestGlTextureView(
    context: android.content.Context,
    private val renderer: ForestGlRenderer,
    private val onOrbit: (Float, Float) -> Unit,
    private val onZoom: (Float) -> Unit
) : TextureView(context), TextureView.SurfaceTextureListener {

    private var lastX = 0f
    private var lastY = 0f
    private var dragging = false
    private var renderThread: EglRenderThread? = null
    private var paused = false

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                onZoom((1f - detector.scaleFactor) * 6.5f)
                return true
            }
        }
    )

    init {
        isOpaque = true
        surfaceTextureListener = this
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
        renderThread?.setPaused(isPaused)
    }

    fun release() {
        val thread = renderThread
        renderThread = null
        thread?.requestExitAndWait()
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        release()
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        surface.setDefaultBufferSize(safeW, safeH)
        renderThread = EglRenderThread(surface, safeW, safeH, renderer).also {
            it.setPaused(paused)
            it.start()
        }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        surface.setDefaultBufferSize(safeW, safeH)
        renderThread?.updateSize(safeW, safeH)
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        release()
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
        // Frame already consumed by compositor.
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                lastY = event.y
                dragging = true
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (dragging && !scaleDetector.isInProgress && event.pointerCount == 1) {
                    val dx = event.x - lastX
                    val dy = event.y - lastY
                    lastX = event.x
                    lastY = event.y
                    onOrbit(-dx * 0.28f, dy * 0.20f)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                dragging = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_SCROLL) {
            val vScroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
            onZoom(-vScroll * 1.4f)
            return true
        }
        return super.onGenericMotionEvent(event)
    }
}

private class EglRenderThread(
    private val surfaceTexture: SurfaceTexture,
    initialWidth: Int,
    initialHeight: Int,
    private val renderer: ForestGlRenderer
) : Thread("PokeRealmGL") {

    private val lock = Object()
    private var shouldExit = false
    private var isPaused = false
    private var sizeChanged = true
    private var pendingWidth = initialWidth
    private var pendingHeight = initialHeight

    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE

    fun setPaused(paused: Boolean) {
        synchronized(lock) {
            isPaused = paused
            lock.notifyAll()
        }
    }

    fun updateSize(width: Int, height: Int) {
        synchronized(lock) {
            if (width != pendingWidth || height != pendingHeight) {
                pendingWidth = width
                pendingHeight = height
                sizeChanged = true
                lock.notifyAll()
            }
        }
    }

    fun requestExitAndWait() {
        synchronized(lock) {
            shouldExit = true
            lock.notifyAll()
        }
        try {
            join(1000L)
        } catch (_: InterruptedException) {
            currentThread().interrupt()
        }
    }

    override fun run() {
        if (!initEgl()) {
            releaseEgl()
            return
        }
        try {
            renderer.onSurfaceCreated(null, null)
            while (true) {
                var w = 0
                var h = 0
                var applyResize = false
                synchronized(lock) {
                    while (isPaused && !shouldExit) {
                        try {
                            lock.wait()
                        } catch (_: InterruptedException) {
                            shouldExit = true
                        }
                    }
                    if (shouldExit) return
                    if (sizeChanged) {
                        w = pendingWidth
                        h = pendingHeight
                        sizeChanged = false
                        applyResize = true
                    }
                }

                val frameStartNs = System.nanoTime()
                if (applyResize && w > 0 && h > 0) {
                    renderer.onSurfaceChanged(null, w, h)
                }

                renderer.onDrawFrame(null)
                if (!EGL14.eglSwapBuffers(eglDisplay, eglSurface)) {
                    val err = EGL14.eglGetError()
                    if (err == EGL14.EGL_BAD_SURFACE || err == EGL14.EGL_CONTEXT_LOST) {
                        return
                    }
                }

                val elapsedMs = (System.nanoTime() - frameStartNs) / 1_000_000L
                if (elapsedMs < 14L) {
                    try {
                        sleep(14L - elapsedMs)
                    } catch (_: InterruptedException) {
                        return
                    }
                }
            }
        } finally {
            releaseEgl()
        }
    }

    private fun initEgl(): Boolean {
        eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (eglDisplay == EGL14.EGL_NO_DISPLAY) return false

        val version = IntArray(2)
        if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) return false

        val config = chooseConfig(withAlpha = true) ?: chooseConfig(withAlpha = false) ?: return false

        val ctxAttribs = intArrayOf(
            EGL14.EGL_CONTEXT_CLIENT_VERSION, 2,
            EGL14.EGL_NONE
        )
        eglContext = EGL14.eglCreateContext(eglDisplay, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
        if (eglContext == null || eglContext == EGL14.EGL_NO_CONTEXT) return false

        val surfAttribs = intArrayOf(EGL14.EGL_NONE)
        eglSurface = try {
            EGL14.eglCreateWindowSurface(eglDisplay, config, surfaceTexture, surfAttribs, 0)
        } catch (_: IllegalArgumentException) {
            return false
        }
        if (eglSurface == null || eglSurface == EGL14.EGL_NO_SURFACE) return false

        if (!EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) return false
        EGL14.eglSwapInterval(eglDisplay, 1)
        return true
    }

    private fun chooseConfig(withAlpha: Boolean): EGLConfig? {
        val attribs = if (withAlpha) {
            intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_DEPTH_SIZE, 16,
                EGL14.EGL_NONE
            )
        } else {
            intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_DEPTH_SIZE, 16,
                EGL14.EGL_NONE
            )
        }
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        val ok = EGL14.eglChooseConfig(eglDisplay, attribs, 0, configs, 0, configs.size, numConfigs, 0)
        return if (ok && numConfigs[0] > 0) configs[0] else null
    }

    private fun releaseEgl() {
        if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
            EGL14.eglMakeCurrent(
                eglDisplay,
                EGL14.EGL_NO_SURFACE,
                EGL14.EGL_NO_SURFACE,
                EGL14.EGL_NO_CONTEXT
            )
            if (eglSurface != EGL14.EGL_NO_SURFACE) {
                EGL14.eglDestroySurface(eglDisplay, eglSurface)
                eglSurface = EGL14.EGL_NO_SURFACE
            }
            if (eglContext != EGL14.EGL_NO_CONTEXT) {
                EGL14.eglDestroyContext(eglDisplay, eglContext)
                eglContext = EGL14.EGL_NO_CONTEXT
            }
            EGL14.eglTerminate(eglDisplay)
            eglDisplay = EGL14.EGL_NO_DISPLAY
        }
    }
}

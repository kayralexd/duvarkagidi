package com.duvarkagidi.canli

import android.content.SharedPreferences
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.duvarkagidi.canli.scene.SceneRenderer
import com.duvarkagidi.canli.scene.SceneState
import com.duvarkagidi.canli.settings.TestSettings

/**
 * Canlı duvar kâğıdı servisi. Çizim döngüsünü yönetir:
 * yalnızca ekran görünürken ve en fazla 30 FPS ile çizer.
 */
class SceneWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = SceneEngine()

    inner class SceneEngine : Engine() {
        private val state = SceneState()
        private val renderer = SceneRenderer(state)
        private val prefs = TestSettings.prefs(this@SceneWallpaperService)
        // Test ekranındaki değişiklikleri anında uygula (güçlü referans gerekli)
        private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { p, _ ->
            TestSettings.applyTo(p, state)
        }
        private val thread = HandlerThread("SceneRender").apply { start() }
        private val handler = Handler(thread.looper)
        private var visible = false
        private var surfaceReady = false

        private val frameRunnable = object : Runnable {
            override fun run() {
                val start = SystemClock.uptimeMillis()
                drawFrame()
                if (visible && surfaceReady) {
                    val elapsed = SystemClock.uptimeMillis() - start
                    handler.postDelayed(this, (FRAME_MS - elapsed).coerceAtLeast(1L))
                }
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            TestSettings.applyTo(prefs, state)
            prefs.registerOnSharedPreferenceChangeListener(prefsListener)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) startLoop() else stopLoop()
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            surfaceReady = true
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            handler.post { renderer.setSize(width, height) }
            startLoop()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            surfaceReady = false
            stopLoop()
        }

        override fun onDestroy() {
            prefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
            stopLoop()
            thread.quitSafely()
        }

        private fun startLoop() {
            handler.removeCallbacks(frameRunnable)
            if (visible && surfaceReady) handler.post(frameRunnable)
        }

        private fun stopLoop() {
            handler.removeCallbacks(frameRunnable)
        }

        private fun drawFrame() {
            if (!surfaceReady) return
            val holder = surfaceHolder
            val canvas = try {
                holder.lockHardwareCanvas()
            } catch (e: Exception) {
                null
            } ?: return
            try {
                renderer.draw(canvas, SystemClock.uptimeMillis())
            } finally {
                try {
                    holder.unlockCanvasAndPost(canvas)
                } catch (_: Exception) {
                }
            }
        }
    }

    companion object {
        private const val FRAME_MS = 1000L / 30L
    }
}

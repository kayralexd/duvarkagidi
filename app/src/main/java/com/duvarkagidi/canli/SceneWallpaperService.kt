package com.duvarkagidi.canli

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.os.PowerManager
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.duvarkagidi.canli.scene.SceneRenderer
import com.duvarkagidi.canli.scene.SceneState
import com.duvarkagidi.canli.settings.AppSettings
import com.duvarkagidi.canli.settings.SceneConfig
import com.duvarkagidi.canli.settings.TestSettings
import com.duvarkagidi.canli.settings.WeatherUpdater

/**
 * Canlı duvar kâğıdı servisi. Çizim döngüsünü yönetir:
 * yalnızca ekran görünürken çizer; kare hızı ayardan gelir (30/20/12),
 * pil tasarrufu modunda en fazla 12 kare/sn'ye iner.
 * Hareketsiz katmanlar BitmapCache ile saklanır, her karede yeniden çizilmez.
 */
class SceneWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = SceneEngine()

    inner class SceneEngine : Engine() {
        private val state = SceneState()
        private val renderer = SceneRenderer(state)
        private val lowRam = getSystemService(ActivityManager::class.java)?.isLowRamDevice == true
        private val appPrefs = AppSettings.prefs(this@SceneWallpaperService)
        private val testPrefs = TestSettings.prefs(this@SceneWallpaperService)
        // Şehir, hava verisi ya da test ayarı değişince anında uygula (güçlü referans gerekli)
        private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            SceneConfig.apply(appPrefs, testPrefs, state)
            updateFrameTime()
        }
        private val power = getSystemService(PowerManager::class.java)
        private val powerReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) = updateFrameTime()
        }
        @Volatile private var frameMs = 1000L / 30L

        private fun updateFrameTime() {
            var fps = AppSettings.fps(appPrefs).coerceIn(5, 30)
            if (power?.isPowerSaveMode == true) fps = fps.coerceAtMost(POWER_SAVE_FPS)
            frameMs = 1000L / fps
        }
        // Görünürken dakikada bir: hava verisi eskidiyse yenile
        private val weatherCheck = object : Runnable {
            override fun run() {
                WeatherUpdater.refreshIfNeeded(this@SceneWallpaperService)
                handler.postDelayed(this, 60_000L)
            }
        }
        private val thread = HandlerThread("SceneRender").apply { start() }
        private val handler = Handler(thread.looper)
        @Volatile private var visible = false
        @Volatile private var surfaceReady = false
        // Uzun süre görünmezken saklanan resimlerin belleğini geri ver
        private val freeCaches = Runnable {
            renderer.backCache?.invalidate(); renderer.frontCache?.invalidate(); renderer.reflectionCache?.invalidate()
        }

        private val frameRunnable = object : Runnable {
            override fun run() {
                val start = SystemClock.uptimeMillis()
                drawFrame()
                if (visible && surfaceReady) {
                    val elapsed = SystemClock.uptimeMillis() - start
                    handler.postDelayed(this, (frameMs - elapsed).coerceAtLeast(1L))
                }
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            SceneConfig.apply(appPrefs, testPrefs, state)
            appPrefs.registerOnSharedPreferenceChangeListener(prefsListener)
            testPrefs.registerOnSharedPreferenceChangeListener(prefsListener)
            updateFrameTime()
            if (!lowRam) {
                renderer.backCache = BitmapCache()
                renderer.frontCache = BitmapCache()
                renderer.reflectionCache = BitmapCache(smooth = true)
            }
            registerReceiver(powerReceiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            handler.removeCallbacks(weatherCheck)
            handler.removeCallbacks(freeCaches)
            if (!visible) handler.postDelayed(freeCaches, FREE_AFTER_MS)
            if (visible) {
                handler.post(weatherCheck)
                startLoop()
            } else {
                stopLoop()
            }
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            surfaceReady = true
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            // Navigation bar yüksekliğini state'e aktar (duvar kâğıdı tam ekran çizilir)
            val navBarH = try {
                val resId = resources.getIdentifier("navigation_bar_height", "dimen", "android")
                if (resId > 0) resources.getDimensionPixelSize(resId) else 0
            } catch (_: Exception) { 0 }
            state.navBarHeightPx = navBarH
            state.dedicationTextSizePx = 15f * resources.displayMetrics.density
            handler.post { renderer.setSize(width, height) }
            startLoop()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            surfaceReady = false
            stopLoop()
        }

        override fun onDestroy() {
            appPrefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
            testPrefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
            try { unregisterReceiver(powerReceiver) } catch (_: Exception) {}
            handler.removeCallbacks(weatherCheck)
            handler.removeCallbacks(freeCaches)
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
        private const val POWER_SAVE_FPS = 12
        private const val FREE_AFTER_MS = 120_000L
    }
}

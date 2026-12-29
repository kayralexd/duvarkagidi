package com.duvarkagidi.canli

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.SceneRenderer

/**
 * Hareketsiz katmanları (binalar, dağlar, sudaki yansıma) bir kez resme çizip saklar;
 * sonraki karelerde yüzlerce şekil yerine tek resim basılır. Pil kullanımını azaltır.
 *
 * Işık ya da hava değişirken katman doğrudan çizilir; görünüm [SETTLE_MS] boyunca
 * sabit kalınca yeniden saklanır. Böylece geçişler akıcı kalır.
 *
 * @param smooth yarım piksel kayan katmanlar (yansıma) için yumuşatma
 */
class BitmapCache(smooth: Boolean = false) : SceneRenderer.BackCache {
    private var bitmap: Bitmap? = null
    private var bakedKey: String? = null
    private var pendingKey: String? = null
    private var pendingSince = 0L
    private var failed = false
    private val paint = if (smooth) Paint(Paint.FILTER_BITMAP_FLAG) else null

    override fun draw(ctx: SceneContext, w: Int, h: Int, key: String, drawFn: () -> Unit) {
        val ready = bitmap
        if (ready != null && key == bakedKey && ready.width == w && ready.height == h) {
            ctx.canvas.drawBitmap(ready, 0f, 0f, paint)
            return
        }
        if (key != pendingKey) { pendingKey = key; pendingSince = ctx.nowMs }
        if (failed || w <= 0 || h <= 0 || ctx.nowMs - pendingSince < SETTLE_MS) { drawFn(); return }

        val target = if (ready != null && ready.width == w && ready.height == h) ready else {
            bitmap = null; bakedKey = null
            try {
                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { it.density = Bitmap.DENSITY_NONE }
            } catch (_: OutOfMemoryError) {
                failed = true   // bellek yetmiyorsa eskisi gibi doğrudan çiz
                drawFn(); return
            }
        }
        target.eraseColor(Color.TRANSPARENT)
        val real = ctx.canvas
        ctx.canvas = Canvas(target)
        try { drawFn() } finally { ctx.canvas = real }
        bitmap = target; bakedKey = key
        real.drawBitmap(target, 0f, 0f, paint)
    }

    override fun invalidate() { bitmap = null; bakedKey = null; pendingKey = null }

    private companion object { const val SETTLE_MS = 1000L }
}

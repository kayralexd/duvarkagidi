package com.duvarkagidi.canli.scene

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import kotlin.math.sin

/**
 * Bir karenin çizim bilgileri. Renderer her karede alanları günceller;
 * sahneler buradan okur. Nesne oluşturulmaz.
 */
class SceneContext(val pal: SkyPalette, val blend: WeatherBlend) {
    lateinit var canvas: Canvas
    var t = 0f            // animasyon saati (sn)
    var dt = 0f           // kare süresi (sn)
    var sunAlt = 0f       // güneş yüksekliği (derece)
    /** Akşam ışıkları 0..1 (pencereler, aydınlatmalar) */
    var nightLit = 0f
    var frost = 0f
    var frostColor = 0
    var sway = 0f         // ağaç sallanma genliği
    var lean = 0f         // rüzgâra eğilme
    var nowMs = 0L
    /** Şehrin yerel saati, gece yarısından beri dakika (Big Ben için) */
    var localMinutes = 0f

    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    /** Renderer'ın frontCache referansı; TropicalScene gibi sahneler bunu kullanabilir. */
    var frontCache: SceneRenderer.BackCache? = null
    /** Renderer'ın backCache anahtarı; frontCache anahtarını türetmek için kullanılır. */
    var cacheKey: String = ""

    /** Renderer'ın sis katmanını çizen fonksiyonu (katman 0, 1, 2). */
    var fogDrawer: ((Int) -> Unit)? = null
    fun fog(layer: Int) { fogDrawer?.invoke(layer) }

    /** Bir alanın üstüne kırağı/kar örtüsü ve sırt çizgisi. */
    fun drawFrostOver(area: Path, ridge: Path?, strength: Float, ridgeWidth: Float) {
        if (frost <= 0f) return
        fill.color = withAlpha(frostColor, frost * 0.28f * strength)
        canvas.drawPath(area, fill)
        if (ridge != null) {
            stroke.color = withAlpha(frostColor, frost * 0.65f * strength)
            stroke.strokeWidth = ridgeWidth
            canvas.drawPath(ridge, stroke)
        }
    }

    /**
     * Sallanan bir bitki çizmeye başla: tabanı sabit, tepesi rüzgârla salınır.
     * Birim şekiller (yükseklik 1, taban y=0) çizildikten sonra canvas.restore() çağrılmalı.
     */
    fun beginSway(x: Float, base: Float, scale: Float, seed: Float, swayAmt: Float, leanAmt: Float) {
        canvas.save()
        canvas.translate(x, base)
        canvas.scale(scale, scale)
        val k = sin(t * (1.0f + (seed * 7f % 5f) * 0.08f) + seed) * swayAmt + leanAmt
        canvas.skew(-k, 0f)
    }
}

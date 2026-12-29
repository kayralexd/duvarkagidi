package com.duvarkagidi.canli.scene

import com.duvarkagidi.canli.scene.effects.Surprise
import java.util.Random

/**
 * Bir sahnenin kendine özgü kısmı: kıyılar, binalar, ağaçlar ve sudaki yansımaları.
 * Gökyüzü, güneş/ay, bulutlar, su yüzeyi, sis ve yağış tüm sahnelerde ortaktır
 * ve SceneRenderer tarafından çizilir.
 *
 * Çizim sırası: [gökyüzü] → drawBack → [su] → drawReflection (şeritler halinde)
 *   → drawOnWater → drawFront → [yağış].
 */
abstract class Scenery {
    var width = 1f; protected set
    var height = 1f; protected set
    var minDim = 1f; protected set
    var portrait = true; protected set

    /** Suyun üst kenarı (ufuk) */
    var horizonY = 0f; protected set
    /** Suyun alt kenarı (ön plan bunun üstünü örter) */
    var waterBottom = 0f; protected set
    /** Güneşin çıkabileceği en üst nokta */
    var skyTopY = 0f; protected set
    /** Güneş ufuktayken (yükseklik 0) y */
    var sunBaseY = 0f; protected set
    /** En yüksek dağ/bina; yıldızlar ve bulutlar bunun üstünde */
    var mountainTopY = 0f; protected set

    /** Su yüzeyi çizilsin mi (Kapadokya gibi karasal sahnelerde false) */
    open val hasWater: Boolean = true

    /**
     * drawBack() kare başına animasyon (ctx.t, sway, hareketli öğe) kullanmıyorsa true.
     * SceneRenderer, sis sıfırken bu katmanı önbelleğe alır.
     */
    open val hasStaticBack: Boolean = false

    /**
     * true → drawBack() çağrılmaz; SceneRenderer drawBackStatic1'i önbelleğe alır,
     * ardından her karede drawBackMoving1'i üstüne çizer.
     */
    open val splitBack: Boolean = false
    open fun drawBackStatic1(c: SceneContext) {}
    open fun drawBackMoving1(c: SceneContext) {}

    /** Su rengi çarpanı (ör. Boğaz için daha mavi-yeşil) */
    open val waterTint: Int = 0xFFFFFFFF.toInt()

    /** Sahnenin ara sıra çıkan sürprizleri (varsa) */
    open val surprise: Surprise? = null

    var starCount = 0; private set
    val starX = FloatArray(MAX_STARS)
    val starY = FloatArray(MAX_STARS)
    val starR = FloatArray(MAX_STARS)
    val starB = FloatArray(MAX_STARS)
    val starPhase = FloatArray(MAX_STARS)
    val starSpeed = FloatArray(MAX_STARS)

    fun build(w: Int, h: Int) {
        width = w.coerceAtLeast(1).toFloat()
        height = h.coerceAtLeast(1).toFloat()
        minDim = kotlin.math.min(width, height)
        portrait = height >= width
        buildScene()
        placeStars()
    }

    /** Geometriyi kur (boyut değişince bir kez). */
    protected abstract fun buildScene()

    /** Hareketli öğeleri ilerlet (vapur, martılar...). */
    open fun update(c: SceneContext) {}

    /** Suyun arkasında kalanlar: dağlar, karşı kıyı, köprü.
     *  splitBack=true sahneler bu metodu override etmez; default drawBackStatic1+Moving1 çağırır. */
    open fun drawBack(c: SceneContext) { drawBackStatic1(c); drawBackMoving1(c) }

    /** Sudaki yansımalar. Ayna çevirmesini sahne kendisi yapar (kendi su çizgisine göre). */
    open fun drawReflection(c: SceneContext) { drawReflectionStatic(c); drawReflectionMoving(c) }

    /** true → yansımanın hareketsiz kısmı önbelleğe alınabilir (aşağıdaki iki metot kullanılır). */
    open val splitReflection: Boolean = false
    open fun drawReflectionStatic(c: SceneContext) {}
    open fun drawReflectionMoving(c: SceneContext) {}

    /** Suyun üstünde duranlar (ada, tekne). */
    open fun drawOnWater(c: SceneContext) {}

    /** Suyun önünde kalanlar: kıyı, ağaçlar, binalar. */
    abstract fun drawFront(c: SceneContext)

    private fun placeStars() {
        val rnd = Random(20261209L)
        starCount = (if (portrait) 140 else 170).coerceAtMost(MAX_STARS)
        val maxY = mountainTopY
        for (i in 0 until starCount) {
            starX[i] = rnd.nextFloat() * width
            val v = rnd.nextFloat()
            starY[i] = v * v * maxY         // yukarıda daha sık
            starR[i] = minDim * (0.0012f + rnd.nextFloat() * rnd.nextFloat() * 0.0028f)
            starB[i] = 0.35f + rnd.nextFloat() * 0.65f
            starPhase[i] = rnd.nextFloat() * 6.283f
            starSpeed[i] = 0.8f + rnd.nextFloat() * 2.6f
        }
    }

    companion object {
        const val MAX_STARS = 220
        fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
    }
}

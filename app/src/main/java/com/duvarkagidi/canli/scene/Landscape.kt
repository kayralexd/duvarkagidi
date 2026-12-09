package com.duvarkagidi.canli.scene

import android.graphics.Path
import android.graphics.RectF
import java.util.Random
import kotlin.math.min

/**
 * Manzaranın geometrisi. Ekran boyutu değiştiğinde (ör. tablet yan çevrilince)
 * bir kez kurulur; çizim sırasında yalnızca okunur.
 *
 * Yerleşim kuralları:
 *  - Güneş ve ay ekranın üst yarısında dolaşır.
 *  - Göl, ev ve dağlar orta bantta durur: üstteki saatten ve alttaki
 *    ikon çubuğundan uzak kalır.
 */
class Landscape {
    var width = 1f; private set
    var height = 1f; private set
    var minDim = 1f; private set
    var portrait = true; private set

    // Yatay çizgiler
    var horizonY = 0f; private set      // gölün üst kenarı (ufuk)
    var lakeBottom = 0f; private set
    var skyTopY = 0f; private set       // güneşin çıkabileceği en üst nokta
    var sunBaseY = 0f; private set      // güneş ufukta (yükseklik 0) iken y
    var mountainTopY = 0f; private set  // en yüksek dağ zirvesi (yıldız sınırı)

    // Katmanlar
    val farMountains = Path()
    val midMountains = Path()
    val hills = Path()
    val hillRidge = Path()
    val ground = Path()
    val groundRidge = Path()
    val frontGround = Path()

    // Ağaçlar: birim çam (yükseklik 1, taban y=0) ve konumları
    val pineCrown = Path()
    val pineTrunk = Path()
    val pineFrost = Path()
    var treeCount = 0; private set
    val treeX = FloatArray(MAX_TREES)
    val treeBase = FloatArray(MAX_TREES)
    val treeH = FloatArray(MAX_TREES)
    /** 0 = tepe üstünde uzak, 1 = kıyıda, 2 = ön planda büyük */
    val treeLayer = IntArray(MAX_TREES)

    // Ev
    var houseX = 0f; private set
    var houseBase = 0f; private set
    var houseSize = 0f; private set
    val houseBody = RectF()
    val houseRoof = Path()
    val houseChimney = RectF()
    val houseDoor = RectF()
    val houseWindow = RectF()

    // Yıldızlar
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
        minDim = min(width, height)
        portrait = height >= width
        val rnd = Random(20261209L)

        // Dikey: göl ve ev orta-alt bantta; yatay: ekran kısa olduğundan biraz daha aşağıda.
        val hz = if (portrait) 0.60f else 0.60f
        horizonY = height * hz
        lakeBottom = height * (if (portrait) 0.745f else 0.80f)
        skyTopY = height * (if (portrait) 0.11f else 0.13f)
        sunBaseY = horizonY - height * 0.02f

        val farMin = height * (if (portrait) 0.42f else 0.34f)
        val farMax = height * (if (portrait) 0.52f else 0.48f)
        val midMin = height * (if (portrait) 0.49f else 0.45f)
        val midMax = height * (if (portrait) 0.565f else 0.55f)
        mountainTopY = farMin

        buildRidge(farMountains, rnd, farMin, farMax, if (portrait) 6 else 9, sharp = true)
        buildRidge(midMountains, rnd, midMin, midMax, if (portrait) 4 else 6, sharp = false)
        buildHills()
        buildGround()
        buildPine()
        buildHouse()
        placeTrees(rnd)
        placeStars(rnd)
    }

    private fun buildRidge(path: Path, rnd: Random, top: Float, bottom: Float, peaks: Int, sharp: Boolean) {
        path.reset()
        val base = horizonY + 2f
        path.moveTo(0f, base)
        val step = width / peaks
        var x = -step * rnd.nextFloat() * 0.5f
        path.lineTo(0f, lerp(top, bottom, 0.5f + rnd.nextFloat() * 0.5f))
        while (x < width + step) {
            val peakY = lerp(top, bottom, rnd.nextFloat() * 0.75f)
            val valleyY = lerp(top, bottom, 0.65f + rnd.nextFloat() * 0.35f)
            val px = x + step * (0.35f + rnd.nextFloat() * 0.3f)
            val vx = x + step
            if (sharp) {
                // Zirveye giderken küçük bir omuz: daha doğal görünür.
                val sx = lerp(x, px, 0.55f)
                path.lineTo(sx, lerp(valleyY, peakY, 0.6f + rnd.nextFloat() * 0.15f))
                path.lineTo(px, peakY)
                path.lineTo(vx, valleyY)
            } else {
                path.quadTo(px - step * 0.15f, peakY, px, peakY)
                path.quadTo(px + step * 0.2f, peakY, vx, valleyY)
            }
            x = vx
        }
        path.lineTo(width, base)
        path.close()
    }

    // Tepeler: gölün iki yanında kıyı. Kontrol noktaları ağaç yerleşimi için saklanır.
    private val hillL = FloatArray(10)
    private val hillR = FloatArray(10)

    private fun buildHills() {
        val shore = horizonY + height * 0.006f
        val w = width; val h = height
        val lTop = if (portrait) 0.548f else 0.555f
        val rTop = if (portrait) 0.535f else 0.545f
        // sol tepe: (x0,y0) quad(c1) (x1,y1) quad(c2) (x2,y2)
        setPts(hillL, 0f, h * lTop, w * 0.18f, h * (lTop - 0.012f), w * 0.32f, h * (lTop + 0.025f),
            w * 0.40f, h * (lTop + 0.045f), w * 0.48f, shore)
        setPts(hillR, w, h * rTop, w * 0.86f, h * (rTop - 0.004f), w * 0.72f, h * (rTop + 0.035f),
            w * 0.64f, h * (rTop + 0.058f), w * 0.55f, shore)

        hills.reset(); hillRidge.reset()
        for (p in arrayOf(hillL, hillR)) {
            hills.moveTo(p[0], p[1])
            hills.quadTo(p[2], p[3], p[4], p[5])
            hills.quadTo(p[6], p[7], p[8], p[9])
            hills.lineTo(p[0], shore)
            hills.close()
            hillRidge.moveTo(p[0], p[1])
            hillRidge.quadTo(p[2], p[3], p[4], p[5])
            hillRidge.quadTo(p[6], p[7], p[8], p[9])
        }
    }

    // Ön plan zemini: göl kıyısından ekranın altına
    private val groundPts = FloatArray(10)

    private fun buildGround() {
        val w = width; val h = height
        val g = lakeBottom - h * (if (portrait) 0.04f else 0.05f)
        setPts(groundPts, 0f, g, w * 0.30f, g + h * 0.03f, w * 0.55f, g + h * 0.033f,
            w * 0.80f, g + h * 0.037f, w, g + h * 0.01f)
        val p = groundPts
        ground.reset(); groundRidge.reset()
        ground.moveTo(p[0], p[1])
        ground.quadTo(p[2], p[3], p[4], p[5])
        ground.quadTo(p[6], p[7], p[8], p[9])
        ground.lineTo(w, h); ground.lineTo(0f, h); ground.close()
        groundRidge.moveTo(p[0], p[1])
        groundRidge.quadTo(p[2], p[3], p[4], p[5])
        groundRidge.quadTo(p[6], p[7], p[8], p[9])

        // Daha koyu ön şerit: alt ikonların arkasını sakinleştirir.
        val f = h * (if (portrait) 0.87f else 0.90f)
        frontGround.reset()
        frontGround.moveTo(0f, f - h * 0.01f)
        frontGround.quadTo(w * 0.35f, f + h * 0.015f, w * 0.65f, f)
        frontGround.quadTo(w * 0.85f, f - h * 0.012f, w, f + h * 0.004f)
        frontGround.lineTo(w, h); frontGround.lineTo(0f, h); frontGround.close()
    }

    private fun buildPine() {
        pineCrown.reset(); pineTrunk.reset(); pineFrost.reset()
        // (tepe y, taban y, yarı genişlik)
        val tiers = floatArrayOf(
            -0.56f, -0.10f, 0.26f,
            -0.80f, -0.36f, 0.20f,
            -1.00f, -0.60f, 0.14f
        )
        var i = 0
        while (i < tiers.size) {
            val ay = tiers[i]; val by = tiers[i + 1]; val hw = tiers[i + 2]
            pineCrown.moveTo(-hw, by)
            pineCrown.lineTo(0f, ay)
            pineCrown.lineTo(hw, by)
            pineCrown.close()
            // Kırağı: her katın tepesinde ince beyaz bir uç ve alt kenarda ince şerit
            val f = 0.32f
            pineFrost.moveTo(-hw * f, ay + (by - ay) * f)
            pineFrost.lineTo(0f, ay)
            pineFrost.lineTo(hw * f, ay + (by - ay) * f)
            pineFrost.close()
            pineFrost.moveTo(-hw, by)
            pineFrost.lineTo(hw, by)
            pineFrost.lineTo(hw * 0.9f, by - 0.025f)
            pineFrost.lineTo(-hw * 0.9f, by - 0.025f)
            pineFrost.close()
            i += 3
        }
        pineTrunk.addRect(-0.035f, -0.12f, 0.035f, 0.01f, Path.Direction.CW)
    }

    private fun buildHouse() {
        houseSize = minDim * 0.10f
        houseX = width * (if (portrait) 0.64f else 0.60f)
        houseBase = groundY(houseX) + height * 0.012f
        val s = houseSize; val x = houseX; val b = houseBase
        houseBody.set(x - s * 0.5f, b - s * 0.6f, x + s * 0.5f, b)
        houseRoof.reset()
        houseRoof.moveTo(x - s * 0.64f, b - s * 0.56f)
        houseRoof.lineTo(x, b - s * 1.05f)
        houseRoof.lineTo(x + s * 0.64f, b - s * 0.56f)
        houseRoof.close()
        houseChimney.set(x + s * 0.20f, b - s * 1.0f, x + s * 0.33f, b - s * 0.75f)
        houseDoor.set(x - s * 0.34f, b - s * 0.38f, x - s * 0.12f, b)
        houseWindow.set(x + s * 0.06f, b - s * 0.44f, x + s * 0.34f, b - s * 0.20f)
    }

    private fun placeTrees(rnd: Random) {
        treeCount = 0
        // Tepelerin üzerinde küçük, uzak ağaçlar
        for (p in arrayOf(hillL, hillR)) {
            val n = if (portrait) 7 else 10
            for (i in 0 until n) {
                val t = 0.05f + 0.8f * (i + rnd.nextFloat() * 0.6f) / n
                addTree(bezX(p, t), bezY(p, t) + minDim * 0.004f,
                    minDim * (0.035f + rnd.nextFloat() * 0.02f), 0)
            }
        }
        // Kıyıda, evin solunda bir koru
        val leftEnd = houseX - houseSize * 1.6f
        val nLeft = if (portrait) 7 else 9
        for (i in 0 until nLeft) {
            val x = width * 0.02f + (leftEnd - width * 0.02f) * (i + rnd.nextFloat() * 0.7f) / nLeft
            addTree(x, groundY(x) + height * (0.008f + rnd.nextFloat() * 0.02f),
                minDim * (0.13f + rnd.nextFloat() * 0.10f), 1)
        }
        // Evin sağında birkaç ağaç
        val rightStart = houseX + houseSize * 1.1f
        val nRight = if (portrait) 4 else 6
        for (i in 0 until nRight) {
            val x = rightStart + (width * 0.99f - rightStart) * (i + rnd.nextFloat() * 0.6f) / nRight
            addTree(x, groundY(x) + height * (0.006f + rnd.nextFloat() * 0.02f),
                minDim * (0.11f + rnd.nextFloat() * 0.09f), 1)
        }
        // Kenarlarda iki büyük ön plan ağacı (manzarayı çerçeveler)
        val fy = height * (if (portrait) 0.96f else 0.98f)
        addTree(width * 0.035f, fy, minDim * 0.44f, 2)
        addTree(width * 0.965f, fy, minDim * 0.38f, 2)
    }

    private fun addTree(x: Float, base: Float, h: Float, layer: Int) {
        if (treeCount >= MAX_TREES) return
        treeX[treeCount] = x; treeBase[treeCount] = base
        treeH[treeCount] = h; treeLayer[treeCount] = layer
        treeCount++
    }

    private fun placeStars(rnd: Random) {
        starCount = (if (portrait) 140 else 170).coerceAtMost(MAX_STARS)
        val maxY = mountainTopY
        for (i in 0 until starCount) {
            starX[i] = rnd.nextFloat() * width
            // Yukarıda daha sık
            val v = rnd.nextFloat()
            starY[i] = v * v * maxY
            starR[i] = minDim * (0.0012f + rnd.nextFloat() * rnd.nextFloat() * 0.0028f)
            starB[i] = 0.35f + rnd.nextFloat() * 0.65f
            starPhase[i] = rnd.nextFloat() * 6.283f
            starSpeed[i] = 0.8f + rnd.nextFloat() * 2.6f
        }
    }

    /** Ön plan zemininin verilen x'teki üst kenarı. */
    fun groundY(x: Float): Float {
        // İki parçalı quad eğrisinde x'e en yakın noktayı ara (yalnızca kurulumda kullanılır)
        var best = groundPts[1]; var bestD = Float.MAX_VALUE
        var i = 0
        while (i <= 100) {
            val t = i / 100f
            val bx = bezX(groundPts, t); val d = kotlin.math.abs(bx - x)
            if (d < bestD) { bestD = d; best = bezY(groundPts, t) }
            i++
        }
        return best
    }

    private companion object {
        const val MAX_TREES = 48
        const val MAX_STARS = 220

        fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

        fun setPts(a: FloatArray, vararg v: Float) { for (i in v.indices) a[i] = v[i] }

        // İki ardışık quad eğrisi: t 0..0.5 birinci, 0.5..1 ikinci
        fun bezX(p: FloatArray, t: Float) = bez(p, t, 0)
        fun bezY(p: FloatArray, t: Float) = bez(p, t, 1)
        fun bez(p: FloatArray, t: Float, o: Int): Float {
            val seg = if (t < 0.5f) 0 else 1
            val u = if (seg == 0) t * 2 else (t - 0.5f) * 2
            val s = seg * 4
            val a = p[s + o]; val c = p[s + 2 + o]; val b = p[s + 4 + o]
            val m = 1 - u
            return m * m * a + 2 * m * u * c + u * u * b
        }
    }
}

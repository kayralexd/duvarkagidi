package com.duvarkagidi.canli.scene.nature

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.LinearGradient
import com.duvarkagidi.canli.scene.Glow
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.Scenery
import com.duvarkagidi.canli.scene.SkyPalette.Companion.clamp01
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import com.duvarkagidi.canli.scene.city.CityDetail
import com.duvarkagidi.canli.scene.city.Grove
import com.duvarkagidi.canli.scene.effects.Flock
import com.duvarkagidi.canli.scene.effects.Surprise
import android.graphics.Path
import android.graphics.RectF
import java.util.Random
import kotlin.math.abs
import kotlin.math.sin

/**
 * Doğa manzarası: dağlar, göl, kıyı tepeleri, çam ağaçları ve küçük bir ev.
 * Geometri Ekran boyutu değiştiğinde (ör. tablet yan çevrilince)
 * bir kez kurulur; çizim sırasında yalnızca okunur.
 *
 * Yerleşim kuralları:
 *  - Güneş ve ay ekranın üst yarısında dolaşır.
 *  - Göl, ev ve dağlar orta bantta durur: üstteki saatten ve alttaki
 *    ikon çubuğundan uzak kalır.
 */
class NatureScene : Scenery() {
    override val splitBack = true   // dağlar önbelleğe alınır; kuzey ışıkları ve kuşlar üstüne çizilir

    // Sürprizler
    private val animals = Animals()
    private val flock = Flock()
    override val surprise = Surprise(floatArrayOf(26f, 15f, 11f, 5.5f, 34f, 18f, 30f),
        intArrayOf(Surprise.DAY, Surprise.DAY, Surprise.DAY, Surprise.DAY, Surprise.DAY, Surprise.DAY, Surprise.NIGHT), 515L, 14f, 40f)

    // Ayrıntılar
    private val snow = Path(); private val farShade = Path(); private val midShade = Path()
    private val shoreForest = Path(); private val shoreForestLight = Path()
    private val hillGrove = Grove(); private val hillPines = Path(); private val hillPinesLight = Path(); private val hillShade = Path()
    private val pineMid = Path(); private val pineLight = Path()
    private val grass = Path(); private val grassLight = Path(); private val trail = Path(); private val rocks = Path(); private val rockLight = Path()
    private val flowers = Array(3) { Path() }
    private val fence = Path(); private val logs = Path(); private val houseShade = Path(); private val porch = Path(); private val stones = Path()
    private val dock = Path(); private val dockLines = Path(); private val dockPosts = Path(); private val rowBoat = Path(); private val rowIn = Path()
    private var boatX = 0f; private var boatY = 0f; private var dockX = 0f; private var fireX = 0f; private var fireY = 0f
    private val fireGlow = Glow(0xFFFF9A4A.toInt()); private val fly = Glow(0xFFE9FF8A.toInt()); private val flame = Path()
    private val auroraA = Paint(); private val auroraB = Paint()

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


    override fun buildScene() {
        val rnd = Random(20261209L)

        // Dikey: göl ve ev orta-alt bantta; yatay: ekran kısa olduğundan biraz daha aşağıda.
        val hz = if (portrait) 0.60f else 0.60f
        horizonY = height * hz
        waterBottom = height * (if (portrait) 0.745f else 0.80f)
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
        buildGlows()
        buildDetails(Random(77L))
    }

    private fun buildRidge(path: Path, rnd: Random, top: Float, bottom: Float, peaks: Int, sharp: Boolean) {
        path.reset()
        if (sharp) { snow.reset(); farShade.reset() } else midShade.reset()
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
                // Gölgeli yüz (sağ) ve zikzak kenarlı kar örtüsü
                farShade.moveTo(px, peakY); farShade.lineTo(vx, valleyY); farShade.lineTo(px + step * 0.24f, base); farShade.lineTo(px + step * 0.04f, base)
                farShade.lineTo(px - step * 0.03f, lerp(peakY, base, 0.62f)); farShade.lineTo(px + step * 0.05f, lerp(peakY, base, 0.34f)); farShade.close()
                val sy0 = lerp(valleyY, peakY, 0.6f)
                val k = 0.46f; val lx = lerp(px, sx, k * 1.15f); val ly = lerp(peakY, sy0, k * 1.15f); val rx = lerp(px, vx, k); val ry = lerp(peakY, valleyY, k)
                snow.moveTo(px, peakY); snow.lineTo(rx, ry)
                for (z in 1..5) { val q = z / 6f; snow.lineTo(lerp(rx, lx, q), lerp(ry, ly, q) + (if (z % 2 == 1) 1f else -0.35f) * (ry - peakY) * 0.30f) }
                snow.lineTo(lx, ly); snow.close()
            } else {
                path.quadTo(px - step * 0.15f, peakY, px, peakY)
                path.quadTo(px + step * 0.2f, peakY, vx, valleyY)
                midShade.moveTo(px, peakY); midShade.quadTo(px + step * 0.2f, peakY, vx, valleyY); midShade.quadTo(px + step * 0.50f, lerp(valleyY, base, 0.55f), px + step * 0.40f, base); midShade.lineTo(px + step * 0.12f, base)
                midShade.quadTo(px + step * 0.16f, lerp(peakY, base, 0.4f), px, peakY); midShade.close()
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
        val g = waterBottom - h * (if (portrait) 0.04f else 0.05f)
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
        pineMid.reset(); pineLight.reset()
        // Yedi katlı, dal uçları sarkık çam; solda ışık alan dallar
        val n = 7
        for (i in 0 until n) {
            val q = i / (n - 1f); val by = lerp(-0.09f, -0.80f, q); val ay = by - lerp(0.30f, 0.20f, q); val hw = lerp(0.265f, 0.075f, q)
            pineCrown.moveTo(0f, ay); pineCrown.quadTo(hw * 0.35f, by - 0.07f, hw, by + 0.012f)
            val teeth = 6
            for (t in 1 until teeth) { val x = hw * (1f - 2f * t / teeth); pineCrown.lineTo(x + hw / teeth, by - 0.030f); pineCrown.lineTo(x, by + 0.012f * (1f - abs(x / hw)) + 0.006f) }
            pineCrown.lineTo(-hw + hw / teeth, by - 0.030f); pineCrown.lineTo(-hw, by + 0.012f); pineCrown.quadTo(-hw * 0.35f, by - 0.07f, 0f, ay); pineCrown.close()
            pineMid.moveTo(0f, ay); pineMid.quadTo(-hw * 0.35f, by - 0.07f, -hw, by + 0.012f); pineMid.lineTo(-hw * 0.72f, by - 0.032f); pineMid.lineTo(-hw * 0.50f, by - 0.006f); pineMid.lineTo(-hw * 0.28f, by - 0.045f); pineMid.lineTo(hw * 0.06f, by - 0.030f); pineMid.close()
            pineLight.moveTo(-hw * 0.10f, ay + (by - ay) * 0.45f); pineLight.quadTo(-hw * 0.42f, by - 0.065f, -hw * 0.86f, by - 0.004f); pineLight.lineTo(-hw * 0.56f, by - 0.050f); pineLight.lineTo(-hw * 0.24f, by - 0.075f); pineLight.close()
            // Kar: her katın üstünde
            pineFrost.moveTo(0f, ay); pineFrost.quadTo(hw * 0.33f, by - 0.085f, hw * 0.92f, by - 0.004f); pineFrost.quadTo(hw * 0.4f, by - 0.050f, 0f, by - 0.075f)
            pineFrost.quadTo(-hw * 0.4f, by - 0.050f, -hw * 0.92f, by - 0.004f); pineFrost.quadTo(-hw * 0.33f, by - 0.085f, 0f, ay); pineFrost.close()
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
            var x = width * 0.02f + (leftEnd - width * 0.02f) * (i + rnd.nextFloat() * 0.7f) / nLeft
            if (x > width * 0.29f && x < width * 0.45f) x = width * (if (i % 2 == 0) 0.272f else 0.246f)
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

    /** Çayır, kulübe, iskele, kayalar ve uzak orman: bir kez kurulan küçük ayrıntılar. */
    private fun buildDetails(rnd: Random) {
        val w = width; val h = height; val md = minDim; val cw = Path.Direction.CW
        // Gölün karşı kıyısında sık çam ormanı
        shoreForest.reset(); shoreForestLight.reset()
        fun tri(p: Path, x: Float, b: Float, t: Float) { p.moveTo(x - t * 0.24f, b); p.lineTo(x, b - t); p.lineTo(x + t * 0.24f, b); p.close() }
        var x = 0f
        while (x < w) { val t = md * (0.016f + rnd.nextFloat() * 0.018f); tri(shoreForest, x, horizonY + 1f, t); tri(shoreForestLight, x - t * 0.05f, horizonY - t * 0.25f, t * 0.62f); x += md * 0.0075f }
        shoreForest.addRect(0f, horizonY - md * 0.006f, w, horizonY + 1f, cw)
        // Yakın tepelerde koru ve çamlar
        hillGrove.reset(); hillPines.reset(); hillPinesLight.reset(); hillShade.reset()
        val shore = horizonY + h * 0.006f
        for (p in arrayOf(hillL, hillR)) {
            for (i in 0 until 46) {
                val t = 0.02f + 0.80f * rnd.nextFloat(); val ex = bezX(p, t); val top = bezY(p, t); val d = rnd.nextFloat()
                val y = top + (shore - top) * d * 0.92f + md * 0.003f; val sc = md * (0.030f + 0.030f * d + rnd.nextFloat() * 0.012f)
                if (rnd.nextFloat() < 0.36f) hillGrove.clump(ex, y, sc * 0.30f, rnd)
                else for (q in 0..2) { tri(hillPines, ex, y - sc * 0.26f * q, sc * (0.60f - 0.12f * q)); tri(hillPinesLight, ex - sc * 0.045f, y - sc * (0.03f + 0.26f * q), sc * (0.40f - 0.09f * q)) }
            }
        }
        // Çayır: ot öbekleri, çiçekler, kulübeden inen patika
        grass.reset(); grassLight.reset(); trail.reset(); rocks.reset(); rockLight.reset(); fence.reset(); for (q in flowers) q.reset()
        val hx = houseX - houseSize * 0.23f; val gyB = houseBase
        trail.moveTo(hx - houseSize * 0.10f, gyB); trail.cubicTo(hx - houseSize * 0.4f, gyB + h * 0.03f, hx + houseSize * 0.6f, gyB + h * 0.055f, hx - houseSize * 0.5f, h * 0.93f)
        trail.lineTo(hx + houseSize * 0.7f, h * 0.93f); trail.cubicTo(hx + houseSize * 1.3f, gyB + h * 0.055f, hx + houseSize * 0.1f, gyB + h * 0.03f, hx + houseSize * 0.12f, gyB); trail.close()
        for (i in 0 until 230) {
            val gx = rnd.nextFloat() * w; val g0 = groundY(gx); val d = rnd.nextFloat(); val y = g0 + md * 0.012f + (h - g0) * d * 0.98f; val s = md * (0.006f + 0.016f * d)
            val p = if (rnd.nextFloat() < 0.5f) grass else grassLight
            for (b in -1..1) { p.moveTo(gx + b * s * 0.30f - s * 0.09f, y); p.quadTo(gx + b * s * 0.36f, y - s * 0.6f, gx + b * s * 0.62f, y - s * (1f - 0.18f * abs(b))); p.quadTo(gx + b * s * 0.46f, y - s * 0.5f, gx + b * s * 0.30f + s * 0.09f, y); p.close() }
            if (rnd.nextFloat() < 0.38f) { val q = flowers[rnd.nextInt(3)]; val fr = s * 0.17f; val fx = gx + s * 0.9f; val fy = y - s * 0.55f
                for (k in 0..4) q.addCircle(fx + kotlin.math.cos(k * 1.2566f) * fr, fy + sin(k * 1.2566f) * fr, fr * 0.72f, cw) }
        }
        // Göl kenarında kayalar
        for (i in 0 until 16) {
            val rx = w * rnd.nextFloat(); val rs = md * (0.008f + rnd.nextFloat() * 0.016f); val ry = groundY(rx) + md * 0.006f
            rocks.moveTo(rx - rs, ry); rocks.quadTo(rx - rs * 0.8f, ry - rs * 0.9f, rx - rs * 0.1f, ry - rs * 0.85f); rocks.quadTo(rx + rs * 0.9f, ry - rs * 0.7f, rx + rs, ry); rocks.close()
            rockLight.moveTo(rx - rs * 0.75f, ry - rs * 0.35f); rockLight.quadTo(rx - rs * 0.5f, ry - rs * 0.82f, rx - rs * 0.05f, ry - rs * 0.76f); rockLight.quadTo(rx - rs * 0.4f, ry - rs * 0.5f, rx - rs * 0.75f, ry - rs * 0.35f); rockLight.close()
        }
        // Kulübe: kütükler, veranda, taş baca, gölge
        val b = houseBody; val s = houseSize
        logs.reset(); houseShade.reset(); porch.reset(); stones.reset()
        for (i in 1..6) { val y = b.top + b.height() * i / 7f; logs.addRect(b.left - s * 0.02f, y - s * 0.006f, b.right + s * 0.02f, y + s * 0.006f, cw) }
        CityDetail.rectShade(houseShade, b.left, b.top, b.right, b.bottom, 0.20f); houseShade.addRect(b.left, b.top, b.right, b.top + s * 0.075f, cw)
        houseShade.moveTo(houseX, houseBase - s * 1.05f); houseShade.lineTo(houseX + s * 0.64f, houseBase - s * 0.56f); houseShade.lineTo(houseX + s * 0.20f, houseBase - s * 0.56f); houseShade.close()
        porch.addRect(b.left - s * 0.16f, b.bottom - s * 0.04f, b.right + s * 0.06f, b.bottom + s * 0.03f, cw)
        for (q in floatArrayOf(-0.06f, 1.0f)) porch.addRect(b.left + b.width() * q - s * 0.015f, b.top, b.left + b.width() * q + s * 0.020f, b.bottom, cw)
        for (i in 0 until 6) stones.addOval(houseChimney.left + s * (if (i % 2 == 0) 0.005f else 0.055f), houseChimney.top + s * 0.02f + i * s * 0.036f, houseChimney.left + s * (if (i % 2 == 0) 0.055f else 0.125f), houseChimney.top + s * 0.05f + i * s * 0.036f, cw)
        // Çit
        var fx = houseX + s * 0.78f; val fEnd = houseX + s * 2.7f; var prev = 0f
        while (fx < fEnd) { val fy = groundY(fx) + h * 0.017f; fence.addRect(fx - s * 0.02f, fy - s * 0.26f, fx + s * 0.02f, fy, cw)
            if (prev > 0f) for (q in floatArrayOf(0.20f, 0.10f)) { val y0 = groundY(prev) + h * 0.017f - s * q; val y1 = fy - s * q; fence.moveTo(prev, y0 - s * 0.012f); fence.lineTo(fx, y1 - s * 0.012f); fence.lineTo(fx, y1 + s * 0.012f); fence.lineTo(prev, y0 + s * 0.012f); fence.close() }
            prev = fx; fx += s * 0.30f }
        // İskele ve kayık
        dockX = w * 0.375f; val dy = groundY(dockX) + md * 0.012f; val far = horizonY + (waterBottom - horizonY) * 0.52f
        dock.reset(); dockLines.reset(); dockPosts.reset()
        val wn = md * 0.040f; val wf = md * 0.024f; val shiftX = -md * 0.03f
        dock.moveTo(dockX - wn, dy); dock.lineTo(dockX + shiftX - wf, far); dock.lineTo(dockX + shiftX + wf, far); dock.lineTo(dockX + wn, dy); dock.close()
        for (i in 0..9) { val q = i / 9f; val e = q * q * 0.35f + q * 0.65f; val y = lerp(far, dy, e); val c0 = lerp(dockX + shiftX, dockX, e); val hw = lerp(wf, wn, e); dockLines.moveTo(c0 - hw, y); dockLines.lineTo(c0 + hw, y) }
        for (q in floatArrayOf(0f, 0.5f)) { val y = lerp(far, dy, q); val c0 = lerp(dockX + shiftX, dockX, q); val hw = lerp(wf, wn, q); val pw = md * (0.0035f + 0.002f * q)
            for (o in intArrayOf(-1, 1)) dockPosts.addRect(c0 + o * hw - pw, y - md * 0.012f, c0 + o * hw + pw, y + md * (0.018f + 0.012f * q), cw) }
        boatX = dockX + md * 0.105f; boatY = lerp(far, dy, 0.42f)
        rowBoat.reset(); rowIn.reset()
        rowBoat.moveTo(-0.5f, -0.16f); rowBoat.quadTo(-0.40f, 0.10f, -0.20f, 0.12f); rowBoat.lineTo(0.24f, 0.12f); rowBoat.quadTo(0.44f, 0.08f, 0.56f, -0.20f); rowBoat.quadTo(0f, -0.04f, -0.5f, -0.16f); rowBoat.close()
        rowIn.moveTo(-0.5f, -0.16f); rowIn.quadTo(0f, -0.24f, 0.56f, -0.20f); rowIn.quadTo(0f, -0.04f, -0.5f, -0.16f); rowIn.close()
        // Kamp ateşi
        fireX = houseX - s * 1.55f; fireY = groundY(fireX) + h * 0.045f
        auroraA.shader = LinearGradient(0f, 0f, 0f, 1f, intArrayOf(0x004FE3A0, 0x664FE3A0, 0xB07CF2C0.toInt(), 0x004FE3A0), floatArrayOf(0f, 0.55f, 0.88f, 1f), Shader.TileMode.CLAMP)
        auroraB.shader = LinearGradient(0f, 0f, 0f, 1f, intArrayOf(0x009B6BFF.toInt(), 0x809B6BFF.toInt(), 0x7058D8E8, 0x0058D8E8), floatArrayOf(0f, 0.45f, 0.82f, 1f), Shader.TileMode.CLAMP)
    }

    private fun addTree(x: Float, base: Float, h: Float, layer: Int) {
        if (treeCount >= MAX_TREES) return
        treeX[treeCount] = x; treeBase[treeCount] = base
        treeH[treeCount] = h; treeLayer[treeCount] = layer
        treeCount++
    }


    // ---- Çizim ----

    private val windowGlow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val groundGlow = Paint(Paint.ANTI_ALIAS_FLAG)
    private var groundGlowX = 0f
    private var groundGlowY = 0f
    private var groundGlowR = 0f

    /** Pencere ve zemin ışığı: merkezden kenara doğru sıfıra inen yumuşak parıltı. */
    private fun buildGlows() {
        val win = houseWindow
        val s = houseSize
        val glowStops = floatArrayOf(0f, 0.18f, 0.42f, 0.7f, 1f)
        windowGlow.shader = RadialGradient(win.centerX(), win.centerY(), s * 0.85f,
            intArrayOf(
                withAlpha(WINDOW_LIT, 0.55f), withAlpha(WINDOW_LIT, 0.32f),
                withAlpha(WINDOW_LIT, 0.13f), withAlpha(WINDOW_LIT, 0.04f),
                withAlpha(WINDOW_LIT, 0f)
            ), glowStops, Shader.TileMode.CLAMP)
        val gx = houseX + s * 0.2f
        val gy = houseBase + s * 0.04f
        val gr = s * 1.4f
        groundGlow.shader = RadialGradient(gx, gy, gr,
            intArrayOf(
                withAlpha(WINDOW_LIT, 0.30f), withAlpha(WINDOW_LIT, 0.16f),
                withAlpha(WINDOW_LIT, 0.06f), withAlpha(WINDOW_LIT, 0.015f),
                withAlpha(WINDOW_LIT, 0f)
            ), glowStops, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply { setScale(1f, 0.22f, gx, gy) })
        }
        groundGlowX = gx; groundGlowY = gy; groundGlowR = gr
    }

    override fun update(c: SceneContext) { surprise.update(c) }

    override fun drawBackStatic1(c: SceneContext) {
        val canvas = c.canvas; val pal = c.pal; val f = c.fill
        f.color = pal.shade(FAR, 0.42f); canvas.drawPath(farMountains, f)
        f.color = withAlpha(pal.shade(0xFFFAFCFF.toInt(), 0.18f), 0.92f); canvas.drawPath(snow, f)
        f.color = CityDetail.shade(c, 0.55f); canvas.drawPath(farShade, f)
        c.fog(0)
        f.color = pal.shade(MID, 0.27f); canvas.drawPath(midMountains, f)
        f.color = CityDetail.shade(c, 0.50f); canvas.drawPath(midShade, f)
        f.color = pal.shade(FOREST, 0.24f); canvas.drawPath(shoreForest, f)
        f.color = pal.shade(FOREST_L, 0.24f); canvas.drawPath(shoreForestLight, f)
        if (c.frost > 0f) { f.color = withAlpha(c.frostColor, c.frost * 0.4f); canvas.drawPath(shoreForestLight, f) }
    }

    override fun drawBackMoving1(c: SceneContext) {
        if (surprise.id == AURORA) drawAurora(c, surprise.fade(0.18f) * c.pal.starAlpha)
        if (surprise.id == FLOCK) {
            val p = surprise.p; val d = surprise.dir; val x = if (d > 0) -0.25f + 1.5f * p else 1.25f - 1.5f * p
            flock.draw(c, width * x, lerp(skyTopY, mountainTopY, 0.35f + 0.4f * surprise.r) - minDim * 0.05f * p, minDim * 0.017f, d, 1f)
        }
    }

    /** Kuzey ışıkları: dalgalanan dikey ışık perdeleri. */
    private fun drawAurora(c: SceneContext, a: Float) {
        if (a <= 0.01f) return
        val k = c.canvas; val n = 56; val sw = width / n
        for (l in 0..1) {
            val paint = if (l == 0) auroraA else auroraB
            for (i in -1..n) {
                val q = i / n.toFloat(); val v = 0.55f + 0.45f * sin(q * 11f + c.t * 0.5f + l * 2f) * sin(q * 4.3f - c.t * 0.23f + l)
                val bottom = mountainTopY * (0.86f + 0.10f * l) + sin(q * 6f + c.t * 0.35f + l * 1.7f) * minDim * 0.055f
                val hh = minDim * (0.26f + 0.20f * v)
                paint.alpha = (a * v * (if (l == 0) 210 else 150)).toInt().coerceIn(0, 255)
                val xa = kotlin.math.floor(i * sw); val xb = kotlin.math.floor((i + 1) * sw)   // tam piksel: şeritler arasında çizgi kalmaz
                k.save(); k.translate(xa, bottom - hh); k.scale(xb - xa, hh); k.drawRect(0f, 0f, 1f, 1f, paint); k.restore()
            }
        }
    }

    override val splitReflection = true

    override fun drawReflectionStatic(c: SceneContext) {
        val canvas = c.canvas
        canvas.save()
        canvas.scale(1f, -1f, 0f, horizonY)
        c.fill.color = withAlpha(c.pal.shade(FAR, 0.42f), 0.22f)
        canvas.drawPath(farMountains, c.fill)
        c.fill.color = withAlpha(c.pal.shade(MID, 0.25f), 0.34f)
        canvas.drawPath(midMountains, c.fill)
        c.fill.color = withAlpha(c.pal.shade(FOREST, 0.2f), 0.55f); canvas.drawPath(shoreForest, c.fill)
        c.fill.color = withAlpha(c.pal.shade(HILL, 0.12f), 0.60f)
        canvas.drawPath(hills, c.fill)
        canvas.restore()
    }

    override fun drawReflectionMoving(c: SceneContext) {
        if (surprise.id == AURORA) { c.fill.color = withAlpha(0xFF4FE3A0.toInt(), 0.012f * surprise.fade(0.18f)); c.canvas.drawRect(0f, horizonY, width, waterBottom, c.fill) }
    }

    override fun drawFront(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fc = c.frontCache
        val key = "nat:${c.cacheKey}:${(c.blend.overcast * 50).toInt()}"
        // Kıyı tepeleri: hareketsiz, masaüstünde önbellekten
        if (fc != null && c.blend.fog < 0.01f) fc.draw(c, width.toInt(), height.toInt(), key) { drawLand(c) } else drawLand(c)
        drawLake(c)
        drawTrees(c, 1, pal.shade(TREE, 0.04f), pal.shade(TRUNK, 0.04f), 1f, c.sway, c.lean)
        drawHouse(c)
        drawFire(c)
        c.fog(2)
        drawAnimals(c)

        // Ön plan
        c.fill.color = withAlpha(pal.shade(FRONT_GROUND, 0f), 0.55f)
        canvas.drawPath(frontGround, c.fill)
        if (c.frost > 0f) {
            c.fill.color = withAlpha(c.frostColor, c.frost * 0.22f)
            canvas.drawPath(frontGround, c.fill)
        }
        drawTrees(c, 2, pal.shade(FRONT_TREE, 0f), pal.shade(TRUNK, 0f), 1f, c.sway * 0.8f, c.lean)
        drawFireflies(c)
    }

    /** Tepeler, çayır, patika, çiçekler, kayalar, çit. */
    private fun drawLand(c: SceneContext) {
        val k = c.canvas; val pal = c.pal; val f = c.fill
        val frostStroke = minDim * 0.005f
        f.color = pal.shade(HILL, 0.13f); k.drawPath(hills, f)
        c.drawFrostOver(hills, hillRidge, 1f, frostStroke)
        hillGrove.draw(c, 0.15f)
        f.color = pal.shade(HILL_TREE, 0.13f); k.drawPath(hillPines, f)
        f.color = pal.shade(HILL_TREE_L, 0.13f); k.drawPath(hillPinesLight, f)
        if (c.frost > 0f) { f.color = withAlpha(c.frostColor, c.frost * 0.6f); k.drawPath(hillPinesLight, f) }
        // Kıyı çizgisi
        c.stroke.color = withAlpha(pal.shade(SAND, 0.02f), 0.9f); c.stroke.strokeWidth = minDim * 0.012f; k.drawPath(groundRidge, c.stroke)
        f.color = pal.shade(GROUND, 0f); k.drawPath(ground, f)
        f.color = pal.shade(TRAIL, 0f); k.drawPath(trail, f)
        c.drawFrostOver(ground, groundRidge, 1f, frostStroke)
        f.color = pal.shade(GRASS_D, 0f); k.drawPath(grass, f)
        f.color = pal.shade(GRASS_L, 0f); k.drawPath(grassLight, f)
        val bloom = 1f - c.frost
        if (bloom > 0.05f) for (i in 0..2) { f.color = withAlpha(pal.shade(FLOWER[i], 0f), bloom); k.drawPath(flowers[i], f) }
        f.color = pal.shade(ROCK, 0.02f); k.drawPath(rocks, f)
        f.color = pal.shade(if (c.frost > 0.3f) 0xFFF4F8FC.toInt() else ROCK_L, 0.02f); k.drawPath(rockLight, f)
        f.color = pal.shade(FENCE, 0.03f); k.drawPath(fence, f)
    }

    /** İskele, bağlı kayık, balık ve ördekler. */
    private fun drawLake(c: SceneContext) {
        val k = c.canvas; val pal = c.pal; val f = c.fill; val md = minDim
        if (surprise.id == DUCKS) {
            val d = surprise.dir; val p = surprise.p; val x = if (d > 0) 0.10f + 0.95f * p else 0.95f - 0.95f * p
            k.save(); k.clipRect(0f, 0f, width, waterBottom)
            animals.ducks(c, width * x, horizonY + (waterBottom - horizonY) * 0.40f, md * 0.040f, d); k.restore()
        }
        if (surprise.id == FISH) for (i in 0..2) animals.fishJump(c, width * (0.47f + 0.03f * surprise.r) + surprise.dir * i * md * 0.055f, horizonY + (waterBottom - horizonY) * 0.46f, md * 0.030f * (1f - 0.12f * i), surprise.dir, (surprise.time - i * 1.3f) / 1.15f, width)
        f.color = pal.shade(WOOD_D, 0.03f); k.drawPath(dockPosts, f)
        f.color = pal.shade(WOOD, 0.03f); k.drawPath(dock, f)
        c.stroke.color = withAlpha(pal.shade(WOOD_D, 0.03f), 0.7f); c.stroke.strokeWidth = (md * 0.0016f).coerceAtLeast(1f); k.drawPath(dockLines, c.stroke)
        k.save(); k.translate(boatX, boatY + sin(c.t * 1.1f) * md * 0.002f); k.rotate(sin(c.t * 0.8f) * 1.5f); k.scale(md * 0.105f, md * 0.105f)
        f.color = withAlpha(0xFF1B2540.toInt(), 0.16f); k.drawOval(-0.46f, 0.05f, 0.48f, 0.20f, f)
        f.color = pal.shade(BOAT_IN, 0.02f); k.drawPath(rowIn, f); f.color = pal.shade(BOAT, 0.02f); k.drawPath(rowBoat, f); k.restore()
        c.stroke.color = pal.shade(WOOD_D, 0f); c.stroke.strokeWidth = (md * 0.0014f).coerceAtLeast(1f); k.drawLine(boatX - md * 0.05f, boatY - md * 0.017f, dockX - md * 0.0f + md * 0.018f, boatY - md * 0.012f, c.stroke)
    }

    private fun drawFire(c: SceneContext) {
        val k = c.canvas; val f = c.fill; val s = minDim * 0.040f; val x = fireX; val y = fireY
        val on = c.nightLit * (1f - (c.blend.rain + c.blend.storm).coerceAtMost(1f)) * (1f - c.blend.snow * 0.6f)
        if (on > 0.02f) { k.save(); k.translate(x, y); k.scale(1f, 0.34f); fireGlow.draw(c, 0f, 0f, s * 6f, on * (0.72f + 0.10f * sin(c.t * 9f))); k.restore() }
        f.color = c.pal.shade(ROCK, 0f); for (i in 0..5) k.drawOval(x + (-1.0f + i * 0.34f) * s, y - s * 0.10f, x + (-0.62f + i * 0.34f) * s, y + s * 0.18f, f)
        c.stroke.color = c.pal.shade(WOOD_D, 0f); c.stroke.strokeWidth = s * 0.20f; k.drawLine(x - s * 0.55f, y, x + s * 0.45f, y - s * 0.26f, c.stroke); k.drawLine(x + s * 0.55f, y, x - s * 0.45f, y - s * 0.26f, c.stroke)
        if (on < 0.02f) return
        for (l in 0..2) {
            val q = 1f - l * 0.30f; val hh = s * (1.75f + 0.22f * sin(c.t * 8f + l) + 0.14f * sin(c.t * 13f + l * 2f)) * q; val ww = s * 0.52f * q; val sw = sin(c.t * 6f + l * 1.3f) * s * 0.16f
            flame.reset(); flame.moveTo(x - ww, y - s * 0.18f); flame.quadTo(x - ww * 0.9f, y - hh * 0.55f, x + sw, y - hh); flame.quadTo(x + ww * 0.9f, y - hh * 0.55f, x + ww, y - s * 0.18f); flame.quadTo(x, y + s * 0.05f, x - ww, y - s * 0.18f); flame.close()
            f.color = withAlpha(FLAME[l], on * 0.95f); k.drawPath(flame, f)
        }
        for (i in 0..6) { val q = (c.t * 0.45f + i * 0.143f) % 1f; f.color = withAlpha(0xFFFFC46A.toInt(), on * (1f - q)); k.drawCircle(x + sin(i * 2.1f + c.t * 1.3f) * s * 0.7f * q, y - s * (1.0f + 3.2f * q), s * 0.045f, f) }
    }

    private fun drawAnimals(c: SceneContext) {
        val w = width; val h = height; val md = minDim; val p = surprise.p; val d = surprise.dir; val t = surprise.time
        when (surprise.id) {
            DEER -> { // ormandan çıkar, göl kenarında su içer, etrafına bakıp döner
                val stop = w * 0.335f; val edge = -md * 0.20f; val y = groundY(stop) + h * 0.040f
                val x: Float; val walk: Float; var graze = 0f; val dir: Float
                if (p < 0.34f) { x = lerp(edge, stop, p / 0.34f); walk = 1f; dir = 1f }
                else if (p < 0.72f) { x = stop; walk = 0f; dir = 1f; val q = (p - 0.34f) / 0.38f; graze = smoothBump(q / 0.42f) + smoothBump((q - 0.58f) / 0.42f) }
                else { x = lerp(stop, edge, (p - 0.72f) / 0.28f); walk = 1f; dir = -1f }
                animals.deer(c, x - md * 0.085f, y + md * 0.012f, md * 0.088f, dir, t * 4.6f + 1f, walk, graze * 0.9f, false)
                animals.deer(c, x, y, md * 0.118f, dir, t * 4.2f, walk, graze, true)
            }
            FOX -> { val x = if (d > 0) -0.15f + 1.3f * p else 1.15f - 1.3f * p; animals.fox(c, w * x, groundY((w * x).coerceIn(0f, w)) + h * 0.062f, md * 0.085f, d, t * 9f, 1f) }
            RABBIT -> for (i in 0..1) { // zıplaya zıplaya geçen iki tavşan
                val n = 13f; val u = (p * n - i * 0.9f).coerceIn(0f, n); val st = u.toInt(); val fr = ((u - st) / 0.62f).coerceAtMost(1f); val hop = if (fr < 1f) fr else 0f
                val q = (st + (if (fr < 1f) fr else 1f)) / n; val x = if (d > 0) -0.08f + 1.16f * q else 1.08f - 1.16f * q
                animals.rabbit(c, w * x, h * (if (portrait) 0.835f else 0.875f) + i * md * 0.012f, md * (0.062f - 0.012f * i), d, hop)
            }
        }
    }
    private fun smoothBump(q: Float): Float { if (q <= 0f || q >= 1f) return 0f; val e = clamp01(minOf(q, 1f - q) / 0.28f); return e * e * (3f - 2f * e) }

    /** Ilık gecelerde çayırda ateş böcekleri. */
    private fun drawFireflies(c: SceneContext) {
        val a = c.nightLit * (1f - c.frost) * (1f - (c.blend.rain * 2f).coerceAtMost(1f)) * (1f - c.blend.fog)
        if (a < 0.05f) return
        for (i in 0 until 22) {
            val bx = ((i * 0.61803f) % 1f) * width; val by = lerp(waterBottom, height * 0.95f, (i * 0.37f) % 1f)
            val x = bx + sin(c.t * 0.32f + i * 1.9f) * minDim * 0.06f; val y = by + sin(c.t * 0.47f + i * 2.7f) * minDim * 0.030f
            val b = clamp01(sin(c.t * 1.1f + i * 2.399f) * 1.6f - 0.2f)
            fly.draw(c, x, y, minDim * 0.016f, a * b); c.fill.color = withAlpha(0xFFF6FFC8.toInt(), a * b); c.canvas.drawCircle(x, y, minDim * 0.0018f, c.fill)
        }
    }

    private fun drawTrees(c: SceneContext, layer: Int, crown: Int, trunk: Int, frostK: Float, sway: Float, lean: Float) {
        val canvas = c.canvas
        val frost = c.frost * frostK
        val frostFill = withAlpha(c.frostColor, frost * 0.85f)
        for (i in 0 until treeCount) {
            if (treeLayer[i] != layer) continue
            c.beginSway(treeX[i], treeBase[i], treeH[i], treeX[i] * 0.013f + i * 0.7f, sway, lean)
            c.fill.color = trunk
            canvas.drawPath(pineTrunk, c.fill)
            c.fill.color = crown
            canvas.drawPath(pineCrown, c.fill)
            c.fill.color = lerpColor(crown, c.pal.shade(PINE_MID, 0.02f), 0.75f); canvas.drawPath(pineMid, c.fill)
            c.fill.color = lerpColor(crown, c.pal.shade(PINE_LIGHT, 0.02f), 0.70f); canvas.drawPath(pineLight, c.fill)
            if (frost > 0f) {
                c.fill.color = frostFill
                canvas.drawPath(pineFrost, c.fill)
            }
            canvas.restore()
        }
    }

    private fun drawHouse(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit
        val s = houseSize
        val win = houseWindow

        if (lit > 0f) {
            // Zemine düşen sıcak ışık (kenarlara doğru yumuşakça söner)
            groundGlow.alpha = (lit * 255).toInt()
            canvas.drawRect(groundGlowX - groundGlowR, groundGlowY - groundGlowR * 0.22f,
                groundGlowX + groundGlowR, groundGlowY + groundGlowR * 0.22f, groundGlow)
        }
        // Bacadan rüzgârla savrulan duman
        val cxs = houseChimney.centerX(); val sm = 0.35f + 0.35f * c.nightLit + 0.3f * c.frost
        for (i in 0..7) {
            val q = (c.t * 0.085f + i / 8f) % 1f; val r = s * (0.05f + 0.20f * q)
            fill.color = withAlpha(pal.shade(0xFFF2F2F2.toInt(), 0.05f), sm * 0.55f * (1f - q) * clamp01(q / 0.10f))
            canvas.drawCircle(cxs + s * q * (0.25f + c.blend.wind * 0.030f) + sin(c.t * 0.7f + i * 1.7f) * s * 0.07f * q, houseChimney.top - s * 1.35f * q, r, fill)
        }
        fill.color = pal.shade(ROCK, 0.03f); canvas.drawRect(houseChimney, fill)
        fill.color = pal.shade(ROCK_L, 0.03f); canvas.drawPath(stones, fill)
        fill.color = pal.shade(WALL, 0.03f); canvas.drawRect(houseBody, fill)
        fill.color = withAlpha(pal.shade(WALL_DARK, 0.03f), 0.55f); canvas.drawPath(logs, fill)
        fill.color = pal.shade(ROOF, 0.03f); canvas.drawPath(houseRoof, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.45f)
            canvas.drawPath(houseRoof, fill)
        }
        fill.color = CityDetail.shade(c, 1.1f); canvas.drawPath(houseShade, fill)
        fill.color = pal.shade(WALL_DARK, 0.03f); canvas.drawPath(porch, fill)
        fill.color = pal.shade(DOOR, 0.03f); canvas.drawRect(houseDoor, fill)
        fill.color = lerpColor(pal.shade(WINDOW_DARK, 0.03f), WINDOW_LIT, lit)
        canvas.drawRect(win, fill)
        fill.color = pal.shade(WALL_DARK, 0.03f)
        val bar = s * 0.025f
        canvas.drawRect(win.centerX() - bar, win.top, win.centerX() + bar, win.bottom, fill)
        canvas.drawRect(win.left, win.centerY() - bar, win.right, win.centerY() + bar, fill)
        if (lit > 0f) {
            windowGlow.alpha = (clamp01(lit) * 255).toInt()
            canvas.drawCircle(win.centerX(), win.centerY(), s * 0.85f, windowGlow)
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
        const val DEER = 0; const val FOX = 1; const val RABBIT = 2; const val FISH = 3; const val DUCKS = 4; const val FLOCK = 5; const val AURORA = 6
        val FOREST = 0xFF3F6350.toInt(); val FOREST_L = 0xFF527A60.toInt(); val HILL_TREE_L = 0xFF5A8A5C.toInt()
        val PINE_MID = 0xFF3F7549.toInt(); val PINE_LIGHT = 0xFF5D9458.toInt()
        val SAND = 0xFFC9B98F.toInt(); val TRAIL = 0xFFC4AE7E.toInt(); val GRASS_D = 0xFF57853F.toInt(); val GRASS_L = 0xFF8FB85C.toInt()
        val ROCK = 0xFF7E8488.toInt(); val ROCK_L = 0xFFA9AFB2.toInt(); val FENCE = 0xFF8B6B4A.toInt()
        val WOOD = 0xFFAF8A5E.toInt(); val WOOD_D = 0xFF6B4F35.toInt(); val BOAT = 0xFFB5493C.toInt(); val BOAT_IN = 0xFF7A3A30.toInt()
        val FLOWER = intArrayOf(0xFFF6F1E4.toInt(), 0xFFF2C94C.toInt(), 0xFFD96A8C.toInt()); val FLAME = intArrayOf(0xFFF2692E.toInt(), 0xFFFFA63D.toInt(), 0xFFFFE08A.toInt())

        // Gündüz taban renkleri (ışık ve pus bunları değiştirir)
        val FAR = 0xFF8297B8.toInt()
        val MID = 0xFF5F7E92.toInt()
        val HILL = 0xFF5C8A5C.toInt()
        val HILL_TREE = 0xFF3E6A4A.toInt()
        val GROUND = 0xFF6F9C4E.toInt()
        val FRONT_GROUND = 0xFF4B7A3E.toInt()
        val TREE = 0xFF2E5E3C.toInt()
        val FRONT_TREE = 0xFF22492F.toInt()
        val TRUNK = 0xFF5C4232.toInt()
        val WALL = 0xFFC9A27A.toInt()
        val WALL_DARK = 0xFF7A5A40.toInt()
        val ROOF = 0xFF8E4A3A.toInt()
        val CHIMNEY = 0xFF77402F.toInt()
        val DOOR = 0xFF5E3B2A.toInt()
        val WINDOW_DARK = 0xFF34404E.toInt()
        val WINDOW_LIT = 0xFFFFC870.toInt()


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

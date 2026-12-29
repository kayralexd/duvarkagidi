package com.duvarkagidi.canli.scene.istanbul

import android.graphics.Color
import android.graphics.Path
import com.duvarkagidi.canli.scene.QuadChain
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.SkyPalette.Companion.clamp01
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.multiply
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import com.duvarkagidi.canli.scene.city.Boat
import com.duvarkagidi.canli.scene.city.CityScene
import com.duvarkagidi.canli.scene.city.CityDetail
import com.duvarkagidi.canli.scene.city.CityShapes
import com.duvarkagidi.canli.scene.city.Grove
import com.duvarkagidi.canli.scene.city.HouseRow
import com.duvarkagidi.canli.scene.city.WindowLights
import com.duvarkagidi.canli.scene.effects.BigGull
import com.duvarkagidi.canli.scene.effects.Dolphin
import com.duvarkagidi.canli.scene.effects.Fireworks
import com.duvarkagidi.canli.scene.effects.Surprise
import java.util.Random
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * İstanbul Boğazı, Üsküdar sahilinden Avrupa yakasına bakış:
 * karşıda soldan sağa Topkapı, Ayasofya, Sultanahmet, Galata Kulesi ve Beyoğlu;
 * önünde iki kıyıya basan Boğaz Köprüsü (BosphorusBridge), altından geçen
 * yük gemisi (PassingShip), suda Kız Kulesi ve vapur, önde lambalı sahil.
 */
class IstanbulScene : CityScene() {
    override val waterTint: Int = Color.rgb(196, 224, 234)
    override val seed = 1453L
    override val surprise = Surprise(floatArrayOf(9f, 7f, 18f, Fireworks.DURATION), intArrayOf(Surprise.DAY, Surprise.DAY, Surprise.DAY, Surprise.NIGHT), 1453L)
    private val dolphinA = Dolphin(); private val thief = BigGull()
    override val skylineColor = EURO_LAND
    override val groundColor = QUAY
    override val metalColor = METAL
    override val lampFractions = floatArrayOf(0.1f, 0.42f, 0.74f)

    private val ferryDark = Path()
    private val ferryWhite = Path()
    private val ferryChimney = Path()
    private val ferryChimneyTop = Path()
    private val ferryWindows = Path()
    override val boat = Boat(
        arrayOf(ferryDark, ferryWhite, ferryChimney, ferryChimneyTop, ferryWindows),
        intArrayOf(FERRY_DARK, FERRY_WHITE, FERRY_CHIMNEY, FERRY_DARK, WINDOW_DARK), 4)

    // Avrupa yakası
    private val euroChain = QuadChain(7)
    private val euroLand = Path()
    // Yamaçta arkadan öne üç sıra ev
    private val euroRows = Array(3) { HouseRow(EURO_TONES, EURO_ROOF) }
    private val euroGrove = Grove()
    private val levent = Path()
    private val leventShade = Path()
    private val leventLights = WindowLights(4)
    // Kubbe ve cephelerin gölgesi ile parlaması
    private val monShade = Path()
    private val monLight = Path()
    private val topkapiTrees = Path()
    private val sophiaStone = Path()
    private val sophiaLead = Path()
    private val blueStone = Path()
    private val blueLead = Path()
    private val mosqueWindows = Path()
    private val galataStone = Path()
    private val galataRoof = Path()
    private val galataWindows = Path()

    // Köprü, gemi ve köprü ayaklarının bastığı iki kıyı
    private val bridge = BosphorusBridge()
    private val ship = PassingShip()
    private val leftChain = QuadChain(2)
    private val rightChain = QuadChain(2)
    private val shores = Path()
    private val shoreGroveBack = Grove()
    private val shoreHousesBack = HouseRow(YALI_TONES, ROOF)
    private val shoreGroveMid = Grove()
    private val yali = HouseRow(YALI_TONES, ROOF)
    private val shoreGroveFront = Grove()
    private val shoreLawn = Path()
    private val quayWall = Path()
    private val quayFoot = Path()

    // Kız Kulesi
    private val kizRock = Path()
    private val kizStone = Path()
    private val kizRoof = Path()
    private val kizWindows = Path()
    private val kizShade = Path()
    private val kizFoam = Path()
    private var kizBase = 0f
    private val simit = SimitCart()

    override fun buildCity(rnd: Random) {
        buildEurope(rnd)
        bridge.build(this)
        buildShores(rnd)
        buildKizKulesi()
        ship.build(this)
        IstanbulShapes.buildFerry(ferryDark, ferryWhite, ferryChimney, ferryChimneyTop, ferryWindows)
        // Vapur köprünün önünde, kıyıların arkasından çıkarak geçer
        boat.place(this, horizonY + (waterBottom - horizonY) * 0.66f, minDim * 0.2f, 75f, 0.55f)
        mountainTopY = bridge.topY - minDim * 0.02f
        // Sahilde simitçi arabası ve bankta uyuyan kedi
        simit.build(width * (if (portrait) 0.80f else 0.795f), waterBottom + (height - waterBottom) * (if (portrait) 0.30f else 0.42f),
            width * (if (portrait) 0.22f else 0.215f), minDim)
        // Sahilde iki büyük ağaç
        trees.add(width * 0.02f, height * 0.985f, minDim * 0.40f, false, FRONT_TREES)
        trees.add(width * 0.985f, height * 0.995f, minDim * 0.36f, false, FRONT_TREES)
    }

    private fun buildEurope(rnd: Random) {
        val w = width; val hz = horizonY; val md = minDim
        euroChain.start(0f, hz - hy(0.030f))
        euroChain.quad(w * 0.05f, hz - hy(0.044f), w * 0.10f, hz - hy(0.038f))   // Sarayburnu
        euroChain.quad(w * 0.20f, hz - hy(0.032f), w * 0.30f, hz - hy(0.040f))   // Sultanahmet tepesi
        euroChain.quad(w * 0.40f, hz - hy(0.046f), w * 0.46f, hz - hy(0.020f))   // Haliç'e iniş
        euroChain.quad(w * 0.50f, hz - hy(0.010f), w * 0.54f, hz - hy(0.030f))
        euroChain.quad(w * 0.58f, hz - hy(0.054f), w * 0.66f, hz - hy(0.042f))   // Galata sırtı
        euroChain.quad(w * 0.76f, hz - hy(0.030f), w * 0.86f, hz - hy(0.030f))
        euroChain.quad(w * 0.94f, hz - hy(0.030f), w, hz - hy(0.034f))
        euroLand.reset()
        euroChain.appendTo(euroLand)
        euroLand.lineTo(w, hz + 2f); euroLand.lineTo(0f, hz + 2f); euroLand.close()

        // Topkapı'nın ağaçları
        topkapiTrees.reset()
        var x = 0f
        while (x < w * 0.11f) {
            topkapiTrees.addCircle(x, euroChain.yAt(x) + md * 0.004f, md * (0.008f + rnd.nextFloat() * 0.006f), Path.Direction.CW)
            x += md * 0.01f
        }
        // Adalet Kulesi
        val ax = w * 0.075f
        val ab = euroChain.yAt(ax)
        topkapiTrees.addRect(ax - md * 0.005f, ab - hy(0.035f), ax + md * 0.005f, ab + 2f, Path.Direction.CW)
        CityShapes.addTriangle(topkapiTrees, ax - md * 0.007f, ab - hy(0.035f), ax, ab - hy(0.05f), ax + md * 0.007f, ab - hy(0.035f))

        // Ufukta, pus içinde Levent'in kuleleri
        levent.reset(); leventShade.reset(); leventLights.reset()
        for (i in 0 until 13) {
            val lx = w * (0.655f + 0.0265f * i + rnd.nextFloat() * 0.012f); val lw = md * (0.010f + rnd.nextFloat() * 0.010f)
            val lh = hy(0.042f + 0.034f * sin(3.1416f * (i + 1) / 14f) + rnd.nextFloat() * 0.018f)
            levent.addRect(lx, hz - lh, lx + lw, hz, Path.Direction.CW)
            if (i % 3 == 0) levent.addRect(lx + lw * 0.42f, hz - lh - md * 0.016f, lx + lw * 0.58f, hz - lh, Path.Direction.CW)
            CityDetail.rectShade(leventShade, lx, hz - lh, lx + lw, hz)
            leventLights.addGrid(lx, hz - lh, lx + lw, hz - hy(0.03f), md * 0.0042f, md * 0.0055f, rnd, 0.45f)
        }

        // Yamaçlarda sıra sıra evler; Beyoğlu daha sık ve yüksek
        val fill = Path()
        euroGrove.reset()
        for (row in 0..2) {
            val hr = euroRows[row]; hr.reset()
            x = w * 0.095f
            while (x < w) {
                val beyoglu = x > w * 0.47f && x < w * 0.74f
                val bw = md * (0.0105f + rnd.nextFloat() * 0.0105f)
                val top = euroChain.yAt(x + bw / 2)
                val by = hz + (top - hz) * (0.74f - 0.35f * row) + hy(0.002f) * rnd.nextFloat()
                val bh = hy(if (beyoglu) 0.013f + rnd.nextFloat() * 0.014f else 0.0065f + rnd.nextFloat() * 0.0065f)
                val gap = rnd.nextFloat()
                if (gap < (if (beyoglu) 0.04f else 0.16f)) {
                    euroGrove.clump(x + bw / 2, by, bw * 0.55f, rnd); x += bw; continue
                }
                hr.add(x, by, bw * 0.96f, bh, if (rnd.nextFloat() < 0.62f) bw * 0.24f else 0f, if (bw > md * 0.015f) 3 else 2,
                    (bh / (md * 0.0068f)).toInt().coerceIn(1, 5), rnd, down = hz - by + 1f)
                fill.addRect(x, by - bh, x + bw * 0.96f, hz + 1f, Path.Direction.CW)
                x += bw
            }
        }

        // Ayasofya ve Sultanahmet
        sophiaStone.reset(); sophiaLead.reset(); blueStone.reset(); blueLead.reset(); mosqueWindows.reset()
        val sx = w * 0.17f
        IstanbulShapes.addHagiaSophia(sophiaStone, sophiaLead, mosqueWindows, sx, euroChain.yAt(sx) + hy(0.004f), md * 0.042f)
        val bx = w * 0.34f
        IstanbulShapes.addMosque(blueStone, blueLead, mosqueWindows, bx, euroChain.yAt(bx) + hy(0.004f),
            md * 0.034f, 6, md * 0.15f)

        // Işık soldan: kubbelerin, gövdelerin ve minarelerin sağı gölgeli
        monShade.reset(); monLight.reset()
        run {
            val u = md * 0.034f; val b0 = euroChain.yAt(bx) + hy(0.004f)
            CityDetail.rectShade(monShade, bx - 2.6f * u, b0 - 0.45f * u, bx + 2.6f * u, b0, 0.18f)
            CityDetail.rectShade(monShade, bx - 1.7f * u, b0 - 1.15f * u, bx + 1.7f * u, b0 - 0.45f * u, 0.24f)
            CityDetail.rectShade(monShade, bx - u, b0 - 1.45f * u, bx + u, b0 - 1.15f * u, 0.28f)
            for (q in floatArrayOf(-1.05f, 1.05f)) { CityDetail.domeShade(monShade, bx + q * u, b0 - 1.15f * u, 0.62f * u, 0.62f * u); CityDetail.domeLight(monLight, bx + q * u, b0 - 1.15f * u, 0.62f * u, 0.62f * u) }
            CityDetail.domeShade(monShade, bx, b0 - 1.45f * u, u, u); CityDetail.domeLight(monLight, bx, b0 - 1.45f * u, u, u)
            for (q in floatArrayOf(-3.15f, -2.55f, -1.95f, 1.95f, 2.55f, 3.15f)) {
                val mh = md * 0.15f * (if (abs(q) < 2f) 1f else if (abs(q) > 3f) 0.78f else 0.86f)
                monShade.addRect(bx + q * u + 0.01f * u, b0 - mh, bx + q * u + 0.085f * u, b0, Path.Direction.CW)
            }
            val v = md * 0.042f; val c0 = euroChain.yAt(sx) + hy(0.004f)
            CityDetail.rectShade(monShade, sx - 1.5f * v, c0 - v, sx + 1.5f * v, c0, 0.22f)
            CityDetail.rectShade(monShade, sx - 1.3f * v, c0 - 1.42f * v, sx - 0.86f * v, c0 - v, 0.4f)
            CityDetail.rectShade(monShade, sx + 0.86f * v, c0 - 1.42f * v, sx + 1.3f * v, c0 - v, 0.4f)
            CityDetail.domeShade(monShade, sx, c0 - 1.33f * v, 0.86f * v, 0.56f * v); CityDetail.domeLight(monLight, sx, c0 - 1.33f * v, 0.86f * v, 0.56f * v)
            for (q in floatArrayOf(-2.15f, -1.75f, 1.75f, 2.15f)) {
                val out = abs(q) > 2f; val hw = (if (out) 0.13f else 0.09f) * v
                monShade.addRect(sx + q * v + hw * 0.1f, c0 - (if (out) 2.5f else 2.8f) * v, sx + q * v + hw, c0, Path.Direction.CW)
            }
        }

        // Galata Kulesi: Beyoğlu sırtında, binaların üstünde belirgin
        val gx = w * 0.58f
        val gb = euroChain.yAt(gx) + hy(0.002f)
        val gw = md * 0.028f
        val gh = md * 0.10f
        galataStone.reset(); galataRoof.reset(); galataWindows.reset()
        galataStone.addRect(gx - gw / 2, gb - gh, gx + gw / 2, gb, Path.Direction.CW)
        galataStone.addRect(gx - gw * 0.62f, gb - gh - md * 0.006f, gx + gw * 0.62f, gb - gh, Path.Direction.CW)
        galataStone.addRect(gx - gw * 0.46f, gb - gh - md * 0.02f, gx + gw * 0.46f, gb - gh - md * 0.005f, Path.Direction.CW)
        CityShapes.addTriangle(galataRoof, gx - gw * 0.55f, gb - gh - md * 0.019f, gx, gb - gh - md * 0.058f,
            gx + gw * 0.55f, gb - gh - md * 0.019f)
        galataRoof.addRect(gx - md * 0.001f, gb - gh - md * 0.068f, gx + md * 0.001f, gb - gh - md * 0.055f, Path.Direction.CW)
        for (row in 0 until 3) {
            val y = gb - gh * (0.25f + row * 0.25f)
            for (col in -1..1) {
                val wx = gx + col * gw * 0.3f
                galataWindows.addRect(wx - gw * 0.07f, y - md * 0.007f, wx + gw * 0.07f, y, Path.Direction.CW)
            }
        }
        for (col in 0 until 4) {
            val wx = gx - gw * 0.3f + col * gw * 0.2f
            galataWindows.addRect(wx - gw * 0.05f, gb - gh - md * 0.017f, wx + gw * 0.05f, gb - gh - md * 0.008f, Path.Direction.CW)
        }

        CityDetail.rectShade(monShade, gx - gw / 2, gb - gh, gx + gw / 2, gb, 0.36f)
        CityDetail.rectShade(monShade, gx - gw * 0.46f, gb - gh - md * 0.02f, gx + gw * 0.46f, gb - gh - md * 0.006f, 0.36f)
        CityShapes.addTriangle(monShade, gx, gb - gh - md * 0.058f, gx + gw * 0.55f, gb - gh - md * 0.019f, gx + gw * 0.10f, gb - gh - md * 0.019f)

        skyline.addPath(euroLand)
        skyline.addPath(fill)
        skyline.addPath(topkapiTrees)
        skyline.addPath(sophiaStone); skyline.addPath(sophiaLead)
        skyline.addPath(blueStone); skyline.addPath(blueLead)
        skyline.addPath(galataStone); skyline.addPath(galataRoof)
    }

    /** Köprü kulelerinin bastığı iki kıyı: kenarlardan bize doğru kıvrılan burunlar. */
    private fun buildShores(rnd: Random) {
        val w = width; val h = height; val md = minDim
        val fy = bridge.footY
        val inset = if (portrait) w * 0.07f else w * 0.06f
        val xiL = bridge.leftX + inset
        val xiR = bridge.rightX - inset
        shores.reset(); shoreLawn.reset(); quayWall.reset(); quayFoot.reset()
        shoreGroveBack.reset(); shoreHousesBack.reset(); shoreGroveMid.reset(); yali.reset(); shoreGroveFront.reset()

        leftChain.start(xiL, fy + h * 0.002f)
        leftChain.quad(xiL * 0.6f, fy - h * 0.03f, 0f, fy - h * 0.038f)
        leftChain.appendTo(shores)
        shores.lineTo(0f, waterBottom)
        shores.lineTo(xiL * 0.25f, waterBottom)
        shores.quadTo(xiL * 0.8f, fy + (waterBottom - fy) * 0.5f, xiL, fy + h * 0.002f)
        shores.close()

        rightChain.start(xiR, fy + h * 0.002f)
        rightChain.quad(xiR + (w - xiR) * 0.4f, fy - h * 0.03f, w, fy - h * 0.038f)
        rightChain.appendTo(shores)
        shores.lineTo(w, waterBottom)
        shores.lineTo(w - (w - xiR) * 0.25f, waterBottom)
        shores.quadTo(xiR + (w - xiR) * 0.2f, fy + (waterBottom - fy) * 0.5f, xiR, fy + h * 0.002f)
        shores.close()

        // Su kenarı eğrileri: t = 0 önde (bize yakın), 1 burnun ucunda
        fun edgeX(left: Boolean, t: Float): Float {
            val m = 1 - t
            return if (left) m * m * xiL * 0.25f + 2 * m * t * xiL * 0.8f + t * t * xiL
            else m * m * (w - (w - xiR) * 0.25f) + 2 * m * t * (xiR + (w - xiR) * 0.2f) + t * t * xiR
        }
        fun edgeY(t: Float): Float { val m = 1 - t; return m * m * waterBottom + 2 * m * t * (fy + (waterBottom - fy) * 0.5f) + t * t * (fy + h * 0.002f) }
        for (side in 0..1) {
            val left = side == 0; val o = if (left) -1f else 1f     // karaya doğru yön
            // Rıhtım duvarı ve suya değen koyu taban
            val n = 24
            for (k in 0..n) { val t = k / n.toFloat(); val x = edgeX(left, t); val y = edgeY(t); if (k == 0) { quayWall.moveTo(x, y); quayFoot.moveTo(x, y + md * 0.006f) } else { quayWall.lineTo(x, y); quayFoot.lineTo(x, y + md * 0.006f) } }
            // Kıyı boyunca açık çimen şeridi
            shoreLawn.moveTo(edgeX(left, 0f), edgeY(0f))
            for (k in 1..n) { val t = k / n.toFloat(); shoreLawn.lineTo(edgeX(left, t), edgeY(t)) }
            for (k in n downTo 0) { val t = k / n.toFloat(); shoreLawn.lineTo(edgeX(left, t) + o * md * (0.012f + 0.050f * (1 - t)), edgeY(t) - md * 0.004f) }
            shoreLawn.close()

            val chain = if (left) leftChain else rightChain
            val from = if (left) -md * 0.02f else xiR + md * 0.012f
            val to = if (left) xiL - md * 0.012f else w + md * 0.02f
            val towerX = if (left) bridge.leftX else bridge.rightX
            fun clear(x: Float) = abs(x - towerX) > md * 0.034f
            // Sırtta koru: iki sıra ağaç, aralarında serviler
            var x = from
            while (x < to) {
                val e = chain.yAt(x.coerceIn(0f, w)); val edge = clamp01(minOf(x - from, to - x) / (md * 0.06f)).let { if (left) clamp01((to - x) / (md * 0.07f)) else clamp01((x - from) / (md * 0.07f)) }
                shoreGroveBack.clump(x, e + md * 0.004f, md * (0.013f + 0.010f * edge + rnd.nextFloat() * 0.006f), rnd)
                if (rnd.nextFloat() < 0.16f) shoreGroveBack.cypress(x + md * 0.008f, e + md * 0.004f, md * (0.040f + rnd.nextFloat() * 0.018f))
                x += md * 0.017f
            }
            // Arka sıra evler
            x = from + md * 0.01f
            while (x < to - md * 0.02f) {
                val hw = md * (0.020f + rnd.nextFloat() * 0.010f)
                if (rnd.nextFloat() < 0.72f && clear(x + hw / 2)) {
                    val e = chain.yAt((x + hw / 2).coerceIn(0f, w)) + md * 0.010f; val hh = hw * (0.80f + rnd.nextFloat() * 0.35f)
                    shoreHousesBack.add(x, e, hw, hh, hw * 0.30f, 2, 2, rnd)
                } else shoreGroveMid.clump(x + hw / 2, chain.yAt((x + hw / 2).coerceIn(0f, w)) + md * 0.012f, md * 0.013f, rnd)
                x += hw + md * 0.005f
            }
            // Yamaçta seyrek ağaçlar, su kenarında büyüyen yalılar (perspektif)
            var t = 0.90f
            while (t > 0.05f) {
                val z = 1f - t; val ex = edgeX(left, t); val ey = edgeY(t)
                val hw = md * (0.026f + 0.060f * z)
                val hx = if (left) ex - hw - md * 0.010f else ex + md * 0.010f
                val rr = rnd.nextFloat()
                if (rr < 0.70f && (abs(hx + hw / 2 - towerX) > md * 0.03f + hw / 2) && hx + hw > 0f && hx < w) {
                    yali.add(hx, ey - md * 0.003f, hw, hw * (0.62f + rnd.nextFloat() * 0.22f), hw * 0.24f, 4, 2, rnd, hw * 0.022f)
                    if (hx + (if (left) 0f else hw) in 0f..w) shoreGroveMid.clump(if (left) hx - hw * 0.12f else hx + hw * 1.12f, ey - md * 0.004f, hw * 0.34f, rnd)
                } else shoreGroveFront.clump(ex + o * hw * 0.6f, ey - md * 0.002f, hw * 0.40f, rnd)
                // Kıyının içlerini dolduran koru
                var q = 1.9f
                while (q < 6f) { val tx = ex + o * hw * q; if (tx < -hw || tx > w + hw) break
                    if (abs(tx - towerX) > md * 0.045f) shoreGroveMid.clump(tx, ey - md * 0.012f * q * 0.5f, hw * (0.30f + rnd.nextFloat() * 0.12f), rnd); q += 0.75f + rnd.nextFloat() * 0.5f }
                t -= 0.085f + 0.05f * z
            }
        }
    }

    private fun buildKizKulesi() {
        val u = minDim * 0.05f
        val x = width * (if (portrait) 0.33f else 0.36f)
        kizBase = maxOf(horizonY + (waterBottom - horizonY) * 0.47f, bridge.footY + height * 0.025f)
        val b = kizBase
        kizRock.reset(); kizStone.reset(); kizRoof.reset(); kizWindows.reset(); kizShade.reset(); kizFoam.reset()
        kizRock.addOval(x - 1.95f * u, b - 0.32f * u, x + 2.15f * u, b + 0.22f * u, Path.Direction.CW)
        kizStone.addRect(x - 1.2f * u, b - 0.85f * u, x + 1.3f * u, b - 0.24f * u, Path.Direction.CW)
        kizRoof.addRect(x - 1.27f * u, b - 0.95f * u, x + 1.37f * u, b - 0.84f * u, Path.Direction.CW)
        kizStone.addRect(x - 0.32f * u, b - 2.3f * u, x + 0.32f * u, b - 0.84f * u, Path.Direction.CW)
        kizStone.addRect(x - 0.42f * u, b - 2.36f * u, x + 0.42f * u, b - 2.26f * u, Path.Direction.CW)
        kizStone.addRect(x - 0.24f * u, b - 2.7f * u, x + 0.24f * u, b - 2.35f * u, Path.Direction.CW)
        CityShapes.addTriangle(kizRoof, x - 0.3f * u, b - 2.69f * u, x, b - 3.35f * u, x + 0.3f * u, b - 2.69f * u)
        kizRoof.addRect(x - 0.02f * u, b - 3.6f * u, x + 0.02f * u, b - 3.3f * u, Path.Direction.CW)
        kizWindows.addRect(x - 0.08f * u, b - 1.9f * u, x + 0.08f * u, b - 1.65f * u, Path.Direction.CW)
        kizWindows.addRect(x - 0.08f * u, b - 1.4f * u, x + 0.08f * u, b - 1.15f * u, Path.Direction.CW)
        kizWindows.addRect(x - 0.12f * u, b - 2.62f * u, x + 0.12f * u, b - 2.45f * u, Path.Direction.CW)
        for (i in 0 until 4) {
            val wx = x - 0.95f * u + i * 0.62f * u
            if (abs(wx + 0.07f * u - x) < 0.45f * u) continue
            kizWindows.addRect(wx, b - 0.66f * u, wx + 0.15f * u, b - 0.44f * u, Path.Direction.CW)
        }
        CityDetail.rectShade(kizShade, x - 1.2f * u, b - 0.85f * u, x + 1.3f * u, b - 0.24f * u, 0.22f)
        CityDetail.rectShade(kizShade, x - 0.32f * u, b - 2.26f * u, x + 0.32f * u, b - 0.95f * u, 0.36f)
        CityDetail.rectShade(kizShade, x - 0.24f * u, b - 2.7f * u, x + 0.24f * u, b - 2.36f * u, 0.36f)
        kizShade.addRect(x - 0.32f * u, b - 2.26f * u, x + 0.32f * u, b - 2.18f * u, Path.Direction.CW)
        kizShade.addRect(x - 1.2f * u, b - 0.84f * u, x + 1.3f * u, b - 0.78f * u, Path.Direction.CW)
        CityShapes.addTriangle(kizShade, x, b - 3.35f * u, x + 0.3f * u, b - 2.69f * u, x + 0.05f * u, b - 2.69f * u)
        // Kayalar ve çevresindeki köpük
        for (i in 0 until 11) { val rx = x + (-1.75f + i * 0.37f) * u; kizRock.addOval(rx - 0.24f * u, b - (0.10f + 0.05f * (i % 3)) * u, rx + 0.24f * u, b + 0.16f * u, Path.Direction.CW) }
        kizFoam.addOval(x - 2.05f * u, b + 0.02f * u, x + 2.25f * u, b + 0.22f * u, Path.Direction.CW)
    }

    // ---------------- Çizim ----------------

    override val splitBack = true

    override fun drawBackStatic1(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit
        drawCityGlow(c)
        fill.color = pal.shade(LEVENT, 0.66f); canvas.drawPath(levent, fill)
        fill.color = CityDetail.shade(c, 0.30f); canvas.drawPath(leventShade, fill)
        leventLights.draw(c, withAlpha(pal.shade(WINDOW_DARK, 0.6f), 0.12f), alpha = 0.55f)
        fill.color = pal.shade(EURO_LAND, 0.36f)
        canvas.drawPath(euroLand, fill)
        fill.color = pal.shade(TREE_FAR, 0.34f)
        canvas.drawPath(topkapiTrees, fill)
        euroRows[0].draw(c, 0.38f, 0.30f)
        // Camiler ve Galata gece ışıklandırılır
        fill.color = lerpColor(pal.shade(SOPHIA, 0.28f), FLOOD, lit * 0.55f)
        canvas.drawPath(sophiaStone, fill)
        fill.color = lerpColor(pal.shade(LEAD, 0.28f), multiply(FLOOD, LEAD_LIT), lit * 0.5f)
        canvas.drawPath(sophiaLead, fill)
        fill.color = lerpColor(pal.shade(BLUE_MOSQUE, 0.28f), FLOOD, lit * 0.55f)
        canvas.drawPath(blueStone, fill)
        fill.color = lerpColor(pal.shade(LEAD_BLUE, 0.28f), multiply(FLOOD, LEAD_LIT), lit * 0.5f)
        canvas.drawPath(blueLead, fill)
        fill.color = lerpColor(pal.shade(WINDOW_DARK, 0.28f), WINDOW_LIT, lit * 0.8f)
        canvas.drawPath(mosqueWindows, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.5f)
            canvas.drawPath(sophiaLead, fill)
            canvas.drawPath(blueLead, fill)
        }
        fill.color = lerpColor(pal.shade(GALATA, 0.26f), FLOOD, lit * 0.55f)
        canvas.drawPath(galataStone, fill)
        fill.color = lerpColor(pal.shade(LEAD, 0.26f), multiply(FLOOD, LEAD_LIT), lit * 0.45f)
        canvas.drawPath(galataRoof, fill)
        fill.color = lerpColor(pal.shade(WINDOW_DARK, 0.26f), WINDOW_LIT, lit * 0.8f)
        canvas.drawPath(galataWindows, fill)
        fill.color = CityDetail.shade(c, 0.85f); canvas.drawPath(monShade, fill)
        fill.color = withAlpha(pal.shade(0xFFFFFFFF.toInt(), 0.2f), 0.20f); canvas.drawPath(monLight, fill)
        // Öndeki sıralar anıtların eteğini örter
        euroRows[1].draw(c, 0.32f, 0.38f)
        euroGrove.draw(c, 0.32f)
        euroRows[2].draw(c, 0.26f, 0.45f)
        c.fog(0)
    }

    override fun drawBackMoving1(c: SceneContext) {
        if (surprise.id == FLOCK) drawFlock(c) else if (surprise.id == FIREWORKS) drawFireworks(c, 0.22f, 0.78f)
        gulls.draw(c, minDim)
    }

    override fun updateCity(c: SceneContext) {
        bridge.update(c)
        ship.update(c)
    }

    override fun drawReflectionMoving(c: SceneContext) { ship.drawReflection(c); super.drawReflectionMoving(c) }

    override fun drawExtraReflection(c: SceneContext) {
        val canvas = c.canvas
        bridge.drawReflection(c)
        canvas.save()
        canvas.scale(1f, -1f, 0f, kizBase)
        c.fill.color = withAlpha(kizStoneColor(c), 0.4f)
        canvas.drawPath(kizStone, c.fill)
        c.fill.color = withAlpha(kizRoofColor(c), 0.4f)
        canvas.drawPath(kizRoof, c.fill)
        canvas.restore()
    }

    override fun drawOnWater(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill

        // Vapur kıyıların arkasından çıkar
        boat.draw(c, 0.15f)

        // Köprü ayaklarının bastığı kıyılar: hareketsiz oldukları için masaüstünde önbelleğe alınır
        val fc = c.frontCache
        if (fc != null && c.blend.fog < 0.01f) {
            fc.draw(c, width.toInt(), height.toInt(), "ist:${c.cacheKey}:${(c.blend.overcast * 50).toInt()}") { drawShores(c) }
        } else drawShores(c)

        // Gemi köprünün arkasındaysa önce gemi, sonra köprü
        val shipBehind = ship.y < bridge.footY
        if (shipBehind) ship.draw(c)
        bridge.draw(c)
        // Köprünün önündekiler uzaktan yakına: gemi ve Kız Kulesi
        if (!shipBehind && ship.y < kizBase) ship.draw(c)
        drawKizKulesi(c)
        if (!shipBehind && ship.y >= kizBase) ship.draw(c)
        if (surprise.id == DOLPHINS) drawDolphins(c)
    }

    /** İki yunus art arda sıçrayarak Boğaz'dan geçer; biri takla atar. */
    private fun drawDolphins(c: SceneContext) {
        val md = minDim; val d = surprise.dir; val tm = surprise.time; val sz = md * 0.082f
        val y = horizonY + (waterBottom - horizonY) * 0.80f; val x0 = width * 0.5f - d * minOf(width * 0.15f, md * 0.24f); val hop = sz * 2.7f
        for (n in 0..1) for (j in 0..2) {
            val p = (tm - n * 0.55f - j * 2.35f - 0.2f) / 1.7f
            if (p > 0f && p < 1.4f) dolphinA.leap(c, x0 + d * (hop * j - n * sz * 1.5f), y + n * md * 0.018f, sz * (1f - 0.12f * n), d, p, n == 0 && j == 1, width)
        }
    }

    /** Martı dalışa geçer, arabadan bir simit kapıp kaçar. */
    private fun drawThief(c: SceneContext) {
        val md = minDim; val p = surprise.p; val sx = simit.simitX; val sy = simit.simitY; val grab = 0.46f; val s = md * 0.088f
        val x: Float; val y: Float
        if (p < grab) { val q = p / grab; val e = q * q * (3f - 2f * q); x = sx + md * 0.62f * (1f - q); y = sy - md * 0.44f * (1f - e) }
        else { val q = (p - grab) / (1f - grab); x = sx - (sx + md * 0.25f) * (0.35f * q + 0.65f * q * q); y = sy - md * 0.52f * q * (0.5f + 0.5f * q) }
        val near = kotlin.math.exp(-((p - grab) / 0.07f) * ((p - grab) / 0.07f))
        val flap = sin(c.t * (11f + 8f * near)) * (if (p < grab * 0.75f) 0.35f else 1f) + (if (p < grab * 0.75f) 0.55f else 0.1f)
        thief.draw(c, x + s * 0.6f, y, s, -1f, if (p < grab) 22f * (1f - near) else -16f * (1f - near), flap, p > grab)
    }

    private fun drawShores(c: SceneContext) {
        val canvas = c.canvas; val pal = c.pal; val fill = c.fill; val md = minDim
        c.stroke.color = pal.shade(QUAY_FOOT, 0.12f); c.stroke.strokeWidth = md * 0.010f
        canvas.drawPath(quayFoot, c.stroke)
        shoreGroveBack.draw(c, 0.20f)
        fill.color = pal.shade(SHORE, 0.12f); canvas.drawPath(shores, fill)
        fill.color = pal.shade(LAWN, 0.10f); canvas.drawPath(shoreLawn, fill)
        if (c.frost > 0f) { fill.color = withAlpha(c.frostColor, c.frost * 0.3f); canvas.drawPath(shores, fill) }
        shoreHousesBack.draw(c, 0.14f)
        shoreGroveMid.draw(c, 0.11f)
        c.stroke.color = pal.shade(QUAY_STONE, 0.08f); c.stroke.strokeWidth = md * 0.0065f
        canvas.drawPath(quayWall, c.stroke)
        yali.draw(c, 0.08f, 0.75f)
        shoreGroveFront.draw(c, 0.07f)
    }

    override fun drawFront(c: SceneContext) {
        c.fog(2)
        promenade.draw(c, groundColor, metalColor)
        simit.draw(c)
        if (surprise.id == THIEF) drawThief(c)
        trees.draw(c, FRONT_TREES, 0f)
    }

    private fun drawKizKulesi(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        fill.color = withAlpha(pal.shade(0xFFFFFFFF.toInt(), 0.1f), 0.30f + 0.08f * sin(c.t * 1.2f)); canvas.drawPath(kizFoam, fill)
        fill.color = pal.shade(ROCK, 0.15f); canvas.drawPath(kizRock, fill)
        fill.color = kizStoneColor(c); canvas.drawPath(kizStone, fill)
        fill.color = kizRoofColor(c); canvas.drawPath(kizRoof, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.45f)
            canvas.drawPath(kizRoof, fill)
        }
        fill.color = CityDetail.shade(c, 1f); canvas.drawPath(kizShade, fill)
        fill.color = lerpColor(pal.shade(WINDOW_DARK, 0.15f), WINDOW_LIT, c.nightLit)
        canvas.drawPath(kizWindows, fill)
    }

    private fun kizStoneColor(c: SceneContext) =
        lerpColor(c.pal.shade(KIZ_STONE, 0.15f), FLOOD, c.nightLit * 0.5f)

    private fun kizRoofColor(c: SceneContext) =
        lerpColor(c.pal.shade(LEAD, 0.15f), multiply(FLOOD, LEAD), clamp01(c.nightLit * 0.45f))

    private companion object {
        const val DOLPHINS = 0; const val THIEF = 1; const val FLOCK = 2; const val FIREWORKS = 3

        val EURO_LAND = 0xFF7D8A76.toInt()
        val EURO_TONES = intArrayOf(0xFFE9DEC8.toInt(), 0xFFDCC09A.toInt(), 0xFFD8AB94.toInt(), 0xFFEFEBE2.toInt(), 0xFFC4CACD.toInt())
        val EURO_ROOF = 0xFFB4694F.toInt()
        val LEVENT = 0xFF8FA3B5.toInt()
        val YALI_TONES = intArrayOf(0xFFF3EDE0.toInt(), 0xFFC9574A.toInt(), 0xFFE7C27C.toInt(), 0xFF8FB3B5.toInt(), 0xFFE3A78C.toInt(), 0xFFF6F2EA.toInt())
        val LAWN = 0xFF87A063.toInt()
        val QUAY_STONE = 0xFFC9BFAE.toInt()
        val QUAY_FOOT = 0xFF4A5A5E.toInt()
        val TREE_FAR = 0xFF56715A.toInt()
        val SOPHIA = 0xFFD9A28E.toInt()
        val BLUE_MOSQUE = 0xFFD6D0C6.toInt()
        val LEAD = 0xFF7E8894.toInt()
        val LEAD_BLUE = 0xFF76869A.toInt()
        val LEAD_LIT = 0xFFB8BEC6.toInt()
        val GALATA = 0xFFC4B49C.toInt()
        val SHORE = 0xFF5F7A50.toInt()
        val ROOF = 0xFFA0523F.toInt()
        val KIZ_STONE = 0xFFE3D7C3.toInt()
        val ROCK = 0xFF5D5A55.toInt()
        val FERRY_DARK = 0xFF2E3640.toInt()
        val FERRY_WHITE = 0xFFF1F1EC.toInt()
        val FERRY_CHIMNEY = 0xFFE8D9B0.toInt()
        val QUAY = 0xFF8C8276.toInt()
        val METAL = 0xFF3A3F46.toInt()
        val WINDOW_DARK = 0xFF3A4450.toInt()
        val WINDOW_LIT = 0xFFFFCF7A.toInt()
        val FLOOD = 0xFFF0D2A0.toInt()
    }
}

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
import com.duvarkagidi.canli.scene.city.CityShapes
import com.duvarkagidi.canli.scene.city.WindowLights
import java.util.Random
import kotlin.math.abs

/**
 * İstanbul Boğazı, Üsküdar sahilinden Avrupa yakasına bakış:
 * karşıda soldan sağa Topkapı, Ayasofya, Sultanahmet, Galata Kulesi ve Beyoğlu;
 * önünde iki kıyıya basan Boğaz Köprüsü (BosphorusBridge), altından geçen
 * yük gemisi (PassingShip), suda Kız Kulesi ve vapur, önde lambalı sahil.
 */
class IstanbulScene : CityScene() {
    override val waterTint: Int = Color.rgb(196, 224, 234)
    override val seed = 1453L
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
    private val euroBuildings = Path()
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
    private val shoreHouses = Path()
    private val shoreRoofs = Path()
    private val shoreWindows = WindowLights(4)

    // Kız Kulesi
    private val kizRock = Path()
    private val kizStone = Path()
    private val kizRoof = Path()
    private val kizWindows = Path()
    private var kizBase = 0f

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
        // Sahilde iki büyük ağaç
        trees.add(width * 0.015f, height, minDim * 0.34f, false, FRONT_TREES)
        trees.add(width * 0.985f, height, minDim * 0.30f, false, FRONT_TREES)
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

        // Kıyıda ve yamaçlarda binalar; Beyoğlu daha yüksek
        euroBuildings.reset()
        x = w * 0.08f
        while (x < w) {
            val bw = md * (0.008f + rnd.nextFloat() * 0.012f)
            val beyoglu = x > w * 0.47f && x < w * 0.72f
            val top = euroChain.yAt(x)
            val bh = hy(if (beyoglu) 0.012f + rnd.nextFloat() * 0.02f else 0.004f + rnd.nextFloat() * 0.01f)
            val by = hz + (top - hz) * rnd.nextFloat() * 0.8f
            euroBuildings.addRect(x, by - bh, x + bw * 0.9f, hz + 1f, Path.Direction.CW)
            if (rnd.nextFloat() < 0.7f) windows.addGrid(x, by - bh, x + bw * 0.9f, hz - 2f, md * 0.006f, hy(0.006f), rnd, 0.6f)
            x += bw
        }

        // Ayasofya ve Sultanahmet
        sophiaStone.reset(); sophiaLead.reset(); blueStone.reset(); blueLead.reset(); mosqueWindows.reset()
        val sx = w * 0.17f
        IstanbulShapes.addHagiaSophia(sophiaStone, sophiaLead, mosqueWindows, sx, euroChain.yAt(sx) + hy(0.004f), md * 0.042f)
        val bx = w * 0.34f
        IstanbulShapes.addMosque(blueStone, blueLead, mosqueWindows, bx, euroChain.yAt(bx) + hy(0.004f),
            md * 0.034f, 6, md * 0.15f)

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

        skyline.addPath(euroLand)
        skyline.addPath(euroBuildings)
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
        shores.reset(); shoreHouses.reset(); shoreRoofs.reset(); shoreWindows.reset()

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

        // Kıyılarda evler (kule ayağının ve ankraj bloğunun önü boş)
        val towerClear = md * 0.05f
        val anchorClear = bridge.anchorW * 1.2f
        for (side in 0..1) {
            val chain = if (side == 0) leftChain else rightChain
            val from = if (side == 0) anchorClear else xiR + md * 0.01f
            val to = if (side == 0) xiL - md * 0.01f else w - anchorClear
            val towerX = if (side == 0) bridge.leftX else bridge.rightX
            var x = from
            while (x < to) {
                val hw = md * (0.018f + rnd.nextFloat() * 0.012f)
                if (abs(x + hw / 2 - towerX) > towerClear && x + hw < to) {
                    val base = chain.yAt(x + hw / 2) + h * 0.006f
                    val hh = hw * (0.8f + rnd.nextFloat() * 0.4f)
                    shoreHouses.addRect(x, base - hh, x + hw, base, Path.Direction.CW)
                    CityShapes.addTriangle(shoreRoofs, x - hw * 0.08f, base - hh, x + hw / 2, base - hh - hw * 0.32f, x + hw * 1.08f, base - hh)
                    shoreWindows.addGrid(x, base - hh, x + hw, base, hw / 2.2f, hh / 2.2f, rnd, 0.9f)
                }
                x += hw + md * 0.006f
            }
        }
    }

    private fun buildKizKulesi() {
        val u = minDim * 0.05f
        val x = width * (if (portrait) 0.33f else 0.36f)
        kizBase = maxOf(horizonY + (waterBottom - horizonY) * 0.47f, bridge.footY + height * 0.025f)
        val b = kizBase
        kizRock.reset(); kizStone.reset(); kizRoof.reset(); kizWindows.reset()
        kizRock.addRoundRect(x - 1.7f * u, b - 0.25f * u, x + 1.9f * u, b + 0.1f * u, 0.15f * u, 0.15f * u, Path.Direction.CW)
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
    }

    // ---------------- Çizim ----------------

    override val splitBack = true

    override fun drawBackStatic1(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit
        fill.color = pal.shade(EURO_LAND, 0.36f)
        canvas.drawPath(euroLand, fill)
        fill.color = pal.shade(TREE_FAR, 0.34f)
        canvas.drawPath(topkapiTrees, fill)
        fill.color = pal.shade(EURO_BLD, 0.34f)
        canvas.drawPath(euroBuildings, fill)
        windows.draw(c, withAlpha(pal.shade(WINDOW_DARK, 0.34f), 0f), alpha = 0.9f)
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
        c.fog(0)
    }

    override fun drawBackMoving1(c: SceneContext) {
        gulls.draw(c, minDim)
    }

    override fun updateCity(c: SceneContext) {
        bridge.update(c)
        ship.update(c)
    }

    override fun drawExtraReflection(c: SceneContext) {
        val canvas = c.canvas
        bridge.drawReflection(c)
        ship.drawReflection(c)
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

        // Köprü ayaklarının bastığı kıyılar ve evleri
        fill.color = pal.shade(SHORE, 0.12f)
        canvas.drawPath(shores, fill)
        fill.color = pal.shade(SHORE_HOUSE, 0.12f)
        canvas.drawPath(shoreHouses, fill)
        fill.color = pal.shade(ROOF, 0.12f)
        canvas.drawPath(shoreRoofs, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.5f)
            canvas.drawPath(shoreRoofs, fill)
            fill.color = withAlpha(c.frostColor, c.frost * 0.25f)
            canvas.drawPath(shores, fill)
        }
        shoreWindows.draw(c, pal.shade(WINDOW_DARK, 0.12f))

        // Gemi köprünün arkasındaysa önce gemi, sonra köprü
        val shipBehind = ship.y < bridge.footY
        if (shipBehind) ship.draw(c)
        bridge.draw(c)
        // Köprünün önündekiler uzaktan yakına: gemi ve Kız Kulesi
        if (!shipBehind && ship.y < kizBase) ship.draw(c)
        drawKizKulesi(c)
        if (!shipBehind && ship.y >= kizBase) ship.draw(c)
    }

    private fun drawKizKulesi(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        fill.color = pal.shade(ROCK, 0.15f); canvas.drawPath(kizRock, fill)
        fill.color = kizStoneColor(c); canvas.drawPath(kizStone, fill)
        fill.color = kizRoofColor(c); canvas.drawPath(kizRoof, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.45f)
            canvas.drawPath(kizRoof, fill)
        }
        fill.color = lerpColor(pal.shade(WINDOW_DARK, 0.15f), WINDOW_LIT, c.nightLit)
        canvas.drawPath(kizWindows, fill)
    }

    private fun kizStoneColor(c: SceneContext) =
        lerpColor(c.pal.shade(KIZ_STONE, 0.15f), FLOOD, c.nightLit * 0.5f)

    private fun kizRoofColor(c: SceneContext) =
        lerpColor(c.pal.shade(LEAD, 0.15f), multiply(FLOOD, LEAD), clamp01(c.nightLit * 0.45f))

    private companion object {

        val EURO_LAND = 0xFF7D8A76.toInt()
        val EURO_BLD = 0xFFC2B8A6.toInt()
        val TREE_FAR = 0xFF56715A.toInt()
        val SOPHIA = 0xFFD9A28E.toInt()
        val BLUE_MOSQUE = 0xFFD6D0C6.toInt()
        val LEAD = 0xFF7E8894.toInt()
        val LEAD_BLUE = 0xFF76869A.toInt()
        val LEAD_LIT = 0xFFB8BEC6.toInt()
        val GALATA = 0xFFC4B49C.toInt()
        val SHORE = 0xFF6E8160.toInt()
        val SHORE_HOUSE = 0xFFE0CDB0.toInt()
        val ROOF = 0xFFA0523F.toInt()
        val KIZ_STONE = 0xFFE3D7C3.toInt()
        val ROCK = 0xFF5D5A55.toInt()
        val FERRY_DARK = 0xFF2E3640.toInt()
        val FERRY_WHITE = 0xFFF1F1EC.toInt()
        val FERRY_CHIMNEY = 0xFFE8D9B0.toInt()
        val QUAY = 0xFF6B6660.toInt()
        val METAL = 0xFF3A3F46.toInt()
        val WINDOW_DARK = 0xFF3A4450.toInt()
        val WINDOW_LIT = 0xFFFFCF7A.toInt()
        val FLOOD = 0xFFF0D2A0.toInt()
    }
}

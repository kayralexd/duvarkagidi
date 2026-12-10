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
import kotlin.math.sin

/**
 * İstanbul Boğazı, Üsküdar sahilinden Avrupa yakasına bakış:
 * soldan sağa Topkapı, Ayasofya, Sultanahmet, Galata Kulesi ve Beyoğlu;
 * sağda perspektifle uzanan Boğaz Köprüsü (yakın ayağı bizim yakada).
 * Suda Kız Kulesi ve vapur, önde lambalı sahil.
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

    // Köprü
    private val bridgeTowers = Path()
    private val bridgeDeck = Path()
    private val bridgeCable = Path()
    private val hangers = FloatArray(HANGERS * 4)
    private val bLightX = FloatArray(BRIDGE_LIGHTS)
    private val bLightY = FloatArray(BRIDGE_LIGHTS)
    private var farTowerX = 0f
    private var nearTowerX = 0f
    private var farTop = 0f
    private var nearTop = 0f

    // Bizim yaka (sağda, köprünün yakın ayağının durduğu kıyı)
    private val asiaLand = Path()
    private val asiaHouses = Path()
    private val asiaRoofs = Path()
    private val asiaWindows = WindowLights(4)

    // Kız Kulesi
    private val kizRock = Path()
    private val kizStone = Path()
    private val kizRoof = Path()
    private val kizWindows = Path()
    private var kizBase = 0f

    override fun buildCity(rnd: Random) {
        buildEurope(rnd)
        buildBridge()
        buildAsiaShore(rnd)
        buildKizKulesi()
        IstanbulShapes.buildFerry(ferryDark, ferryWhite, ferryChimney, ferryChimneyTop, ferryWindows)
        boat.place(this, horizonY + (waterBottom - horizonY) * 0.28f, minDim * 0.22f, 75f, 0.55f)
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

    private fun deckY(x: Float): Float {
        val u = ((x - width * 0.60f) / (width * 0.42f)).coerceIn(0f, 1f)
        return horizonY - hy(0.016f) + (hy(0.044f)) * u
    }

    private fun addPortalTower(p: Path, x: Float, top: Float, base: Float, w: Float) {
        val leg = w * 0.3f
        p.addRect(x - w / 2, top, x - w / 2 + leg, base, Path.Direction.CW)
        p.addRect(x + w / 2 - leg, top, x + w / 2, base, Path.Direction.CW)
        p.addRect(x - w / 2 - w * 0.08f, top - w * 0.12f, x + w / 2 + w * 0.08f, top + w * 0.3f, Path.Direction.CW)
        val mid = top + (base - top) * 0.42f
        p.addRect(x - w / 2, mid, x + w / 2, mid + w * 0.22f, Path.Direction.CW)
    }

    private fun buildBridge() {
        val w = width; val hz = horizonY; val md = minDim
        farTowerX = w * 0.70f
        nearTowerX = w * 0.93f
        farTop = hz - hy(0.115f)
        nearTop = hz - hy(0.25f)
        val farBase = hz - hy(0.002f)
        val nearBase = hz + hy(0.075f)

        bridgeTowers.reset()
        addPortalTower(bridgeTowers, farTowerX, farTop, farBase, md * 0.018f)
        addPortalTower(bridgeTowers, nearTowerX, nearTop, nearBase, md * 0.042f)

        // Tabliye: uzakta ince, yakında kalın (perspektif)
        val xl = w * 0.60f; val xr = w * 1.03f
        bridgeDeck.reset()
        bridgeDeck.moveTo(xl, deckY(xl))
        bridgeDeck.lineTo(xr, deckY(xr))
        bridgeDeck.lineTo(xr, deckY(xr) + hy(0.011f))
        bridgeDeck.lineTo(xl, deckY(xl) + hy(0.004f))
        bridgeDeck.close()

        // Ana kablo: iki kule tepesi arasında tabliyeye yaklaşan eğri
        val midX = (farTowerX + nearTowerX) / 2
        val lowY = deckY(midX) - hy(0.012f)
        val ctrlX = midX
        val ctrlY = 2 * lowY - (farTop + nearTop) / 2
        bridgeCable.reset()
        bridgeCable.moveTo(xl, deckY(xl))
        bridgeCable.quadTo((xl + farTowerX) / 2, (deckY(xl) + farTop) / 2 + hy(0.008f), farTowerX, farTop)
        bridgeCable.quadTo(ctrlX, ctrlY, nearTowerX, nearTop)
        bridgeCable.quadTo(w * 0.99f, (nearTop + deckY(w)) / 2 + hy(0.02f), w * 1.06f, deckY(w * 1.06f))

        for (k in 0 until HANGERS) {
            val u = (k + 1f) / (HANGERS + 1f)
            val m = 1 - u
            val x = m * m * farTowerX + 2 * m * u * ctrlX + u * u * nearTowerX
            val y = m * m * farTop + 2 * m * u * ctrlY + u * u * nearTop
            hangers[k * 4] = x; hangers[k * 4 + 1] = y
            hangers[k * 4 + 2] = x; hangers[k * 4 + 3] = deckY(x)
        }
        for (k in 0 until BRIDGE_LIGHTS) {
            val u = (k + 0.5f) / BRIDGE_LIGHTS
            val m = 1 - u
            bLightX[k] = m * m * farTowerX + 2 * m * u * ctrlX + u * u * nearTowerX
            bLightY[k] = m * m * farTop + 2 * m * u * ctrlY + u * u * nearTop
        }
        mountainTopY = nearTop
    }

    private fun buildAsiaShore(rnd: Random) {
        val w = width; val hz = horizonY; val md = minDim
        // Sağda bize doğru kıvrılan kıyı (Beylerbeyi tarafı)
        asiaLand.reset()
        asiaLand.moveTo(w * 0.78f, hz + 2f)
        asiaLand.quadTo(w * 0.88f, hz - hy(0.016f), w, hz - hy(0.022f))
        asiaLand.lineTo(w, waterBottom)
        asiaLand.lineTo(w * 0.95f, waterBottom)
        asiaLand.quadTo(w * 0.85f, hz + hy(0.06f), w * 0.78f, hz + 2f)
        asiaLand.close()
        asiaHouses.reset(); asiaRoofs.reset(); asiaWindows.reset()
        var x = w * 0.83f
        while (x < w) {
            val t = (x - w * 0.78f) / (w * 0.22f)
            val base = hz + hy(0.012f) + hy(0.05f) * t * t
            val hw = md * (0.022f + rnd.nextFloat() * 0.012f) * (0.7f + t * 0.6f)
            val hh = hw * (0.8f + rnd.nextFloat() * 0.4f)
            asiaHouses.addRect(x, base - hh, x + hw, base, Path.Direction.CW)
            CityShapes.addTriangle(asiaRoofs, x - hw * 0.08f, base - hh, x + hw / 2, base - hh - hw * 0.32f, x + hw * 1.08f, base - hh)
            asiaWindows.addGrid(x, base - hh, x + hw, base, hw / 2.2f, hh / 2.2f, rnd, 0.9f)
            x += hw + md * 0.006f
        }
    }

    private fun buildKizKulesi() {
        val u = minDim * 0.05f
        val x = width * 0.27f
        kizBase = horizonY + (waterBottom - horizonY) * 0.47f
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

    override fun drawBack(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit
        gulls.draw(c, minDim)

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

    override fun drawExtraReflection(c: SceneContext) {
        val canvas = c.canvas
        canvas.save()
        canvas.scale(1f, -1f, 0f, horizonY)
        c.fill.color = withAlpha(c.pal.shade(BRIDGE, 0.15f), 0.3f)
        canvas.drawPath(bridgeTowers, c.fill)
        canvas.restore()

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
        val lit = c.nightLit

        // Vapur kıyının arkasından çıkar
        boat.draw(c, 0.15f)

        // Bizim yakanın kıyısı ve evleri
        fill.color = pal.shade(ASIA_LAND, 0.12f)
        canvas.drawPath(asiaLand, fill)
        fill.color = pal.shade(ASIA_HOUSE, 0.12f)
        canvas.drawPath(asiaHouses, fill)
        fill.color = pal.shade(ROOF, 0.12f)
        canvas.drawPath(asiaRoofs, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.5f)
            canvas.drawPath(asiaRoofs, fill)
        }
        asiaWindows.draw(c, pal.shade(WINDOW_DARK, 0.12f))

        drawBridge(c)

        // Kız Kulesi
        fill.color = pal.shade(ROCK, 0.15f); canvas.drawPath(kizRock, fill)
        fill.color = kizStoneColor(c); canvas.drawPath(kizStone, fill)
        fill.color = kizRoofColor(c); canvas.drawPath(kizRoof, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.45f)
            canvas.drawPath(kizRoof, fill)
        }
        fill.color = lerpColor(pal.shade(WINDOW_DARK, 0.15f), WINDOW_LIT, lit)
        canvas.drawPath(kizWindows, fill)
    }

    private fun drawBridge(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val lit = c.nightLit
        val col = lerpColor(pal.shade(BRIDGE, 0.12f), multiply(BRIDGE, BRIDGE_NIGHT), lit * 0.4f)
        c.stroke.color = col
        c.stroke.strokeWidth = (minDim * 0.0012f).coerceAtLeast(1f)
        canvas.drawLines(hangers, c.stroke)
        c.stroke.strokeWidth = (minDim * 0.0045f).coerceAtLeast(1.5f)
        canvas.drawPath(bridgeCable, c.stroke)
        c.fill.color = col
        canvas.drawPath(bridgeTowers, c.fill)
        c.fill.color = pal.shade(DECK, 0.12f)
        canvas.drawPath(bridgeDeck, c.fill)

        // Gece: kablo boyunca yavaşça renk değiştiren ışıklar, kule tepelerinde kırmızı ikaz
        if (lit > 0.02f) {
            for (k in 0 until BRIDGE_LIGHTS) {
                val u = k / BRIDGE_LIGHTS.toFloat()
                val r = minDim * (0.0018f + 0.0025f * u)   // yakına doğru büyür
                val hue = 0.5f + 0.5f * sin(c.t * 0.35f + k * 0.25f)
                val lc = lerpColor(BRIDGE_LIGHT_A, BRIDGE_LIGHT_B, hue)
                c.fill.color = withAlpha(lc, 0.18f * lit)
                canvas.drawCircle(bLightX[k], bLightY[k], r * 3f, c.fill)
                c.fill.color = withAlpha(lc, lit)
                canvas.drawCircle(bLightX[k], bLightY[k], r, c.fill)
            }
            val blink = if (sin(c.t * 2.4f) > 0.55f) 1f else 0.2f
            c.fill.color = withAlpha(AVIATION, lit * blink)
            canvas.drawCircle(farTowerX, farTop - minDim * 0.004f, minDim * 0.003f, c.fill)
            canvas.drawCircle(nearTowerX, nearTop - minDim * 0.007f, minDim * 0.005f, c.fill)
        }
    }

    private fun kizStoneColor(c: SceneContext) =
        lerpColor(c.pal.shade(KIZ_STONE, 0.15f), FLOOD, c.nightLit * 0.5f)

    private fun kizRoofColor(c: SceneContext) =
        lerpColor(c.pal.shade(LEAD, 0.15f), multiply(FLOOD, LEAD), clamp01(c.nightLit * 0.45f))

    private companion object {
        const val HANGERS = 36
        const val BRIDGE_LIGHTS = 28

        val EURO_LAND = 0xFF7D8A76.toInt()
        val EURO_BLD = 0xFFC2B8A6.toInt()
        val TREE_FAR = 0xFF56715A.toInt()
        val SOPHIA = 0xFFD9A28E.toInt()
        val BLUE_MOSQUE = 0xFFD6D0C6.toInt()
        val LEAD = 0xFF7E8894.toInt()
        val LEAD_BLUE = 0xFF76869A.toInt()
        val LEAD_LIT = 0xFFB8BEC6.toInt()
        val GALATA = 0xFFC4B49C.toInt()
        val BRIDGE = 0xFFC9CED6.toInt()
        val BRIDGE_NIGHT = 0xFF9AA4C8.toInt()
        val DECK = 0xFF8C939E.toInt()
        val ASIA_LAND = 0xFF6E8160.toInt()
        val ASIA_HOUSE = 0xFFE0CDB0.toInt()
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
        val BRIDGE_LIGHT_A = 0xFF8FB0FF.toInt()
        val BRIDGE_LIGHT_B = 0xFFC79BFF.toInt()
        val AVIATION = 0xFFFF4A3A.toInt()
    }
}

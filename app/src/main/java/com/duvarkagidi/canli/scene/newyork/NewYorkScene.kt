package com.duvarkagidi.canli.scene.newyork

import android.graphics.Color
import android.graphics.Path
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.multiply
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import com.duvarkagidi.canli.scene.city.Boat
import com.duvarkagidi.canli.scene.city.CityScene
import com.duvarkagidi.canli.scene.city.CityShapes
import com.duvarkagidi.canli.scene.city.WindowLights
import java.util.Random
import kotlin.math.sin

/**
 * New York, Brooklyn sahilinden Manhattan'a bakış: One World Trade Center,
 * Empire State, Chrysler, Woolworth; uzakta Özgürlük Heykeli; sağda sivri kemerli
 * taş kuleleriyle Brooklyn Köprüsü. Suda sarı su taksisi, gece binlerce pencere.
 */
class NewYorkScene : CityScene() {
    override val waterTint: Int = Color.rgb(200, 216, 228)
    override val seed = 1776L
    override val skylineColor = BACK
    override val groundColor = QUAY
    override val metalColor = METAL
    override val lampFractions = floatArrayOf(0.12f, 0.45f, 0.78f)

    private val taxiHull = Path()
    private val taxiChecker = Path()
    private val taxiCabin = Path()
    private val taxiWindows = Path()
    override val boat = Boat(arrayOf(taxiHull, taxiChecker, taxiCabin, taxiWindows),
        intArrayOf(TAXI_YELLOW, TAXI_DARK, TAXI_CABIN, TAXI_DARK), 3)

    private val land = Path()
    private val backA = Path()
    private val backB = Path()
    private val frontA = Path()
    private val frontB = Path()
    private val backWindows = WindowLights(5)
    private val waterTowers = Path()

    private val wtc = Path()
    private val wtcFacet = Path()
    private val wtcSpire = Path()
    private var wtcX = 0f
    private var wtcTop = 0f
    private val empire = Path()
    private val empireTop = Path()
    private val chrysler = Path()
    private val chryslerCrown = Path()
    private val woolworth = Path()
    private val liberty = Path()
    private var torchX = 0f
    private var torchY = 0f

    // Brooklyn Köprüsü
    private val towers = Path()
    private val deck = Path()
    private val cable = Path()
    private val stays = FloatArray(STAYS * 4)
    private var stayCount = 0
    private val hangers = FloatArray(HANGERS * 4)
    private val necklaceX = FloatArray(NECKLACE)
    private val necklaceY = FloatArray(NECKLACE)

    // Brooklyn kıyısı (sağda)
    private val brooklyn = Path()
    private val warehouses = Path()
    private val brooklynWindows = WindowLights(4)

    override fun buildCity(rnd: Random) {
        buildTaxi()
        buildSkyline(rnd)
        buildBridge()
        buildBrooklyn(rnd)
        boat.place(this, horizonY + (waterBottom - horizonY) * 0.3f, minDim * 0.14f, 45f, 0.5f)
        trees.add(width * 0.02f, height, minDim * 0.30f, false, FRONT_TREES)
        trees.add(width * 0.99f, height, minDim * 0.26f, false, FRONT_TREES)
    }

    private fun buildTaxi() {
        taxiHull.reset(); taxiChecker.reset(); taxiCabin.reset(); taxiWindows.reset()
        taxiHull.moveTo(-0.48f, 0f); taxiHull.lineTo(0.46f, 0f); taxiHull.lineTo(0.54f, -0.12f)
        taxiHull.lineTo(-0.5f, -0.12f); taxiHull.close()
        var x = -0.48f
        var k = 0
        while (x < 0.5f) {
            if (k % 2 == 0) taxiChecker.addRect(x, -0.12f, x + 0.04f, -0.085f, Path.Direction.CW)
            else taxiChecker.addRect(x, -0.085f, x + 0.04f, -0.05f, Path.Direction.CW)
            x += 0.04f; k++
        }
        taxiCabin.addRect(-0.34f, -0.3f, 0.3f, -0.119f, Path.Direction.CW)
        taxiCabin.addRect(-0.22f, -0.36f, 0.14f, -0.299f, Path.Direction.CW)
        for (i in 0 until 6) {
            val wx = -0.3f + i * 0.095f
            taxiWindows.addRect(wx, -0.27f, wx + 0.065f, -0.17f, Path.Direction.CW)
        }
    }

    private fun buildSkyline(rnd: Random) {
        val w = width; val hz = horizonY; val md = minDim
        land.reset(); backA.reset(); backB.reset(); frontA.reset(); frontB.reset()
        waterTowers.reset(); backWindows.reset()
        land.addRect(0f, hz - hy(0.006f), w, hz + 2f, Path.Direction.CW)

        // Arka sıra: Midtown (daha uzak, daha puslu)
        var x = 0f
        while (x < w) {
            val bw = md * (0.022f + rnd.nextFloat() * 0.025f)
            val bh = hy(0.045f + rnd.nextFloat() * rnd.nextFloat() * 0.10f)
            val p = if (rnd.nextBoolean()) backA else backB
            p.addRect(x, hz - bh, x + bw, hz, Path.Direction.CW)
            backWindows.addGrid(x, hz - bh, x + bw, hz - hy(0.01f), md * 0.009f, hy(0.008f), rnd, 0.35f)
            x += bw * (0.8f + rnd.nextFloat() * 0.3f)
        }
        // Ön sıra: Lower Manhattan
        x = w * 0.1f
        while (x < w * 0.8f) {
            val bw = md * (0.028f + rnd.nextFloat() * 0.03f)
            val bh = hy(0.03f + rnd.nextFloat() * 0.07f)
            val p = if (rnd.nextBoolean()) frontA else frontB
            p.addRect(x, hz - bh, x + bw, hz, Path.Direction.CW)
            windows.addGrid(x, hz - bh, x + bw, hz - hy(0.006f), md * 0.009f, hy(0.008f), rnd, 0.6f)
            if (rnd.nextFloat() < 0.25f) {
                val tx = x + bw * (0.2f + rnd.nextFloat() * 0.5f)
                val s = md * 0.007f
                waterTowers.addRect(tx, hz - bh - s * 1.2f, tx + s, hz - bh, Path.Direction.CW)
                CityShapes.addTriangle(waterTowers, tx - s * 0.1f, hz - bh - s * 1.2f, tx + s / 2, hz - bh - s * 1.8f, tx + s * 1.1f, hz - bh - s * 1.2f)
            }
            x += bw * (0.85f + rnd.nextFloat() * 0.3f)
        }

        // One World Trade Center: köşeleri kırpılmış, yukarı doğru incelen kule ve anten
        wtcX = w * 0.30f
        val wb = md * 0.038f; val wt = md * 0.016f
        wtcTop = hz - hy(0.26f)
        wtc.reset(); wtcFacet.reset(); wtcSpire.reset()
        wtc.moveTo(wtcX - wb, hz); wtc.lineTo(wtcX - wt, wtcTop); wtc.lineTo(wtcX + wt, wtcTop); wtc.lineTo(wtcX + wb, hz); wtc.close()
        wtcFacet.moveTo(wtcX - wb, hz); wtcFacet.lineTo(wtcX - wt, wtcTop); wtcFacet.lineTo(wtcX, wtcTop)
        wtcFacet.lineTo(wtcX + wb * 0.15f, hz); wtcFacet.close()
        wtcSpire.addRect(wtcX - wt * 0.9f, wtcTop - hy(0.006f), wtcX + wt * 0.9f, wtcTop + 1f, Path.Direction.CW)
        wtcSpire.addRect(wtcX - md * 0.0015f, wtcTop - hy(0.075f), wtcX + md * 0.0015f, wtcTop, Path.Direction.CW)
        windows.addGrid(wtcX - wt, wtcTop + hy(0.01f), wtcX + wt, hz - hy(0.01f), md * 0.008f, hy(0.008f), rnd, 0.7f)

        // Empire State: kademeli gövde, direk ve anten
        val ex = w * 0.70f
        empire.reset(); empireTop.reset()
        empire.addRect(ex - md * 0.036f, hz - hy(0.10f), ex + md * 0.036f, hz, Path.Direction.CW)
        empire.addRect(ex - md * 0.026f, hz - hy(0.165f), ex + md * 0.026f, hz - hy(0.099f), Path.Direction.CW)
        empire.addRect(ex - md * 0.018f, hz - hy(0.20f), ex + md * 0.018f, hz - hy(0.164f), Path.Direction.CW)
        empireTop.addRect(ex - md * 0.011f, hz - hy(0.222f), ex + md * 0.011f, hz - hy(0.199f), Path.Direction.CW)
        empireTop.addRect(ex - md * 0.005f, hz - hy(0.25f), ex + md * 0.005f, hz - hy(0.221f), Path.Direction.CW)
        empire.addRect(ex - md * 0.0012f, hz - hy(0.29f), ex + md * 0.0012f, hz - hy(0.249f), Path.Direction.CW)
        backWindows.addGrid(ex - md * 0.034f, hz - hy(0.195f), ex + md * 0.034f, hz - hy(0.01f), md * 0.008f, hy(0.008f), rnd, 0.6f)

        // Chrysler: art deco taç ve iğne tepe
        val cx = w * 0.585f
        chrysler.reset(); chryslerCrown.reset()
        val cTop = hz - hy(0.17f)
        chrysler.addRect(cx - md * 0.017f, cTop, cx + md * 0.017f, hz, Path.Direction.CW)
        val r1 = md * 0.017f; val r2 = md * 0.0125f; val r3 = md * 0.008f
        CityShapes.addHalfDisc(chryslerCrown, cx, cTop + 1f, r1)
        CityShapes.addHalfDisc(chryslerCrown, cx, cTop - r1 * 0.55f, r2)
        CityShapes.addHalfDisc(chryslerCrown, cx, cTop - r1 * 0.55f - r2 * 0.6f, r3)
        CityShapes.addTriangle(chryslerCrown, cx - md * 0.003f, cTop - r1 * 0.55f - r2 * 0.6f - r3 * 0.6f,
            cx, hz - hy(0.24f), cx + md * 0.003f, cTop - r1 * 0.55f - r2 * 0.6f - r3 * 0.6f)
        backWindows.addGrid(cx - md * 0.015f, cTop + hy(0.01f), cx + md * 0.015f, hz - hy(0.01f), md * 0.008f, hy(0.008f), rnd, 0.6f)

        // Woolworth: gotik tepe
        val wx = w * 0.45f
        woolworth.reset()
        woolworth.addRect(wx - md * 0.016f, hz - hy(0.12f), wx + md * 0.016f, hz, Path.Direction.CW)
        woolworth.addRect(wx - md * 0.011f, hz - hy(0.14f), wx + md * 0.011f, hz - hy(0.119f), Path.Direction.CW)
        CityShapes.addTriangle(woolworth, wx - md * 0.011f, hz - hy(0.14f), wx, hz - hy(0.165f), wx + md * 0.011f, hz - hy(0.14f))
        for (s in floatArrayOf(-1f, 1f)) {
            val tx = wx + s * md * 0.014f
            CityShapes.addTriangle(woolworth, tx - md * 0.003f, hz - hy(0.12f), tx, hz - hy(0.132f), tx + md * 0.003f, hz - hy(0.12f))
        }
        windows.addGrid(wx - md * 0.015f, hz - hy(0.115f), wx + md * 0.015f, hz - hy(0.01f), md * 0.008f, hy(0.008f), rnd, 0.6f)

        // Özgürlük Heykeli: uzakta küçük adada
        val lx = w * 0.07f
        liberty.reset()
        CityShapes.addHalfEllipse(liberty, lx, hz + 1f, md * 0.035f, hy(0.006f))
        liberty.addRect(lx - md * 0.011f, hz - hy(0.012f), lx + md * 0.011f, hz, Path.Direction.CW)
        liberty.addRect(lx - md * 0.007f, hz - hy(0.032f), lx + md * 0.007f, hz - hy(0.011f), Path.Direction.CW)
        liberty.moveTo(lx - md * 0.0045f, hz - hy(0.031f)); liberty.lineTo(lx - md * 0.0025f, hz - hy(0.056f))
        liberty.lineTo(lx + md * 0.0025f, hz - hy(0.056f)); liberty.lineTo(lx + md * 0.0045f, hz - hy(0.031f)); liberty.close()
        liberty.addCircle(lx, hz - hy(0.059f), md * 0.0032f, Path.Direction.CW)
        liberty.addRect(lx + md * 0.0015f, hz - hy(0.072f), lx + md * 0.0038f, hz - hy(0.052f), Path.Direction.CW)
        torchX = lx + md * 0.0027f
        torchY = hz - hy(0.074f)
        liberty.addCircle(torchX, torchY, md * 0.0028f, Path.Direction.CW)

        skyline.addPath(land); skyline.addPath(backA); skyline.addPath(backB)
        skyline.addPath(frontA); skyline.addPath(frontB); skyline.addPath(wtc); skyline.addPath(wtcSpire)
        skyline.addPath(empire); skyline.addPath(empireTop); skyline.addPath(chrysler); skyline.addPath(chryslerCrown)
        skyline.addPath(woolworth)
        mountainTopY = hz - hy(0.335f)
    }

    private fun deckY(x: Float): Float {
        val u = ((x - width * 0.34f) / (width * 0.69f)).coerceIn(0f, 1f)
        return horizonY - hy(0.012f) + hy(0.047f) * u
    }

    /** Taş kule ve iki sivri kemer açıklığı (yol kemerlerin içinden geçer). */
    private fun addStoneTower(p: Path, x: Float, top: Float, base: Float, w: Float) {
        val body = Path()
        body.addRect(x - w / 2, top, x + w / 2, base, Path.Direction.CW)
        body.addRect(x - w * 0.56f, top - w * 0.06f, x + w * 0.56f, top + w * 0.05f, Path.Direction.CW)
        body.addRect(x - w * 0.53f, base - w * 0.12f, x + w * 0.53f, base, Path.Direction.CW)
        val arches = Path()
        val archTop = top + (deckY(x) - top) * 0.16f
        val archBottom = deckY(x) + (base - deckY(x)) * 0.12f
        val aw = w * 0.27f
        for (s in floatArrayOf(-1f, 1f)) {
            val ac = x + s * w * 0.2f
            CityShapes.addPointedArch(arches, ac - aw / 2, ac + aw / 2, archTop, archBottom)
        }
        body.op(arches, Path.Op.DIFFERENCE)
        p.addPath(body)
    }

    private fun buildBridge() {
        val w = width; val hz = horizonY; val md = minDim
        val farX = w * 0.46f
        val nearX = w * 0.84f
        val farTop = hz - hy(0.115f)
        val nearTop = hz - hy(0.25f)
        towers.reset()
        addStoneTower(towers, farX, farTop, hz + hy(0.006f), md * 0.036f)
        addStoneTower(towers, nearX, nearTop, hz + hy(0.11f), md * 0.085f)

        val xl = w * 0.34f; val xr = w * 1.03f
        deck.reset()
        deck.moveTo(xl, deckY(xl)); deck.lineTo(xr, deckY(xr))
        deck.lineTo(xr, deckY(xr) + hy(0.012f)); deck.lineTo(xl, deckY(xl) + hy(0.004f)); deck.close()

        val farAttach = farTop + hy(0.004f)
        val nearAttach = nearTop + hy(0.008f)
        val midX = (farX + nearX) / 2
        val lowY = deckY(midX) - hy(0.01f)
        val ctrlY = 2 * lowY - (farAttach + nearAttach) / 2
        cable.reset()
        cable.moveTo(xl, deckY(xl))
        cable.quadTo((xl + farX) / 2, (deckY(xl) + farAttach) / 2 + hy(0.008f), farX, farAttach)
        cable.quadTo(midX, ctrlY, nearX, nearAttach)
        cable.quadTo(w * 0.98f, (nearAttach + deckY(w)) / 2 + hy(0.02f), w * 1.06f, deckY(w * 1.06f))

        for (k in 0 until HANGERS) {
            val u = (k + 1f) / (HANGERS + 1f)
            val m = 1 - u
            val x = m * m * farX + 2 * m * u * midX + u * u * nearX
            val y = m * m * farAttach + 2 * m * u * ctrlY + u * u * nearAttach
            hangers[k * 4] = x; hangers[k * 4 + 1] = y; hangers[k * 4 + 2] = x; hangers[k * 4 + 3] = deckY(x)
        }
        for (k in 0 until NECKLACE) {
            val u = (k + 0.5f) / NECKLACE
            val m = 1 - u
            necklaceX[k] = m * m * farX + 2 * m * u * midX + u * u * nearX
            necklaceY[k] = m * m * farAttach + 2 * m * u * ctrlY + u * u * nearAttach
        }
        // Köprünün ünlü çapraz askıları: kule tepesinden tabliyeye ışınsal
        stayCount = 0
        fun stay(x0: Float, y0: Float, x1: Float) {
            if (stayCount >= STAYS) return
            val k = stayCount * 4
            stays[k] = x0; stays[k + 1] = y0; stays[k + 2] = x1; stays[k + 3] = deckY(x1)
            stayCount++
        }
        val span = nearX - farX
        for (i in 1..6) {
            stay(farX, farAttach, farX + span * 0.05f * i)
            stay(farX, farAttach, farX - (farX - xl) * 0.12f * i)
            stay(nearX, nearAttach, nearX - span * 0.05f * i)
            stay(nearX, nearAttach, nearX + (w * 1.03f - nearX) * 0.13f * i)
        }
        mountainTopY = minOf(mountainTopY, nearTop)
    }

    private fun buildBrooklyn(rnd: Random) {
        val w = width; val hz = horizonY; val md = minDim
        brooklyn.reset(); warehouses.reset(); brooklynWindows.reset()
        brooklyn.moveTo(w * 0.86f, hz + 2f)
        brooklyn.quadTo(w * 0.93f, hz - hy(0.008f), w, hz - hy(0.012f))
        brooklyn.lineTo(w, waterBottom)
        brooklyn.lineTo(w * 0.97f, waterBottom)
        brooklyn.quadTo(w * 0.9f, hz + hy(0.07f), w * 0.86f, hz + 2f)
        brooklyn.close()
        var x = w * 0.885f
        while (x < w) {
            val t = (x - w * 0.86f) / (w * 0.14f)
            val base = hz + hy(0.02f) + hy(0.06f) * t * t
            val bw = md * (0.03f + rnd.nextFloat() * 0.015f) * (0.7f + t * 0.6f)
            val bh = bw * (0.9f + rnd.nextFloat() * 0.5f)
            warehouses.addRect(x, base - bh, x + bw, base, Path.Direction.CW)
            brooklynWindows.addGrid(x, base - bh, x + bw, base, bw / 3.2f, bh / 3.5f, rnd, 0.85f)
            x += bw + md * 0.004f
        }
    }

    // ---------------- Çizim ----------------

    override val splitBack = true

    override fun drawBackStatic1(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit
        fill.color = lerpColor(pal.shade(LIBERTY, 0.4f), multiply(FLOOD, LIBERTY), lit * 0.5f)
        canvas.drawPath(liberty, fill)
        if (lit > 0.02f) {
            fill.color = withAlpha(TORCH, lit)
            canvas.drawCircle(torchX, torchY, minDim * 0.004f, fill)
            fill.color = withAlpha(TORCH, lit * 0.25f)
            canvas.drawCircle(torchX, torchY, minDim * 0.012f, fill)
        }
        fill.color = pal.shade(BACK, 0.38f); canvas.drawPath(backA, fill)
        fill.color = pal.shade(BACK_B, 0.38f); canvas.drawPath(backB, fill)
        fill.color = lerpColor(pal.shade(EMPIRE, 0.32f), FLOOD, lit * 0.3f); canvas.drawPath(empire, fill)
        fill.color = pal.shade(CHRYSLER, 0.32f); canvas.drawPath(chrysler, fill)
        fill.color = lerpColor(pal.shade(CHROME, 0.3f), CROWN_LIT, lit * 0.8f); canvas.drawPath(chryslerCrown, fill)
        backWindows.draw(c, withAlpha(pal.shade(GLASS, 0.38f), 0.25f))
        fill.color = pal.shade(LAND, 0.3f); canvas.drawPath(land, fill)
        fill.color = pal.shade(FRONT, 0.24f); canvas.drawPath(frontA, fill)
        fill.color = pal.shade(FRONT_B, 0.24f); canvas.drawPath(frontB, fill)
        fill.color = pal.shade(WATER_TOWER, 0.24f); canvas.drawPath(waterTowers, fill)
        fill.color = pal.shade(STONE, 0.24f); canvas.drawPath(woolworth, fill)
        fill.color = pal.shade(WTC, 0.2f); canvas.drawPath(wtc, fill)
        fill.color = pal.shade(WTC_LIGHT, 0.2f); canvas.drawPath(wtcFacet, fill)
        fill.color = pal.shade(WTC, 0.2f); canvas.drawPath(wtcSpire, fill)
        windows.draw(c, withAlpha(pal.shade(GLASS, 0.24f), 0.3f))
        c.fog(0)
    }

    override fun drawBackMoving1(c: SceneContext) {
        val canvas = c.canvas
        val fill = c.fill
        val lit = c.nightLit
        gulls.draw(c, minDim)
        // Empire State tepesi gece renk değiştirir (c.t)
        val topCol = lerpColor(EMPIRE_A, EMPIRE_B, 0.5f + 0.5f * sin(c.t * 0.25f))
        fill.color = lerpColor(c.pal.shade(EMPIRE, 0.32f), topCol, lit * 0.85f)
        canvas.drawPath(empireTop, fill)
        // WTC anten yanıp sönmesi (c.t)
        if (lit > 0.02f) {
            val blink = 0.6f + 0.4f * sin(c.t * 1.5f)
            fill.color = withAlpha(0xFFFFFFFF.toInt(), lit * blink)
            canvas.drawCircle(wtcX, wtcTop - hy(0.075f), minDim * 0.003f, fill)
        }
    }

    override fun drawExtraReflection(c: SceneContext) {
        val canvas = c.canvas
        canvas.save()
        canvas.scale(1f, -1f, 0f, horizonY)
        c.fill.color = withAlpha(c.pal.shade(BRIDGE_STONE, 0.15f), 0.3f)
        canvas.drawPath(towers, c.fill)
        canvas.restore()
    }

    override fun drawOnWater(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit

        boat.draw(c, 0.12f)

        fill.color = pal.shade(BROOKLYN, 0.12f); canvas.drawPath(brooklyn, fill)
        fill.color = pal.shade(BRICK, 0.12f); canvas.drawPath(warehouses, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.3f)
            canvas.drawPath(warehouses, fill)
        }
        brooklynWindows.draw(c, pal.shade(WINDOW_DARK, 0.12f))

        // Brooklyn Köprüsü
        val wire = lerpColor(pal.shade(CABLE, 0.12f), NECKLACE_LIT, lit * 0.3f)
        c.stroke.color = wire
        c.stroke.strokeWidth = (minDim * 0.001f).coerceAtLeast(1f)
        canvas.drawLines(hangers, c.stroke)
        canvas.drawLines(stays, 0, stayCount * 4, c.stroke)
        c.stroke.strokeWidth = (minDim * 0.004f).coerceAtLeast(1.5f)
        canvas.drawPath(cable, c.stroke)
        fill.color = pal.shade(DECK, 0.12f); canvas.drawPath(deck, fill)
        fill.color = lerpColor(pal.shade(BRIDGE_STONE, 0.12f), FLOOD, lit * 0.5f)
        canvas.drawPath(towers, fill)
        if (lit > 0.02f) {
            // Kablo boyunca "inci kolye" ışıkları
            for (k in 0 until NECKLACE) {
                val r = minDim * (0.0016f + 0.0022f * k / NECKLACE)
                fill.color = withAlpha(NECKLACE_LIT, lit * 0.2f)
                canvas.drawCircle(necklaceX[k], necklaceY[k], r * 3f, fill)
                fill.color = withAlpha(NECKLACE_LIT, lit)
                canvas.drawCircle(necklaceX[k], necklaceY[k], r, fill)
            }
        }
    }

    private companion object {
        const val HANGERS = 40
        const val STAYS = 24
        const val NECKLACE = 24

        val BACK = 0xFF8F98A6.toInt()
        val BACK_B = 0xFFA79F93.toInt()
        val FRONT = 0xFF7D8796.toInt()
        val FRONT_B = 0xFF9A8E80.toInt()
        val LAND = 0xFF6D7468.toInt()
        val STONE = 0xFFC9BBA2.toInt()
        val EMPIRE = 0xFFC8BEA8.toInt()
        val EMPIRE_A = 0xFFFF6B5E.toInt()
        val EMPIRE_B = 0xFF7FB2FF.toInt()
        val CHRYSLER = 0xFFB9B4AA.toInt()
        val CHROME = 0xFFDCE2EA.toInt()
        val CROWN_LIT = 0xFFFFF2D0.toInt()
        val WTC = 0xFF7F97AE.toInt()
        val WTC_LIGHT = 0xFFA9BED2.toInt()
        val GLASS = 0xFF3F5468.toInt()
        val WATER_TOWER = 0xFF6B5546.toInt()
        val LIBERTY = 0xFF7FB3A4.toInt()
        val TORCH = 0xFFFFD27A.toInt()
        val BRIDGE_STONE = 0xFFB9A88E.toInt()
        val CABLE = 0xFF5A5F66.toInt()
        val DECK = 0xFF55595F.toInt()
        val NECKLACE_LIT = 0xFFFFF4DA.toInt()
        val BROOKLYN = 0xFF66705E.toInt()
        val BRICK = 0xFF9A5A44.toInt()
        val TAXI_YELLOW = 0xFFF2C230.toInt()
        val TAXI_CABIN = 0xFFF7DB6A.toInt()
        val TAXI_DARK = 0xFF2A2A2E.toInt()
        val QUAY = 0xFF5E5A56.toInt()
        val METAL = 0xFF2E3238.toInt()
        val WINDOW_DARK = 0xFF3A4450.toInt()
        val FLOOD = 0xFFF0D2A0.toInt()
    }
}

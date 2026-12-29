package com.duvarkagidi.canli.scene.newyork

import android.graphics.Color
import android.graphics.Path
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.multiply
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import com.duvarkagidi.canli.scene.city.Boat
import com.duvarkagidi.canli.scene.city.CityDetail
import com.duvarkagidi.canli.scene.city.Grove
import com.duvarkagidi.canli.scene.city.HouseRow
import com.duvarkagidi.canli.scene.effects.Fireworks
import com.duvarkagidi.canli.scene.effects.Surprise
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
    override val surprise = Surprise(floatArrayOf(60f, 20f, 18f, Fireworks.DURATION), intArrayOf(Surprise.ANY, Surprise.ANY, Surprise.DAY, Surprise.NIGHT), 1776L)
    override val skylineColor = BACK
    override val groundColor = QUAY
    override val metalColor = METAL
    override val lampFractions = floatArrayOf(0.13f, 0.5f, 0.87f)

    private val taxiHull = Path()
    private val taxiChecker = Path()
    private val taxiCabin = Path()
    private val taxiWindows = Path()
    override val boat = Boat(arrayOf(taxiHull, taxiChecker, taxiCabin, taxiWindows),
        intArrayOf(TAXI_YELLOW, TAXI_DARK, TAXI_CABIN, TAXI_DARK), 3)

    private val land = Path()
    // Arkadan öne üç sıra gökdelen; gövdeler tek yolda da toplanır (yansıma için)
    private val farTowers = HouseRow(FAR_TONES, ROOF_FLAT)
    private val midTowers = HouseRow(MID_TONES, ROOF_FLAT)
    private val nearTowers = HouseRow(NEAR_TONES, ROOF_FLAT)
    private val masses = Path()
    private val monShade = Path(); private val ribs = Path(); private val crownLines = Path()
    private val shoreTrees = Grove(); private val quayStone = Path(); private val piers = Path()
    private val bkRows = HouseRow(BRICK_TONES, ROOF_BRICK); private val bkBack = HouseRow(BRICK_TONES, ROOF_BRICK); private val bkTrees = Grove(); private val bkEdge = Path(); private val towerShade = Path(); private val courses = Path()
    private val props = NewYorkProps(); private val blimp = Blimp(); private val heli = Helicopter()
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
    private val waterTowersB = Path()

    override fun buildCity(rnd: Random) {
        buildTaxi()
        buildSkyline(rnd)
        buildBridge()
        buildBrooklyn(rnd)
        boat.place(this, horizonY + (waterBottom - horizonY) * 0.3f, minDim * 0.14f, 45f, 0.5f)
        trees.add(width * 0.02f, height * 0.99f, minDim * 0.38f, false, FRONT_TREES)
        trees.add(width * 0.985f, height * 0.995f, minDim * 0.32f, false, FRONT_TREES)
        props.build(width * (if (portrait) 0.27f else 0.225f), width * (if (portrait) 0.77f else 0.775f), waterBottom + (height - waterBottom) * (if (portrait) 0.32f else 0.46f), minDim)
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
        val cw = Path.Direction.CW
        land.reset(); farTowers.reset(); midTowers.reset(); nearTowers.reset(); masses.reset(); monShade.reset(); ribs.reset(); crownLines.reset(); shoreTrees.reset(); quayStone.reset(); piers.reset()
        waterTowers.reset(); backWindows.reset()
        land.addRect(0f, hz - hy(0.006f), w, hz + 2f, cw)

        /** Kademeli gökdelen: geniş gövde, üstünde bir ya da iki daralan kat; bazılarında anten ya da su deposu. */
        fun tower(row: HouseRow, x: Float, bw: Float, h: Float, cell: Float) {
            val steps = if (h > hy(0.07f)) rnd.nextInt(3) else if (rnd.nextFloat() < 0.3f) 1 else 0
            var l = x; var ww = bw; var base = hz; var left = h
            for (q in 0..steps) {
                val part = if (q == steps) left else left * (0.62f + rnd.nextFloat() * 0.12f)
                row.add(l, base, ww, part, 0f, (ww / cell).toInt().coerceAtLeast(2), (part / (cell * 1.25f)).toInt().coerceAtLeast(1), rnd)
                masses.addRect(l, base - part, l + ww, base + 1f, cw)
                base -= part; left -= part; val cutW = ww * (0.14f + rnd.nextFloat() * 0.06f); l += cutW; ww -= 2 * cutW
            }
            val top = base; val mx = l + ww / 2; val rr = rnd.nextFloat()
            if (rr < 0.16f && h > hy(0.06f)) masses.addRect(mx - md * 0.0007f, top - hy(0.018f), mx + md * 0.0007f, top, cw)
            else if (rr < 0.46f && h < hy(0.075f)) { val s = md * 0.0075f; val tx = mx - s / 2
                waterTowers.addRect(tx, top - s * 1.5f, tx + s, top - s * 0.45f, cw); CityShapes.addTriangle(waterTowers, tx - s * 0.12f, top - s * 1.5f, tx + s / 2, top - s * 2.1f, tx + s * 1.12f, top - s * 1.5f)
                for (o in floatArrayOf(0.08f, 0.80f)) waterTowers.addRect(tx + s * o, top - s * 0.5f, tx + s * (o + 0.12f), top, cw) }
        }
        fun hump(x: Float, c0: Float, wd: Float): Float { val q = (x / w - c0) / wd; return kotlin.math.exp(-q * q) }
        // Midtown puslu fonda yükselir; Lower Manhattan önde
        var x = w * 0.13f
        while (x < w) { val bw = md * (0.020f + rnd.nextFloat() * 0.016f); tower(farTowers, x, bw, hy(0.040f + 0.085f * hump(x, 0.64f, 0.17f) + 0.030f * hump(x, 0.30f, 0.12f) + rnd.nextFloat() * 0.034f), md * 0.0062f); x += bw * (0.92f + rnd.nextFloat() * 0.12f) }
        x = w * 0.15f
        while (x < w * 0.95f) { val bw = md * (0.026f + rnd.nextFloat() * 0.018f); tower(midTowers, x, bw, hy(0.030f + 0.082f * hump(x, 0.32f, 0.13f) + 0.040f * hump(x, 0.62f, 0.15f) + rnd.nextFloat() * 0.026f), md * 0.0068f); x += bw * (0.96f + rnd.nextFloat() * 0.14f) }
        x = w * 0.165f
        while (x < w * 0.92f) { if (rnd.nextFloat() < 0.12f) { x += md * 0.03f; continue }
            val bw = md * (0.024f + rnd.nextFloat() * 0.020f); tower(nearTowers, x, bw, hy(0.018f + 0.036f * hump(x, 0.34f, 0.16f) + rnd.nextFloat() * 0.022f), md * 0.0076f); x += bw * (0.98f + rnd.nextFloat() * 0.18f) }
        // Kıyı: taş set, iskeleler ve park ağaçları
        quayStone.addRect(w * 0.148f, hz - hy(0.006f), w + 2f, hz + 1f, cw)
        x = w * 0.155f; while (x < w) { if (rnd.nextFloat() < 0.78f) shoreTrees.clump(x, hz - hy(0.0045f), md * (0.0085f + rnd.nextFloat() * 0.0045f), rnd); x += md * 0.021f }
        for (q in floatArrayOf(0.205f, 0.372f, 0.405f)) { val pl = w * q; piers.addRect(pl, hz - hy(0.002f), pl + md * 0.055f, hz + hy(0.0045f), cw); piers.addRect(pl + md * 0.006f, hz - hy(0.013f), pl + md * 0.049f, hz - hy(0.002f), cw); CityShapes.addTriangle(piers, pl + md * 0.004f, hz - hy(0.013f), pl + md * 0.0275f, hz - hy(0.020f), pl + md * 0.051f, hz - hy(0.013f)) }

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

        monShade.moveTo(wtcX + wb, hz); monShade.lineTo(wtcX + wt, wtcTop); monShade.lineTo(wtcX + wt * 0.35f, wtcTop); monShade.lineTo(wtcX + wb * 0.55f, hz); monShade.close()

        // Empire State: kademeli gövde, direk ve anten
        val ex = w * 0.70f
        empire.reset(); empireTop.reset()
        empire.addRect(ex - md * 0.036f, hz - hy(0.10f), ex + md * 0.036f, hz, Path.Direction.CW)
        empire.addRect(ex - md * 0.026f, hz - hy(0.165f), ex + md * 0.026f, hz - hy(0.099f), Path.Direction.CW)
        empire.addRect(ex - md * 0.018f, hz - hy(0.20f), ex + md * 0.018f, hz - hy(0.164f), Path.Direction.CW)
        empireTop.addRect(ex - md * 0.011f, hz - hy(0.222f), ex + md * 0.011f, hz - hy(0.199f), Path.Direction.CW)
        empireTop.addRect(ex - md * 0.005f, hz - hy(0.25f), ex + md * 0.005f, hz - hy(0.221f), Path.Direction.CW)
        empire.addRect(ex - md * 0.0012f, hz - hy(0.29f), ex + md * 0.0012f, hz - hy(0.249f), Path.Direction.CW)
        for ((hw, b0, t0) in listOf(Triple(0.036f, 0f, 0.10f), Triple(0.026f, 0.10f, 0.165f), Triple(0.018f, 0.165f, 0.20f), Triple(0.011f, 0.20f, 0.222f), Triple(0.005f, 0.222f, 0.25f)))
            CityDetail.rectShade(monShade, ex - md * hw, hz - hy(t0), ex + md * hw, hz - hy(b0), 0.34f)
        for (q in -5..5) { val o = q * md * 0.0064f; val t0 = if (q * q > 16) 0.097f else if (q * q > 6) 0.162f else 0.197f; ribs.addRect(ex + o - md * 0.0011f, hz - hy(t0), ex + o + md * 0.0011f, hz - hy(0.01f), cw) }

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
        CityDetail.rectShade(monShade, cx - md * 0.017f, cTop, cx + md * 0.017f, hz, 0.34f)
        for (q in -2..2) ribs.addRect(cx + q * md * 0.0062f - md * 0.001f, cTop + hy(0.006f), cx + q * md * 0.0062f + md * 0.001f, hz - hy(0.01f), cw)
        for ((rad, dy) in listOf(r1 to 0f, r2 to r1 * 0.55f, r3 to r1 * 0.55f + r2 * 0.6f)) { CityShapes.addHalfDisc(crownLines, cx, cTop - dy + 1f, rad * 0.62f); CityDetail.domeShade(monShade, cx, cTop - dy + 1f, rad, rad) }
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
        CityDetail.rectShade(monShade, wx - md * 0.016f, hz - hy(0.12f), wx + md * 0.016f, hz, 0.34f); CityDetail.rectShade(monShade, wx - md * 0.011f, hz - hy(0.14f), wx + md * 0.011f, hz - hy(0.12f), 0.34f)
        CityShapes.addTriangle(monShade, wx, hz - hy(0.165f), wx + md * 0.011f, hz - hy(0.14f), wx + md * 0.003f, hz - hy(0.14f))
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

        // Üst üste binen gövdeler tek dış çizgiye indirilir: yansıma her karede defalarca çizilir
        val outline = Path(); if (!outline.op(masses, masses, Path.Op.UNION)) outline.addPath(masses)
        skyline.addPath(land); skyline.addPath(outline); skyline.addPath(wtc); skyline.addPath(wtcSpire)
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
        val side = Path(); val n = (((base - top) / (w * 0.13f)).toInt()).coerceIn(6, 40); val lines = Path()
        side.addRect(x + w * 0.335f, top - w * 0.06f, x + w * 0.56f, base, Path.Direction.CW); side.addRect(x - w * 0.56f, top + w * 0.05f, x + w * 0.56f, top + w * 0.085f, Path.Direction.CW)
        for (s in floatArrayOf(-1f, 1f)) side.addRect(x + s * w * 0.2f - aw / 2 - w * 0.045f, archTop + aw * 0.5f, x + s * w * 0.2f - aw / 2, archBottom, Path.Direction.CW)
        side.op(body, Path.Op.INTERSECT); towerShade.addPath(side)
        for (i in 1 until n) { val yy = top + (base - top) * i / n; lines.addRect(x - w / 2, yy, x + w / 2, yy + w * 0.012f, Path.Direction.CW) }
        lines.op(body, Path.Op.INTERSECT); courses.addPath(lines)
    }

    private fun buildBridge() {
        val w = width; val hz = horizonY; val md = minDim
        val farX = w * 0.46f
        val nearX = w * 0.84f
        val farTop = hz - hy(0.115f)
        val nearTop = hz - hy(0.25f)
        towers.reset(); towerShade.reset(); courses.reset()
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
        brooklyn.reset(); bkRows.reset(); bkBack.reset(); bkTrees.reset(); bkEdge.reset(); waterTowersB.reset()
        brooklyn.moveTo(w * 0.86f, hz + 2f)
        brooklyn.quadTo(w * 0.93f, hz - hy(0.008f), w, hz - hy(0.012f)); brooklyn.lineTo(w, waterBottom); brooklyn.lineTo(w * 0.97f, waterBottom)
        brooklyn.quadTo(w * 0.9f, hz + hy(0.07f), w * 0.86f, hz + 2f); brooklyn.close()
        // Su kenarı: t = 0 burunda, 1 önde
        fun ex(t: Float): Float { val m = 1 - t; return m * m * w * 0.86f + 2 * m * t * w * 0.9f + t * t * w * 0.97f }
        fun ey(t: Float): Float { val m = 1 - t; return m * m * (hz + 2f) + 2 * m * t * (hz + hy(0.07f)) + t * t * waterBottom }
        bkEdge.moveTo(ex(0f), ey(0f)); for (i in 1..20) bkEdge.lineTo(ex(i / 20f), ey(i / 20f))
        // Arkadan öne büyüyen kızıl tuğla sıraları (DUMBO), aralarında ağaçlar
        for (row in 0..5) {
            val t = 0.07f + row * 0.105f; val z = 0.35f + t * 1.5f; var x = ex(t) + md * 0.008f; val by = ey(t) + hy(0.002f)
            val r = if (row < 3) bkBack else bkRows
            while (x < w + md * 0.02f) {
                val bw = md * (0.030f + rnd.nextFloat() * 0.014f) * z; val bh = bw * (0.85f + rnd.nextFloat() * 0.55f)
                if (rnd.nextFloat() < 0.24f) { bkTrees.clump(x + bw * 0.4f, by, bw * 0.42f, rnd); x += bw * 0.85f; continue }
                r.add(x, by, bw, bh, 0f, 3, (bh / (bw * 0.36f)).toInt().coerceIn(2, 5), rnd, bw * 0.018f)
                if (rnd.nextFloat() < 0.3f && row < 4) { val s = bw * 0.24f; val tx = x + bw * 0.2f; val tp = by - bh; waterTowersB.addRect(tx, tp - s * 1.5f, tx + s, tp - s * 0.4f, Path.Direction.CW); CityShapes.addTriangle(waterTowersB, tx - s * 0.1f, tp - s * 1.5f, tx + s / 2, tp - s * 2.1f, tx + s * 1.1f, tp - s * 1.5f); waterTowersB.addRect(tx + s * 0.1f, tp - s * 0.45f, tx + s * 0.25f, tp, Path.Direction.CW); waterTowersB.addRect(tx + s * 0.75f, tp - s * 0.45f, tx + s * 0.9f, tp, Path.Direction.CW) }
                x += bw + md * 0.003f
            }
        }
        var q = 0.10f; while (q < 0.98f) { bkTrees.clump(ex(q) + md * (0.010f + 0.012f * q), ey(q) + md * 0.001f, md * (0.007f + 0.016f * q), rnd); q += 0.055f + 0.02f * q }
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
        drawCityGlow(c)
        farTowers.draw(c, 0.50f, 0.26f)
        fill.color = lerpColor(pal.shade(EMPIRE, 0.32f), FLOOD, lit * 0.3f); canvas.drawPath(empire, fill)
        fill.color = pal.shade(CHRYSLER, 0.32f); canvas.drawPath(chrysler, fill)
        fill.color = lerpColor(pal.shade(CHROME, 0.3f), CROWN_LIT, lit * 0.8f); canvas.drawPath(chryslerCrown, fill)
        fill.color = lerpColor(pal.shade(0xFFA8B2BE.toInt(), 0.3f), 0xFFFFFFFF.toInt(), lit * 0.8f); canvas.drawPath(crownLines, fill)
        fill.color = withAlpha(pal.shade(0xFF6E675C.toInt(), 0.30f), 0.38f * (1f - lit * 0.6f)); canvas.drawPath(ribs, fill)
        backWindows.draw(c, withAlpha(pal.shade(GLASS, 0.38f), 0f))
        midTowers.draw(c, 0.35f, 0.36f)
        fill.color = pal.shade(LAND, 0.3f); canvas.drawPath(land, fill)
        fill.color = pal.shade(WATER_TOWER, 0.24f); canvas.drawPath(waterTowers, fill)
        fill.color = pal.shade(STONE, 0.24f); canvas.drawPath(woolworth, fill)
        fill.color = pal.shade(WTC, 0.2f); canvas.drawPath(wtc, fill)
        fill.color = pal.shade(WTC_LIGHT, 0.2f); canvas.drawPath(wtcFacet, fill)
        fill.color = pal.shade(WTC, 0.2f); canvas.drawPath(wtcSpire, fill)
        windows.draw(c, withAlpha(pal.shade(GLASS, 0.24f), 0.3f))
        fill.color = CityDetail.shade(c, 0.85f); canvas.drawPath(monShade, fill)
        nearTowers.draw(c, 0.24f, 0.50f)
        fill.color = pal.shade(0xFFB9B2A2.toInt(), 0.24f); canvas.drawPath(quayStone, fill)
        shoreTrees.draw(c, 0.23f)
        fill.color = pal.shade(0xFF7E8C98.toInt(), 0.20f); canvas.drawPath(piers, fill)
        c.fog(0)
    }

    override fun drawBackMoving1(c: SceneContext) {
        val canvas = c.canvas
        val fill = c.fill
        val lit = c.nightLit
        val q = surprise.p; val d = surprise.dir; val md = minDim
        when (surprise.id) {
            BLIMP -> blimp.draw(c, width * (if (d > 0) -0.2f + 1.4f * q else 1.2f - 1.4f * q), skyTopY + (mountainTopY - skyTopY) * 0.35f + md * 0.05f, md * 0.27f, d, "MERHABA")
            HELI -> heli.draw(c, width * (if (d > 0) -0.12f + 1.24f * q else 1.12f - 1.24f * q), horizonY - hy(0.21f) - md * 0.10f * sin(q * 3.1416f), md * 0.075f, d)
            FLOCK -> drawFlock(c)
            FIREWORKS -> drawFireworks(c, 0.10f, 0.78f)
        }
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

        // Hareketsiz kıyı masaüstünde önbelleğe alınır
        val fc = c.frontCache
        if (fc != null && c.blend.fog < 0.01f) fc.draw(c, width.toInt(), height.toInt(), "ny:${c.cacheKey}:${(c.blend.overcast * 50).toInt()}") { drawBrooklyn(c) } else drawBrooklyn(c)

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
        fill.color = withAlpha(pal.shade(0xFF6E624F.toInt(), 0.10f), 0.28f); canvas.drawPath(courses, fill)
        fill.color = CityDetail.shade(c, 1f); canvas.drawPath(towerShade, fill)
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

    private fun drawBrooklyn(c: SceneContext) {
        val canvas = c.canvas; val pal = c.pal; val fill = c.fill
        fill.color = pal.shade(BROOKLYN, 0.12f); canvas.drawPath(brooklyn, fill)
        if (c.frost > 0f) { fill.color = withAlpha(c.frostColor, c.frost * 0.4f); canvas.drawPath(brooklyn, fill) }
        c.stroke.color = pal.shade(0xFF8E897C.toInt(), 0.10f); c.stroke.strokeWidth = minDim * 0.006f; canvas.drawPath(bkEdge, c.stroke)
        bkBack.draw(c, 0.17f, 0.6f)
        bkRows.draw(c, 0.11f, 0.7f)
        fill.color = pal.shade(WATER_TOWER, 0.14f); canvas.drawPath(waterTowersB, fill)
        bkTrees.draw(c, 0.12f)
    }

    override fun drawFront(c: SceneContext) {
        c.fog(2)
        promenade.draw(c, groundColor, metalColor)
        props.draw(c)
        trees.draw(c, FRONT_TREES, 0f)
    }

    private companion object {
        const val BLIMP = 0; const val HELI = 1; const val FLOCK = 2; const val FIREWORKS = 3
        val FAR_TONES = intArrayOf(0xFF93A0B0.toInt(), 0xFFA6A79F.toInt(), 0xFF8594A8.toInt(), 0xFFB2A99B.toInt())
        val MID_TONES = intArrayOf(0xFF8292A4.toInt(), 0xFFC2B49C.toInt(), 0xFFA98771.toInt(), 0xFF93A6B6.toInt(), 0xFFD3C8B2.toInt())
        val NEAR_TONES = intArrayOf(0xFFB0705A.toInt(), 0xFFD8CBB2.toInt(), 0xFF7E90A2.toInt(), 0xFFC4A888.toInt(), 0xFF9AAAB6.toInt(), 0xFFE2DACA.toInt())
        val BRICK_TONES = intArrayOf(0xFFA85C44.toInt(), 0xFF964E3C.toInt(), 0xFFBC7455.toInt(), 0xFFC9A27E.toInt())
        val ROOF_FLAT = 0xFF6D747C.toInt(); val ROOF_BRICK = 0xFF6D5A52.toInt()
        const val HANGERS = 40
        const val STAYS = 24
        const val NECKLACE = 24

        val BACK = 0xFF8F98A6.toInt()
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
        val TAXI_YELLOW = 0xFFF2C230.toInt()
        val TAXI_CABIN = 0xFFF7DB6A.toInt()
        val TAXI_DARK = 0xFF2A2A2E.toInt()
        val QUAY = 0xFF847C72.toInt()
        val METAL = 0xFF2E3238.toInt()
        val FLOOD = 0xFFF0D2A0.toInt()
    }
}

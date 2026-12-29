package com.duvarkagidi.canli.scene.london

import android.graphics.Color
import android.graphics.Path
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.SkyPalette.Companion.clamp01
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Londra, Thames kıyısından: solda Parlamento ve Big Ben (saati şehrin yerel saatini gösterir),
 * yavaşça dönen London Eye, St Paul's, Gherkin ve Shard; önde mavi geçitli
 * Tower Bridge ve üstünden geçen kırmızı çift katlı otobüs. Suda nehir teknesi.
 */
class LondonScene : CityScene() {
    override val waterTint: Int = Color.rgb(214, 214, 198)
    override val seed = 1666L
    override val surprise = Surprise(floatArrayOf(62f, 13f, 18f, Fireworks.DURATION), intArrayOf(Surprise.DAY, Surprise.DAY, Surprise.DAY, Surprise.NIGHT), 1666L)
    override val skylineColor = STONE_FAR
    override val groundColor = QUAY
    override val metalColor = METAL
    override val lampFractions = floatArrayOf(0.13f, 0.5f, 0.87f)

    private val clipHull = Path()
    private val clipStripe = Path()
    private val clipCabin = Path()
    private val clipWindows = Path()
    override val boat = Boat(arrayOf(clipHull, clipStripe, clipCabin, clipWindows),
        intArrayOf(CLIPPER_WHITE, CLIPPER_BLUE, CLIPPER_WHITE, CLIPPER_GLASS), 3)

    private val land = Path()
    // Uzakta City'nin cam kuleleri, önünde taş ve tuğla sıralar
    private val city = Path(); private val cityLight = Path(); private val cityShade = Path(); private val cityLights = WindowLights(4)
    private val farRow = HouseRow(STONE_TONES, SLATE)
    private val nearRow = HouseRow(BRICK_TONES, SLATE)
    private val fillWalls = Path()
    private val quayTrees = Grove()
    private val quayStone = Path(); private val quayLine = Path()
    private val monShade = Path(); private val monLight = Path(); private val gothicLines = Path(); private val gothicRoof = Path(); private val goldTrim = Path()
    private val gherkinLines = Path()
    // Kuzey ayağının bastığı burun ve Londra Kalesi
    private val spit = Path(); private val spitWall = Path(); private val spitGrove = Grove(); private val castle = Path(); private val castleRoof = Path(); private val castleDark = Path(); private val castleShade = Path()
    private val props = LondonProps(); private val barge = ThamesBarge(); private val arrows = RedArrows()
    private var gateL = 0f; private var gateR = 0f; private var deckH = 0f; private var open = 0f
    private val tbShade = Path(); private val tbTrim = Path()
    private val parliament = Path()
    private val bigBen = Path()
    private var clockX = 0f
    private var clockY = 0f
    private var clockR = 0f
    private val stPauls = Path()
    private val stPaulsDome = Path()
    private val gherkin = Path()
    private val shard = Path()
    private val shardFacet = Path()
    private var shardTipX = 0f
    private var shardTipY = 0f

    // London Eye
    private var eyeX = 0f
    private var eyeY = 0f
    private var eyeR = 0f
    private val eyeLegs = Path()
    private val spokes = FloatArray(SPOKES * 4)

    // Tower Bridge
    private val tbStone = Path()
    private val tbRoofs = Path()
    private val tbWindows = Path()
    private val tbBlue = Path()       // geçitler ve tabliye
    private val tbChains = Path()
    private val tbLines = FloatArray(LINES * 4)
    private var tbLineCount = 0
    private var bridgeWaterY = 0f
    private var deckTop = 0f
    private var busX = 0f
    private var busW = 0f
    private var busH = 0f
    private var busStart = 0f
    private var busEnd = 0f

    override fun buildCity(rnd: Random) {
        buildClipper()
        buildSkyline(rnd)
        buildTowerBridge()
        boat.place(this, horizonY + (waterBottom - horizonY) * 0.55f, minDim * 0.17f, 55f, 0.35f)
        trees.add(width * 0.02f, height * 0.99f, minDim * 0.38f, false, FRONT_TREES)
        trees.add(width * 0.985f, height * 0.995f, minDim * 0.34f, false, FRONT_TREES)
        props.build(width * (if (portrait) 0.27f else 0.225f), width * (if (portrait) 0.76f else 0.785f), waterBottom + (height - waterBottom) * (if (portrait) 0.32f else 0.46f), minDim)
    }

    private fun buildClipper() {
        clipHull.reset(); clipStripe.reset(); clipCabin.reset(); clipWindows.reset()
        clipHull.moveTo(-0.46f, 0f); clipHull.lineTo(0.44f, 0f); clipHull.lineTo(0.54f, -0.1f)
        clipHull.lineTo(-0.5f, -0.1f); clipHull.close()
        clipStripe.addRect(-0.49f, -0.075f, 0.5f, -0.055f, Path.Direction.CW)
        clipCabin.moveTo(-0.38f, -0.1f); clipCabin.lineTo(-0.3f, -0.22f); clipCabin.lineTo(0.28f, -0.22f)
        clipCabin.lineTo(0.38f, -0.1f); clipCabin.close()
        clipWindows.addRect(-0.3f, -0.195f, 0.28f, -0.13f, Path.Direction.CW)
    }

    private fun buildSkyline(rnd: Random) {
        val w = width; val hz = horizonY; val md = minDim
        val cw = Path.Direction.CW
        land.reset(); fillWalls.reset(); farRow.reset(); nearRow.reset(); quayTrees.reset(); quayStone.reset(); quayLine.reset()
        city.reset(); cityLight.reset(); cityShade.reset(); cityLights.reset(); monShade.reset(); monLight.reset(); gothicLines.reset(); gothicRoof.reset(); goldTrim.reset(); gherkinLines.reset()
        land.addRect(0f, hz - hy(0.004f), w, hz + 2f, cw)
        // City'nin kuleleri: peynir rendesi, telsiz ve dostları
        fun tower(cx: Float, hw: Float, h: Float, tl: Float, tr: Float) { // tl/tr: sol ve sağ tepe yükseklik oranı
            val x0 = w * cx - md * hw; val x1 = w * cx + md * hw; val t0 = hz - hy(h * tl); val t1 = hz - hy(h * tr)
            city.moveTo(x0, hz); city.lineTo(x0, t0); city.lineTo(x1, t1); city.lineTo(x1, hz); city.close()
            val m = x1 - (x1 - x0) * 0.36f; cityShade.moveTo(m, hz); cityShade.lineTo(m, t0 + (t1 - t0) * 0.64f); cityShade.lineTo(x1, t1); cityShade.lineTo(x1, hz); cityShade.close()
            cityLights.addGrid(x0, maxOf(t0, t1) + hy(0.004f), x1, hz - hy(0.03f), md * 0.0052f, md * 0.0068f, rnd, 0.5f)
        }
        tower(0.625f, 0.012f, 0.085f, 1f, 1f); tower(0.655f, 0.015f, 0.145f, 0.10f, 1f); tower(0.681f, 0.011f, 0.110f, 1f, 0.94f)
        tower(0.735f, 0.014f, 0.125f, 1f, 1f); tower(0.758f, 0.010f, 0.090f, 0.9f, 1f); tower(0.838f, 0.012f, 0.078f, 1f, 1f); tower(0.945f, 0.013f, 0.092f, 1f, 1f); tower(0.968f, 0.009f, 0.120f, 1f, 0.9f)
        run { val q = w * 0.905f; city.moveTo(q - md * 0.013f, hz); city.quadTo(q - md * 0.012f, hz - hy(0.06f), q - md * 0.020f, hz - hy(0.112f)); city.quadTo(q, hz - hy(0.124f), q + md * 0.020f, hz - hy(0.112f)); city.quadTo(q + md * 0.012f, hz - hy(0.06f), q + md * 0.013f, hz); city.close()
            cityLights.addGrid(q - md * 0.013f, hz - hy(0.10f), q + md * 0.013f, hz - hy(0.03f), md * 0.0052f, md * 0.0068f, rnd, 0.5f) }
        // Taş sıra ve önünde tuğla evler
        var x = w * 0.20f
        while (x < w) {
            val bw = md * (0.026f + rnd.nextFloat() * 0.022f); val bh = hy(0.024f + rnd.nextFloat() * 0.020f)
            farRow.add(x, hz, bw, bh, if (rnd.nextFloat() < 0.4f) bw * 0.18f else 0f, (bw / (md * 0.0075f)).toInt(), (bh / (md * 0.0085f)).toInt().coerceAtLeast(2), rnd, md * 0.0008f)
            fillWalls.addRect(x, hz - bh, x + bw, hz + 1f, cw); x += bw * (0.96f + rnd.nextFloat() * 0.08f)
        }
        x = w * 0.205f
        while (x < w) {
            if (rnd.nextFloat() < 0.14f) { x += md * 0.03f; continue }
            val bw = md * (0.020f + rnd.nextFloat() * 0.016f); val bh = hy(0.014f + rnd.nextFloat() * 0.012f)
            nearRow.add(x, hz, bw * 0.97f, bh, bw * 0.24f, if (bw > md * 0.028f) 4 else 3, 2, rnd, md * 0.0011f, inset = 0.13f)
            x += bw
        }
        quayStone.addRect(-2f, hz - hy(0.007f), w + 2f, hz + 1f, cw); quayLine.addRect(-2f, hz - hy(0.002f), w + 2f, hz - hy(0.0012f), cw)
        x = w * 0.215f; while (x < w) { if (rnd.nextFloat() < 0.80f) quayTrees.clump(x, hz - hy(0.0055f), md * (0.0085f + rnd.nextFloat() * 0.004f), rnd); x += md * 0.022f }

        // Parlamento: uzun gotik gövde, sık sivri uçlar, Victoria Kulesi
        parliament.reset()
        val pr = w * 0.17f
        parliament.addRect(0f, hz - hy(0.035f), pr, hz, Path.Direction.CW)
        gothicRoof.moveTo(0f, hz - hy(0.034f)); gothicRoof.lineTo(0f, hz - hy(0.043f)); gothicRoof.lineTo(pr - md * 0.008f, hz - hy(0.043f)); gothicRoof.lineTo(pr, hz - hy(0.034f)); gothicRoof.close()
        x = md * 0.004f
        while (x < pr) {
            gothicLines.addRect(x - md * 0.0011f, hz - hy(0.034f), x + md * 0.0011f, hz, Path.Direction.CW)
            CityShapes.addTriangle(parliament, x - md * 0.0025f, hz - hy(0.034f), x, hz - hy(0.048f), x + md * 0.0025f, hz - hy(0.034f))
            x += md * 0.012f
        }
        val vx = w * 0.035f
        parliament.addRect(vx - md * 0.016f, hz - hy(0.12f), vx + md * 0.016f, hz, Path.Direction.CW)
        for (s in floatArrayOf(-1f, 1f)) {
            val tx = vx + s * md * 0.014f
            CityShapes.addTriangle(parliament, tx - md * 0.003f, hz - hy(0.12f), tx, hz - hy(0.138f), tx + md * 0.003f, hz - hy(0.12f))
        }
        for (q in 1..2) gothicLines.addRect(0f, hz - hy(0.0345f) + q * hy(0.0115f), pr, hz - hy(0.0335f) + q * hy(0.0115f), Path.Direction.CW)
        // Ortadaki ince külahlı kule
        val ox = w * 0.105f; parliament.addRect(ox - md * 0.0085f, hz - hy(0.068f), ox + md * 0.0085f, hz - hy(0.034f), Path.Direction.CW)
        CityShapes.addTriangle(gothicRoof, ox - md * 0.0095f, hz - hy(0.068f), ox, hz - hy(0.108f), ox + md * 0.0095f, hz - hy(0.068f))
        CityDetail.rectShade(monShade, ox - md * 0.0085f, hz - hy(0.068f), ox + md * 0.0085f, hz - hy(0.034f), 0.36f)
        for (q in -1..1) gothicLines.addRect(vx + q * md * 0.0078f - md * 0.001f, hz - hy(0.118f), vx + q * md * 0.0078f + md * 0.001f, hz - hy(0.034f), Path.Direction.CW)
        for (q in 0..3) { val wy = hz - hy(0.108f) + q * hy(0.020f); for (o in intArrayOf(-1, 1)) CityShapes.addPointedArch(gothicRoof, vx + o * md * 0.0039f - md * 0.0022f, vx + o * md * 0.0039f + md * 0.0022f, wy, wy + hy(0.012f)) }
        CityDetail.rectShade(monShade, vx - md * 0.016f, hz - hy(0.12f), vx + md * 0.016f, hz - hy(0.034f), 0.32f)
        gothicLines.addRect(vx - md * 0.0009f, hz - hy(0.160f), vx + md * 0.0009f, hz - hy(0.12f), Path.Direction.CW)
        windows.addGrid(0f, hz - hy(0.03f), pr, hz - hy(0.006f), md * 0.008f, hy(0.008f), rnd, 0.7f)

        // Big Ben (Elizabeth Kulesi)
        val bx = w * 0.19f
        val bw2 = md * 0.026f
        bigBen.reset()
        bigBen.addRect(bx - bw2 / 2, hz - hy(0.13f), bx + bw2 / 2, hz, Path.Direction.CW)
        bigBen.addRect(bx - bw2 * 0.64f, hz - hy(0.162f), bx + bw2 * 0.64f, hz - hy(0.129f), Path.Direction.CW)
        bigBen.addRect(bx - bw2 * 0.55f, hz - hy(0.183f), bx + bw2 * 0.55f, hz - hy(0.161f), Path.Direction.CW)
        CityShapes.addTriangle(bigBen, bx - bw2 * 0.58f, hz - hy(0.182f), bx, hz - hy(0.232f), bx + bw2 * 0.58f, hz - hy(0.182f))
        for (s in floatArrayOf(-1f, 1f)) {
            val tx = bx + s * bw2 * 0.52f
            CityShapes.addTriangle(bigBen, tx - md * 0.002f, hz - hy(0.182f), tx, hz - hy(0.195f), tx + md * 0.002f, hz - hy(0.182f))
        }
        bigBen.addRect(bx - md * 0.0008f, hz - hy(0.245f), bx + md * 0.0008f, hz - hy(0.23f), Path.Direction.CW)
        CityDetail.rectShade(monShade, bx - bw2 / 2, hz - hy(0.13f), bx + bw2 / 2, hz, 0.34f); CityDetail.rectShade(monShade, bx - bw2 * 0.64f, hz - hy(0.162f), bx + bw2 * 0.64f, hz - hy(0.129f), 0.26f)
        for (q in -2..2) gothicLines.addRect(bx + q * bw2 * 0.21f - md * 0.0006f, hz - hy(0.127f), bx + q * bw2 * 0.21f + md * 0.0006f, hz - hy(0.01f), Path.Direction.CW)
        for (q in 0..4) goldTrim.addRect(bx - bw2 * 0.5f, hz - hy(0.108f) + q * hy(0.022f), bx + bw2 * 0.5f, hz - hy(0.1068f) + q * hy(0.022f), Path.Direction.CW)
        goldTrim.addRect(bx - bw2 * 0.66f, hz - hy(0.1635f), bx + bw2 * 0.66f, hz - hy(0.161f), Path.Direction.CW); goldTrim.addRect(bx - bw2 * 0.66f, hz - hy(0.1305f), bx + bw2 * 0.66f, hz - hy(0.128f), Path.Direction.CW)
        goldTrim.addCircle(bx, hz - hy(0.1455f), md * 0.0122f, Path.Direction.CW)
        // Sivri külah arduvaz: gövdeden ayrı renkte
        CityShapes.addTriangle(gothicRoof, bx - bw2 * 0.58f, hz - hy(0.182f), bx, hz - hy(0.232f), bx + bw2 * 0.58f, hz - hy(0.182f))
        CityShapes.addTriangle(monShade, bx, hz - hy(0.232f), bx + bw2 * 0.58f, hz - hy(0.182f), bx + bw2 * 0.10f, hz - hy(0.182f))
        for (q in -1..1) CityShapes.addPointedArch(gothicRoof, bx + q * bw2 * 0.30f - bw2 * 0.09f, bx + q * bw2 * 0.30f + bw2 * 0.09f, hz - hy(0.179f), hz - hy(0.165f))
        clockX = bx; clockY = hz - hy(0.1455f); clockR = md * 0.0105f

        // London Eye
        eyeR = md * 0.14f
        eyeX = w * (if (portrait) 0.37f else 0.325f)
        eyeY = hz - hy(0.008f) - eyeR
        eyeLegs.reset()
        val legW = md * 0.004f
        for (s in floatArrayOf(-1f, 1f)) {
            val fx = eyeX + s * eyeR * 0.38f
            eyeLegs.moveTo(eyeX - legW, eyeY); eyeLegs.lineTo(eyeX + legW, eyeY)
            eyeLegs.lineTo(fx + legW * 1.5f, hz); eyeLegs.lineTo(fx - legW * 1.5f, hz); eyeLegs.close()
        }
        eyeLegs.addRect(eyeX - eyeR * 0.5f, hz - hy(0.006f), eyeX + eyeR * 0.5f, hz, Path.Direction.CW)

        // St Paul's: kubbe, fener ve iki batı kulesi
        val sx = w * (if (portrait) 0.57f else 0.575f)
        stPauls.reset(); stPaulsDome.reset()
        stPauls.addRect(sx - md * 0.032f, hz - hy(0.03f), sx + md * 0.032f, hz, Path.Direction.CW)
        stPauls.addRect(sx - md * 0.019f, hz - hy(0.05f), sx + md * 0.019f, hz - hy(0.029f), Path.Direction.CW)
        for (s in floatArrayOf(-1f, 1f)) {
            val tx = sx + s * md * 0.027f
            stPauls.addRect(tx - md * 0.005f, hz - hy(0.05f), tx + md * 0.005f, hz - hy(0.029f), Path.Direction.CW)
            CityShapes.addHalfDisc(stPaulsDome, tx, hz - hy(0.05f), md * 0.005f)
        }
        CityShapes.addHalfEllipse(stPaulsDome, sx, hz - hy(0.0495f), md * 0.017f, hy(0.026f))
        CityDetail.domeShade(monShade, sx, hz - hy(0.0495f), md * 0.017f, hy(0.026f)); CityDetail.domeLight(monLight, sx, hz - hy(0.0495f), md * 0.017f, hy(0.026f))
        CityDetail.rectShade(monShade, sx - md * 0.032f, hz - hy(0.03f), sx + md * 0.032f, hz, 0.2f); CityDetail.rectShade(monShade, sx - md * 0.019f, hz - hy(0.05f), sx + md * 0.019f, hz - hy(0.03f), 0.3f)
        for (q in -3..3) gothicLines.addRect(sx + q * md * 0.0052f - md * 0.0008f, hz - hy(0.047f), sx + q * md * 0.0052f + md * 0.0008f, hz - hy(0.031f), Path.Direction.CW)
        stPaulsDome.addRect(sx - md * 0.0028f, hz - hy(0.088f), sx + md * 0.0028f, hz - hy(0.074f), Path.Direction.CW)
        stPaulsDome.addRect(sx - md * 0.0008f, hz - hy(0.097f), sx + md * 0.0008f, hz - hy(0.087f), Path.Direction.CW)

        // Gherkin: mermi biçimi
        val gx = w * 0.7f
        gherkin.reset()
        gherkin.addRect(gx - md * 0.013f, hz - hy(0.07f), gx + md * 0.013f, hz, Path.Direction.CW)
        CityShapes.addHalfEllipse(gherkin, gx, hz - hy(0.0695f), md * 0.013f, hy(0.035f))
        for (q in 0..5) { gherkinLines.moveTo(gx - md * 0.013f, hz - hy(0.012f + 0.014f * q)); gherkinLines.quadTo(gx, hz - hy(0.030f + 0.014f * q), gx + md * 0.013f, hz - hy(0.034f + 0.0125f * q)) }
        CityDetail.rectShade(monShade, gx - md * 0.013f, hz - hy(0.07f), gx + md * 0.013f, hz, 0.36f); CityDetail.domeShade(monShade, gx, hz - hy(0.0695f), md * 0.013f, hy(0.035f))
        windows.addGrid(gx - md * 0.012f, hz - hy(0.09f), gx + md * 0.012f, hz - hy(0.006f), md * 0.006f, hy(0.007f), rnd, 0.6f)

        // Shard: ince cam piramit, kırık uç
        val shx = w * 0.79f
        shard.reset(); shardFacet.reset()
        shardTipX = shx; shardTipY = hz - hy(0.31f)
        shard.moveTo(shx - md * 0.032f, hz); shard.lineTo(shx - md * 0.004f, hz - hy(0.30f))
        shard.lineTo(shx, hz - hy(0.285f)); shard.lineTo(shx + md * 0.003f, shardTipY)
        shard.lineTo(shx + md * 0.032f, hz); shard.close()
        shardFacet.moveTo(shx - md * 0.032f, hz); shardFacet.lineTo(shx - md * 0.004f, hz - hy(0.30f))
        shardFacet.lineTo(shx - md * 0.001f, hz - hy(0.29f)); shardFacet.lineTo(shx - md * 0.006f, hz); shardFacet.close()
        windows.addGrid(shx - md * 0.02f, hz - hy(0.18f), shx + md * 0.02f, hz - hy(0.006f), md * 0.007f, hy(0.008f), rnd, 0.55f)

        skyline.addPath(land); skyline.addPath(fillWalls); skyline.addPath(city); skyline.addPath(parliament); skyline.addPath(bigBen)
        skyline.addPath(stPauls); skyline.addPath(stPaulsDome); skyline.addPath(gherkin); skyline.addPath(shard)
        skyline.addCircle(eyeX, eyeY, eyeR, Path.Direction.CW)
        skyline.addCircle(eyeX, eyeY, eyeR * 0.93f, Path.Direction.CCW)
        mountainTopY = minOf(shardTipY, eyeY - eyeR, hz - hy(0.245f))
    }

    private fun buildTowerBridge() {
        val w = width; val hz = horizonY; val md = minDim
        bridgeWaterY = hz + hy(0.045f)
        val tw = md * 0.052f
        val bodyTop = hz - (if (portrait) hy(0.095f) else hy(0.116f))
        val x1 = if (portrait) w * 0.62f else w * 0.745f - md * 0.108f
        val x2 = if (portrait) w * 0.88f else w * 0.745f + md * 0.108f
        tbShade.reset(); tbTrim.reset()
        deckTop = bridgeWaterY - hy(0.024f)
        deckH = hy(0.006f); gateL = x1 + tw * 0.46f; gateR = x2 - tw * 0.46f
        tbStone.reset(); tbRoofs.reset(); tbWindows.reset(); tbBlue.reset(); tbChains.reset()
        tbLineCount = 0

        for (x in floatArrayOf(x1, x2)) {
            tbStone.addRect(x - tw / 2, bodyTop, x + tw / 2, bridgeWaterY, Path.Direction.CW)
            tbStone.addRect(x - tw * 0.75f, bridgeWaterY - hy(0.01f), x + tw * 0.75f, bridgeWaterY + hy(0.004f), Path.Direction.CW)
            CityDetail.rectShade(tbShade, x - tw / 2, bodyTop, x + tw / 2, bridgeWaterY - hy(0.01f), 0.30f); CityDetail.rectShade(tbShade, x - tw * 0.75f, bridgeWaterY - hy(0.01f), x + tw * 0.75f, bridgeWaterY + hy(0.004f), 0.24f)
            tbShade.addRect(x - tw / 2, bodyTop + hy(0.004f), x + tw / 2, bodyTop + hy(0.0065f), Path.Direction.CW)
            for (q in 1..3) tbTrim.addRect(x - tw * 0.52f, bodyTop + hy(0.0095f) + q * hy(0.022f) - hy(0.0009f), x + tw * 0.52f, bodyTop + hy(0.0095f) + q * hy(0.022f) + hy(0.0009f), Path.Direction.CW)
            CityShapes.addTriangle(tbShade, x, bodyTop - hy(0.05f), x + tw * 0.42f, bodyTop, x + tw * 0.08f, bodyTop)
            // Piramit çatı ve köşe kuleleri
            CityShapes.addTriangle(tbRoofs, x - tw * 0.42f, bodyTop, x, bodyTop - hy(0.05f), x + tw * 0.42f, bodyTop)
            tbRoofs.addRect(x - md * 0.001f, bodyTop - hy(0.06f), x + md * 0.001f, bodyTop - hy(0.048f), Path.Direction.CW)
            for (s in floatArrayOf(-1f, 1f)) {
                val tx = x + s * tw * 0.42f
                tbStone.addRect(tx - tw * 0.09f, bodyTop - hy(0.012f), tx + tw * 0.09f, bodyTop + hy(0.01f), Path.Direction.CW)
                CityShapes.addTriangle(tbRoofs, tx - tw * 0.1f, bodyTop - hy(0.012f), tx, bodyTop - hy(0.03f), tx + tw * 0.1f, bodyTop - hy(0.012f))
            }
            // Gotik pencereler ve yolun geçtiği kemer
            for (row in 0 until 3) for (col in -1..1 step 2) {
                val wx = x + col * tw * 0.2f
                val wy = bodyTop + hy(0.012f) + row * hy(0.022f)
                CityShapes.addPointedArch(tbWindows, wx - tw * 0.06f, wx + tw * 0.06f, wy, wy + hy(0.014f))
            }
            CityShapes.addPointedArch(tbWindows, x - tw * 0.22f, x + tw * 0.22f, deckTop - hy(0.03f), deckTop)
        }
        // Üst geçitler (iki bar) ve kafes
        val y1 = bodyTop + hy(0.012f)
        val y2 = y1 + hy(0.016f)
        val barH = hy(0.005f)
        tbBlue.addRect(x1 + tw / 2, y1, x2 - tw / 2, y1 + barH, Path.Direction.CW)
        tbBlue.addRect(x1 + tw / 2, y2, x2 - tw / 2, y2 + barH, Path.Direction.CW)
        var lx = x1 + tw / 2
        var up = true
        val step = (x2 - x1 - tw) / 12f
        while (lx < x2 - tw / 2 - 1f) {
            addLine(lx, if (up) y1 + barH else y2, lx + step, if (up) y2 else y1 + barH)
            lx += step; up = !up
        }
        // Tabliye
        // Kuleler arası açılır kanatlar ayrı çizilir
        val abut = x1 - md * 0.235f
        tbBlue.addRect(abut, deckTop, gateL, deckTop + deckH, Path.Direction.CW); tbBlue.addRect(gateR, deckTop, w * 1.05f, deckTop + deckH, Path.Direction.CW)
        buildSpit(abut)
        // Yan açıklıkların asma zincirleri ve askıları
        val attach = bodyTop + hy(0.03f)
        val xl = abut + md * 0.018f; val xr = x2 + md * 0.235f
        tbChains.moveTo(x1 - tw / 2, attach)
        tbChains.quadTo((x1 + xl) / 2, deckTop + hy(0.004f), xl, deckTop - hy(0.012f))
        tbChains.moveTo(x2 + tw / 2, attach)
        tbChains.quadTo((x2 + xr) / 2, deckTop + hy(0.004f), xr, deckTop - hy(0.012f))
        for (i in 1..6) {
            for (side in 0..1) {
                val x0 = if (side == 0) x1 - tw / 2 else x2 + tw / 2
                val xe = if (side == 0) xl else xr
                val u = i / 7f
                val m = 1 - u
                val cx = (x0 + xe) / 2
                val px = m * m * x0 + 2 * m * u * cx + u * u * xe
                val py = m * m * attach + 2 * m * u * (deckTop + hy(0.004f)) + u * u * (deckTop - hy(0.012f))
                addLine(px, py, px, deckTop)
            }
        }
        busW = md * 0.032f
        busH = md * 0.022f
        busStart = abut - md * 0.02f
        busEnd = w * 1.04f
        busX = busStart + md * 0.08f
    }

    /** Karşı kıyıdan köprünün kuzey ucuna uzanan burun: üstünde Londra Kalesi. */
    private fun buildSpit(abut: Float) {
        val hz = horizonY; val md = minDim; val cw = Path.Direction.CW; val rnd = Random(1078L)
        for (p in arrayOf(spit, spitWall, castle, castleRoof, castleDark, castleShade)) p.reset(); spitGrove.reset()
        val r = abut + md * 0.030f; val l = abut - md * 0.165f; val yb = bridgeWaterY + hy(0.002f)
        spit.moveTo(l - md * 0.05f, hz - 1f); spit.lineTo(r - md * 0.010f, hz - 1f); spit.lineTo(r, yb); spit.lineTo(l + md * 0.050f, yb); spit.quadTo(l + md * 0.004f, hz + (yb - hz) * 0.35f, l - md * 0.05f, hz - 1f); spit.close()
        spitWall.moveTo(r, yb - hy(0.012f)); spitWall.lineTo(r, yb + hy(0.004f)); spitWall.lineTo(l + md * 0.048f, yb + hy(0.004f)); spitWall.quadTo(l + md * 0.010f, hz + (yb - hz) * 0.50f, l - md * 0.02f, hz + hy(0.004f)); spitWall.quadTo(l + md * 0.018f, hz + (yb - hz) * 0.32f, l + md * 0.052f, yb - hy(0.012f)); spitWall.close()
        // Beyaz Kule: kare gövde, dört köşe kulesi
        val u = md * 0.0165f; val cx = abut - md * 0.072f; val b = yb - hy(0.012f)
        castle.addRect(cx - 1.7f * u, b - 2.5f * u, cx + 1.7f * u, b, cw)
        for (i in 0 until 8) castle.addRect(cx - 1.7f * u + i * 0.45f * u, b - 2.68f * u, cx - 1.45f * u + i * 0.45f * u, b - 2.45f * u, cw)
        for (q in floatArrayOf(-1.62f, -0.62f, 0.70f, 1.62f)) { val hh = if (q == -0.62f || q == 0.70f) 3.25f else 3.45f
            castle.addRect(cx + (q - 0.27f) * u, b - hh * u, cx + (q + 0.27f) * u, b, cw); CityDetail.rectShade(castleShade, cx + (q - 0.27f) * u, b - hh * u, cx + (q + 0.27f) * u, b, 0.36f)
            CityShapes.addHalfEllipse(castleRoof, cx + q * u, b - hh * u, 0.34f * u, 0.46f * u); castleRoof.addRect(cx + (q - 0.03f) * u, b - (hh + 0.85f) * u, cx + (q + 0.03f) * u, b - hh * u, cw) }
        for (row in 0..1) for (i in 0..5) { val q = -1.12f + i * 0.45f; castleDark.addRect(cx + (q - 0.07f) * u, b - (2.05f - row * 0.85f) * u, cx + (q + 0.07f) * u, b - (1.70f - row * 0.85f) * u, cw) }
        // Dış sur ve ağaçlar
        castle.addRect(l + md * 0.045f, b - 0.75f * u, abut - md * 0.006f, b + 1f, cw); var x = l + md * 0.045f
        while (x < abut - md * 0.012f) { castle.addRect(x, b - 0.92f * u, x + 0.26f * u, b - 0.70f * u, cw); x += 0.48f * u }
        castleShade.addRect(l + md * 0.045f, b - 0.20f * u, abut - md * 0.006f, b + 1f, cw)
        // Köprünün kemerli giriş kapısı
        castle.addRect(abut - md * 0.004f, deckTop - hy(0.040f), abut + md * 0.026f, yb, cw); CityShapes.addPointedArch(castleDark, abut + md * 0.004f, abut + md * 0.018f, deckTop - hy(0.026f), deckTop)
        for (q in floatArrayOf(0f, 0.022f)) CityShapes.addTriangle(castleRoof, abut + md * (q - 0.005f), deckTop - hy(0.040f), abut + md * q, deckTop - hy(0.056f), abut + md * (q + 0.005f), deckTop - hy(0.040f))
        CityDetail.rectShade(castleShade, abut - md * 0.004f, deckTop - hy(0.040f), abut + md * 0.026f, yb, 0.3f)
        for (i in 0..5) spitGrove.clump(l + md * (0.010f + 0.011f * i), hz + (yb - hz) * (0.18f + 0.13f * i), md * (0.010f + 0.0012f * i), rnd)
        for (i in 0..3) spitGrove.clump(l + md * (0.068f + 0.030f * i), yb - hy(0.006f), md * (0.0085f + 0.003f * rnd.nextFloat()), rnd)
    }

    private fun addLine(x0: Float, y0: Float, x1: Float, y1: Float) {
        if (tbLineCount >= LINES) return
        val k = tbLineCount * 4
        tbLines[k] = x0; tbLines[k + 1] = y0; tbLines[k + 2] = x1; tbLines[k + 3] = y1
        tbLineCount++
    }

    override fun updateCity(c: SceneContext) {
        // Gemi geçerken kanatlar açılır, otobüs kulenin önünde bekler
        val tm = surprise.time
        val want = if (surprise.id == BARGE && tm > 14f && tm < 46f) 1f else 0f
        val onSpan = busX + busW / 2 > gateL - minDim * 0.03f && busX - busW / 2 < gateR + minDim * 0.01f
        if (want > open) { if (!onSpan || busX < gateL) open = (open + c.dt / 6f).coerceAtMost(1f) } else if (want < open) open = (open - c.dt / 6f).coerceAtLeast(0f)
        val waiting = (surprise.id == BARGE && tm > 9f && tm < 46f || open > 0.01f) && busX + busW / 2 <= gateL - minDim * 0.026f
        val next = busX + minDim * 0.03f * c.dt
        busX = if (waiting) minOf(next, maxOf(busX, gateL - minDim * 0.032f - busW / 2)) else next
        if (busX > busEnd) busX = busStart
    }

    // ---------------- Çizim ----------------

    override val splitBack = true

    override fun drawBackStatic1(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit
        drawCityGlow(c)
        fill.color = pal.shade(GLASS_TOWER, 0.52f); canvas.drawPath(city, fill)
        fill.color = CityDetail.shade(c, 0.5f); canvas.drawPath(cityShade, fill)
        cityLights.draw(c, withAlpha(pal.shade(WINDOW_DARK, 0.5f), 0.16f), alpha = 0.7f)
        fill.color = pal.shade(SHARD, 0.36f); canvas.drawPath(shard, fill)
        fill.color = pal.shade(SHARD_LIGHT, 0.36f); canvas.drawPath(shardFacet, fill)
        if (lit > 0.02f) {
            fill.color = withAlpha(0xFFFFFFFF.toInt(), lit * 0.8f)
            canvas.drawCircle(shardTipX, shardTipY + hy(0.012f), minDim * 0.004f, fill)
            fill.color = withAlpha(0xFFFFFFFF.toInt(), lit * 0.2f)
            canvas.drawCircle(shardTipX, shardTipY + hy(0.012f), minDim * 0.014f, fill)
        }
        farRow.draw(c, 0.38f, 0.40f)
        fill.color = pal.shade(LAND, 0.3f); canvas.drawPath(land, fill)
        fill.color = pal.shade(GHERKIN, 0.3f); canvas.drawPath(gherkin, fill)
        c.stroke.color = pal.shade(SHARD_LIGHT, 0.30f); c.stroke.strokeWidth = (minDim * 0.0011f).coerceAtLeast(1f); canvas.drawPath(gherkinLines, c.stroke)
        fill.color = lerpColor(pal.shade(ST_PAULS, 0.3f), FLOOD, lit * 0.55f); canvas.drawPath(stPauls, fill)
        fill.color = lerpColor(pal.shade(DOME, 0.3f), multiply(FLOOD, DOME_LIT), lit * 0.55f); canvas.drawPath(stPaulsDome, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.5f)
            canvas.drawPath(stPaulsDome, fill)
        }
        windows.draw(c, withAlpha(pal.shade(WINDOW_DARK, 0.3f), 0.2f))
        // Parliament ve Big Ben gövdesi; saat kadranı+akrep drawBackMoving1'de üstüne çizilir
        fill.color = lerpColor(pal.shade(GOTHIC, 0.26f), FLOOD, lit * 0.6f); canvas.drawPath(parliament, fill)
        fill.color = lerpColor(pal.shade(GOTHIC, 0.24f), FLOOD, lit * 0.6f); canvas.drawPath(bigBen, fill)
        fill.color = withAlpha(pal.shade(0xFF8A7448.toInt(), 0.25f), 0.42f); canvas.drawPath(gothicLines, fill)
        fill.color = lerpColor(pal.shade(SLATE, 0.24f), multiply(FLOOD, DOME_LIT), lit * 0.45f); canvas.drawPath(gothicRoof, fill)
        fill.color = lerpColor(pal.shade(0xFFDDA940.toInt(), 0.2f), 0xFFFFD98A.toInt(), lit * 0.7f); canvas.drawPath(goldTrim, fill)
        fill.color = CityDetail.shade(c, 0.9f); canvas.drawPath(monShade, fill)
        fill.color = withAlpha(pal.shade(0xFFFFFFFF.toInt(), 0.2f), 0.22f); canvas.drawPath(monLight, fill)
        nearRow.draw(c, 0.26f, 0.55f)
        fill.color = pal.shade(0xFFC3BBA9.toInt(), 0.25f); canvas.drawPath(quayStone, fill)
        fill.color = pal.shade(0xFF8E8676.toInt(), 0.25f); canvas.drawPath(quayLine, fill)
        quayTrees.draw(c, 0.24f)
        c.fog(0)
    }

    override fun drawBackMoving1(c: SceneContext) {
        when (surprise.id) {
            ARROWS -> arrows.draw(c, surprise.time, surprise.dir, width, skyTopY + (mountainTopY - skyTopY) * 0.45f + minDim * 0.04f, minDim)
            FLOCK -> drawFlock(c)
            FIREWORKS -> drawFireworks(c, 0.08f, 0.60f)
        }
        gulls.draw(c, minDim)
        drawEye(c)
        drawClock(c)
    }

    private fun drawEye(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val lit = c.nightLit
        val led = lerpColor(EYE_PINK, EYE_BLUE, 0.5f + 0.5f * sin(c.t * 0.3f))
        val frame = lerpColor(pal.shade(EYE_WHITE, 0.26f), led, lit * 0.85f)

        c.fill.color = pal.shade(EYE_WHITE, 0.28f)
        canvas.drawPath(eyeLegs, c.fill)

        // Jant, iç halka ve dönen teller (6 dakikada bir tur)
        val a0 = c.t * (2f * PI.toFloat() / 360f)
        for (k in 0 until SPOKES) {
            val a = a0 + k * (2f * PI.toFloat() / SPOKES)
            val i = k * 4
            spokes[i] = eyeX; spokes[i + 1] = eyeY
            spokes[i + 2] = eyeX + cos(a) * eyeR; spokes[i + 3] = eyeY + sin(a) * eyeR
        }
        c.stroke.color = withAlpha(frame, 0.8f)
        c.stroke.strokeWidth = (minDim * 0.0009f).coerceAtLeast(1f)
        canvas.drawLines(spokes, c.stroke)
        c.stroke.color = frame
        c.stroke.strokeWidth = (minDim * 0.0035f).coerceAtLeast(1.5f)
        canvas.drawCircle(eyeX, eyeY, eyeR, c.stroke)
        c.stroke.strokeWidth = (minDim * 0.0015f).coerceAtLeast(1f)
        canvas.drawCircle(eyeX, eyeY, eyeR * 0.93f, c.stroke)

        // Kapsüller jantın dışında
        val capW = minDim * 0.0065f
        val capH = minDim * 0.0045f
        c.fill.color = lerpColor(pal.shade(CAPSULE, 0.26f), CAPSULE_LIT, lit)
        for (k in 0 until CAPSULES) {
            val a = a0 + k * (2f * PI.toFloat() / CAPSULES)
            val px = eyeX + cos(a) * eyeR * 1.03f
            val py = eyeY + sin(a) * eyeR * 1.03f
            canvas.drawOval(px - capW, py - capH, px + capW, py + capH, c.fill)
        }
        c.fill.color = pal.shade(EYE_WHITE, 0.26f)
        canvas.drawCircle(eyeX, eyeY, minDim * 0.006f, c.fill)
    }

    /** Big Ben'in kadranı: şehrin yerel saatini gösterir, gece içten aydınlanır. */
    private fun drawClock(c: SceneContext) {
        val canvas = c.canvas
        val lit = c.nightLit
        c.fill.color = lerpColor(c.pal.shade(CLOCK_FACE, 0.2f), CLOCK_LIT, lit)
        canvas.drawCircle(clockX, clockY, clockR, c.fill)
        val minutes = c.localMinutes
        val hourA = ((minutes / 60f) % 12f) / 12f * 2f * PI.toFloat() - PI.toFloat() / 2
        val minA = (minutes % 60f) / 60f * 2f * PI.toFloat() - PI.toFloat() / 2
        c.stroke.color = c.pal.shade(HANDS, 0.1f)
        c.stroke.strokeWidth = (clockR * 0.16f).coerceAtLeast(1f)
        canvas.drawLine(clockX, clockY, clockX + cos(hourA) * clockR * 0.55f, clockY + sin(hourA) * clockR * 0.55f, c.stroke)
        c.stroke.strokeWidth = (clockR * 0.1f).coerceAtLeast(1f)
        canvas.drawLine(clockX, clockY, clockX + cos(minA) * clockR * 0.85f, clockY + sin(minA) * clockR * 0.85f, c.stroke)
    }

    override fun drawExtraReflection(c: SceneContext) {
        val canvas = c.canvas
        canvas.save()
        canvas.scale(1f, -1f, 0f, bridgeWaterY)
        c.fill.color = withAlpha(c.pal.shade(TB_STONE, 0.15f), 0.35f)
        canvas.drawPath(tbStone, c.fill)
        canvas.drawPath(tbRoofs, c.fill)
        canvas.restore()
    }

    override fun drawOnWater(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit

        drawSpit(c)
        // Mavna köprünün arkasına geçtiyse önce o
        val tm = surprise.time; val bargeOn = surprise.id == BARGE
        if (bargeOn && tm >= 27f) drawBarge(c, tm)
        // Tower Bridge
        val blue = lerpColor(pal.shade(TB_BLUE, 0.14f), TB_BLUE_LIT, lit * 0.6f)
        c.stroke.color = blue
        c.stroke.strokeWidth = (minDim * 0.0012f).coerceAtLeast(1f)
        canvas.drawLines(tbLines, 0, tbLineCount * 4, c.stroke)
        c.stroke.strokeWidth = (minDim * 0.005f).coerceAtLeast(1.5f)
        canvas.drawPath(tbChains, c.stroke)
        fill.color = blue
        canvas.drawPath(tbBlue, fill)
        // Açılır kanatlar
        val leaf = (gateR - gateL) / 2; val e = open * open * (3f - 2f * open)
        for (o in intArrayOf(1, -1)) { val px = if (o > 0) gateL else gateR; canvas.save(); canvas.translate(px, deckTop + deckH / 2); canvas.rotate(-o * 78f * e); canvas.drawRect(if (o > 0) 0f else -leaf, -deckH / 2, if (o > 0) leaf else 0f, deckH / 2, fill); canvas.restore() }
        fill.color = lerpColor(pal.shade(TB_STONE, 0.14f), FLOOD, lit * 0.6f)
        canvas.drawPath(tbStone, fill)
        fill.color = withAlpha(pal.shade(0xFF9C927C.toInt(), 0.12f), 0.7f); canvas.drawPath(tbTrim, fill)
        fill.color = lerpColor(pal.shade(TB_ROOF, 0.14f), multiply(FLOOD, DOME_LIT), lit * 0.5f)
        canvas.drawPath(tbRoofs, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.5f)
            canvas.drawPath(tbRoofs, fill)
        }
        fill.color = lerpColor(pal.shade(WINDOW_DARK, 0.14f), WindowLights.WARM, lit * 0.7f)
        canvas.drawPath(tbWindows, fill)
        fill.color = CityDetail.shade(c, 1f); canvas.drawPath(tbShade, fill)

        // Kırmızı çift katlı otobüs; köprünün uçlarında yavaşça belirir/kaybolur
        val span = busEnd - busStart
        val fade = clamp01(minOf(busX - busStart, busEnd - busX) / (span * 0.06f))
        if (fade > 0.01f) {
            val bx = busX - busW / 2
            val by = deckTop - busH
            fill.color = withAlpha(pal.shade(BUS_RED, 0.12f), fade)
            canvas.drawRect(bx, by, bx + busW, deckTop, fill)
            fill.color = withAlpha(lerpColor(pal.shade(WINDOW_DARK, 0.12f), WindowLights.WARM, lit), fade)
            canvas.drawRect(bx + busW * 0.06f, by + busH * 0.12f, bx + busW * 0.94f, by + busH * 0.36f, fill)
            canvas.drawRect(bx + busW * 0.06f, by + busH * 0.52f, bx + busW * 0.94f, by + busH * 0.74f, fill)
        }

        if (bargeOn && tm < 27f) drawBarge(c, tm)
        boat.draw(c, 0.1f)
    }

    private fun drawSpit(c: SceneContext) {
        val canvas = c.canvas; val pal = c.pal; val fill = c.fill; val lit = c.nightLit
        fill.color = pal.shade(0xFF7C9460.toInt(), 0.20f); canvas.drawPath(spit, fill)
        if (c.frost > 0f) { fill.color = withAlpha(c.frostColor, c.frost * 0.4f); canvas.drawPath(spit, fill) }
        fill.color = pal.shade(0xFFB3AA96.toInt(), 0.18f); canvas.drawPath(spitWall, fill)
        fill.color = lerpColor(pal.shade(0xFFD8CDB4.toInt(), 0.20f), FLOOD, lit * 0.6f); canvas.drawPath(castle, fill)
        fill.color = lerpColor(pal.shade(TB_ROOF, 0.18f), multiply(FLOOD, DOME_LIT), lit * 0.4f); canvas.drawPath(castleRoof, fill)
        fill.color = lerpColor(pal.shade(WINDOW_DARK, 0.2f), WindowLights.WARM, lit * 0.8f); canvas.drawPath(castleDark, fill)
        fill.color = CityDetail.shade(c, 0.95f); canvas.drawPath(castleShade, fill)
        spitGrove.draw(c, 0.19f)
    }

    /** 0-20 sn yandan gelir, 20-27 döner, 27-48 kanatların arasından uzaklaşır, sonra kulenin arkasına süzülür. */
    private fun drawBarge(c: SceneContext, tm: Float) {
        fun sm(v: Float): Float { val x = clamp01(v); return x * x * (3f - 2f * x) }
        val mid = (gateL + gateR) / 2; val md = minDim
        val near = bridgeWaterY + (waterBottom - horizonY) * 0.17f; val far = horizonY + hy(0.012f)
        val u = clamp01(tm / 24f); val e = 1f - (1f - u) * (1f - u) * 0.999f
        val turnBack = sm((tm - 19f) / 6f); val turnSide = sm((tm - 44f) / 4f)
        val go = clamp01((tm - 23f) / 23f); val y = near + (far - near) * (go * (2f - go) * 0.5f + go * 0.5f)
        val s = md * (0.052f + 0.100f * clamp01((y - far) / (near - far)))
        val x = -md * 0.12f + (mid + md * 0.12f) * e + (if (tm > 45f) (tm - 45f) * md * 0.022f else 0f)
        val end = clamp01((62f - tm) / 3f)
        if (end <= 0f) return
        barge.draw(c, x, y, s * (0.4f + 0.6f * sm(end)), turnBack * (1f - turnSide), 1f, 0.10f + 0.18f * go)
    }

    override fun drawFront(c: SceneContext) {
        c.fog(2)
        promenade.draw(c, groundColor, metalColor)
        props.draw(c)
        trees.draw(c, FRONT_TREES, 0f)
    }

    private companion object {
        const val SPOKES = 16
        const val CAPSULES = 32
        const val LINES = 40
        const val BARGE = 0; const val ARROWS = 1; const val FLOCK = 2; const val FIREWORKS = 3
        val STONE_TONES = intArrayOf(0xFFCFC8B8.toInt(), 0xFFBDB6A8.toInt(), 0xFFDAD3C2.toInt(), 0xFFB4A694.toInt(), 0xFFC2C4C4.toInt())
        val BRICK_TONES = intArrayOf(0xFFB26A50.toInt(), 0xFF9E5D49.toInt(), 0xFFC98B68.toInt(), 0xFFE6DDC9.toInt(), 0xFFB97C60.toInt())
        val SLATE = 0xFF66727E.toInt(); val GLASS_TOWER = 0xFF8FA6B8.toInt()

        val STONE_FAR = 0xFFA9A396.toInt()
        val LAND = 0xFF6F7466.toInt()
        val GOTHIC = 0xFFD6C08E.toInt()
        val CLOCK_FACE = 0xFFF1EBD8.toInt()
        val CLOCK_LIT = 0xFFFFE9B0.toInt()
        val HANDS = 0xFF222222.toInt()
        val ST_PAULS = 0xFFD9D3C6.toInt()
        val DOME = 0xFF9AA2AA.toInt()
        val DOME_LIT = 0xFFC8CCD2.toInt()
        val GHERKIN = 0xFF5E7A86.toInt()
        val SHARD = 0xFF9CB4C8.toInt()
        val SHARD_LIGHT = 0xFFC6D6E4.toInt()
        val EYE_WHITE = 0xFFE8ECF0.toInt()
        val EYE_PINK = 0xFFFF7FC0.toInt()
        val EYE_BLUE = 0xFF7FAEFF.toInt()
        val CAPSULE = 0xFFD8E0E8.toInt()
        val CAPSULE_LIT = 0xFFF6F0FF.toInt()
        val TB_STONE = 0xFFD8CFBA.toInt()
        val TB_ROOF = 0xFF6F7C86.toInt()
        val TB_BLUE = 0xFF6E9FCF.toInt()
        val TB_BLUE_LIT = 0xFF8FC0FF.toInt()
        val BUS_RED = 0xFFD8262B.toInt()
        val CLIPPER_WHITE = 0xFFF2F2EE.toInt()
        val CLIPPER_BLUE = 0xFF2F4F86.toInt()
        val CLIPPER_GLASS = 0xFF2E3640.toInt()
        val QUAY = 0xFF857E73.toInt()
        val METAL = 0xFF2B2F35.toInt()
        val WINDOW_DARK = 0xFF3A4450.toInt()
        val FLOOD = 0xFFF0D2A0.toInt()
    }
}

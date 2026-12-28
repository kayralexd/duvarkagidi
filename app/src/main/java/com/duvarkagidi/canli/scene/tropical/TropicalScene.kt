package com.duvarkagidi.canli.scene.tropical

import android.graphics.Color
import android.graphics.Path
import android.graphics.RectF
import com.duvarkagidi.canli.scene.Glow
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.Scenery
import com.duvarkagidi.canli.scene.SkyPalette.Companion.clamp01
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.multiply
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import com.duvarkagidi.canli.scene.city.Gulls
import java.util.Random
import kotlin.math.*

/**
 * Tropik Ada v2: geniş kumsal, sağda su bungalovları (çakı/ayak üstünde),
 * solda 2 büyük palmiye + hamak, önde şemsiye + şezlonglar,
 * ortada iskele + deniz feneri + kayık; türkuaz su, dolphin somurstası,
 * gece ışık zincirleri ve sıcak su yansımaları.
 */
class TropicalScene : Scenery() {
    override val splitBack = true
    override val waterTint: Int = Color.rgb(96, 220, 196)

    // ── Uzak ada (statik arka plan) ───────────────────────────────────────────
    private val islandPath   = Path()
    private val islandTrunk  = Path()
    private val islandLeaves = Array(5) { Path() }

    // ── Martılar ──────────────────────────────────────────────────────────────
    private val gulls = Gulls()

    // ── Iskele ────────────────────────────────────────────────────────────────
    private val pierDeck   = Path()
    private val pierRail   = Path()
    private val pierPosts  = Path()
    private val lighthousePath = Path()
    private val boatPath   = Path()
    private var pierBaseX  = 0f
    private var pierEndX   = 0f
    private var pierY      = 0f
    private val pierGlow   = Glow(LAMP)
    private var pierGlowX  = 0f
    private var pierGlowY  = 0f

    // ── Su bungalovları (3 max, portrait=2) ──────────────────────────────────
    private val bungBody   = Array(3) { Path() }
    private val bungRoof   = Array(3) { Array(3) { Path() } }  // 3 layers for thick thatch
    private val bungWindow = Array(3) { Path() }
    private val bungDoor   = Array(3) { Path() }
    private val bungStilts = Array(3) { Path() }
    private val bungVeranda= Array(3) { Path() }
    private val bungSteps  = Array(3) { Path() }
    private val bungShadow = Array(3) { RectF() }
    private val bungGlow   = Array(3) { Glow(LAMP) }
    private val bungVerGlow= Array(3) { Glow(LAMP) }
    private val bungGlowX  = FloatArray(3)
    private val bungGlowY  = FloatArray(3)
    private val bungVerGlowX = FloatArray(3)
    private val bungVerGlowY = FloatArray(3)
    private var bungCount  = 2

    // ── Palmiye (birim şekil, 9 yaprak) ──────────────────────────────────────
    private val palmTrunk   = Path()
    private val palmLeaves  = Array(9) { Path() }
    private val palmLeafAlt = BooleanArray(9)   // alternate green shade
    private val leafTipX    = FloatArray(9)
    private val leafTipY    = FloatArray(9)
    private var palmH       = 0f
    private var palm1BaseY  = 0f
    private var palm2BaseY  = 0f
    private val palm1X get() = width * 0.14f
    private val palm2X get() = width * 0.27f

    // ── Hamak ─────────────────────────────────────────────────────────────────
    private val hammock      = Path()
    private val hammockRopes = Path()

    // ── Plaj ve süsler ────────────────────────────────────────────────────────
    private val beach        = Path()
    private val waveFoam     = Array(3) { Path() }
    private val starfishPath = Path()
    private val shellPaths   = Array(3) { Path() }

    // ── Şemsiye ve şezlonglar (ön plan merkez-sol) ────────────────────────────
    private var umX   = 0f
    private var umBase= 0f
    private var umR   = 0f
    private val umbrella     = Path()
    private val umbrellaPost = Path()
    private val umbrellaFringe = Path()
    private val lounger1     = Path()
    private val lounger2     = Path()
    private val loungerShadow1 = RectF()
    private val loungerShadow2 = RectF()
    private val umShadow     = RectF()
    private val tablePath    = Path()
    private val cocktailPath = Path()

    // ── Su şerit overlay (12 şerit, horizonY..waterBottom) ───────────────────
    private data class WaterStrip(val y0: Float, val y1: Float, val c0: Int, val c1: Int)
    private val waterStrips = mutableListOf<WaterStrip>()

    // ── Event sistemi ─────────────────────────────────────────────────────────
    private var nextEventIn  = 20f
    private var currentEvent = EVENT_NONE
    private var eventP       = 0f
    private var lastEvent    = EVENT_NONE
    private val rnd          = Random(20261228L)

    private val dolphinBody  = Path()
    private val dolphinFluke = Path()
    private var dolphinCount = 1
    private var dolphin1X    = 0f
    private var dolphin2X    = 0f
    private var dolphinBaseY = 0f
    private var dolphinPeakH = 0f

    private val fishBody  = Path()
    private val fishTail  = Path()
    private var fishJumpX = 0f
    private var fishJumpY = 0f

    private val schoolBody = Path()
    private val schoolTail = Path()
    private val schoolOffX = FloatArray(12)
    private val schoolOffY = FloatArray(12)
    private var schoolLeadX = 0f
    private var schoolLeadY = 0f
    private var schoolDir   = -1f

    private val turtleBody     = Path()
    private val turtleFlippers = Path()
    private var turtleX = 0f
    private var turtleY = 0f

    private val crabBody  = Path()
    private val crabClaws = Path()
    private var crabX     = 0f
    private var crabY     = 0f

    private val sailHull  = Path()
    private val sailSail  = Path()
    private var sailX     = 0f
    private var sailY     = 0f
    private val sailGulls = Gulls()

    // ── Sahne inşası ──────────────────────────────────────────────────────────

    override fun buildScene() {
        val rnd2 = Random(20261209L)
        horizonY    = height * (if (portrait) 0.38f else 0.36f)
        waterBottom = height * (if (portrait) 0.62f else 0.60f)
        skyTopY     = height * (if (portrait) 0.11f else 0.13f)
        sunBaseY    = horizonY - height * 0.02f
        mountainTopY = horizonY - height * 0.26f

        pierY = horizonY + (waterBottom - horizonY) * 0.06f

        bungCount = if (portrait) 2 else 3

        buildIsland()
        buildPier()
        buildBungalows()
        buildPalmUnit()
        palm1BaseY = waterBottom + height * 0.01f
        palm2BaseY = waterBottom + height * 0.015f
        palmH = minDim * (if (portrait) 0.38f else 0.30f)
        buildBeach()
        buildFurniture()
        buildEventShapes()
        buildWaterStrips()
        gulls.build(this, rnd2)
        sailGulls.build(this, rnd2)
        nextEventIn = 20f + rnd.nextFloat() * 25f
    }

    private fun buildIsland() {
        val md = minDim
        val ix = width * 0.76f
        val iw = md * 0.14f
        val ih = md * 0.018f

        islandPath.reset()
        islandPath.moveTo(ix - iw, horizonY)
        islandPath.quadTo(ix - iw * 0.4f, horizonY - ih * 0.5f, ix, horizonY - ih)
        islandPath.quadTo(ix + iw * 0.5f, horizonY - ih * 0.4f, ix + iw, horizonY)
        islandPath.close()

        val px = ix + iw * 0.1f
        val pBase = horizonY - ih * 0.6f
        val pH = md * 0.052f
        islandTrunk.reset()
        islandTrunk.moveTo(px - md * 0.004f, pBase)
        islandTrunk.quadTo(px + md * 0.013f, pBase - pH * 0.5f, px + md * 0.009f, pBase - pH)
        islandTrunk.lineTo(px + md * 0.013f, pBase - pH)
        islandTrunk.quadTo(px + md * 0.017f, pBase - pH * 0.5f, px + md * 0.009f, pBase)
        islandTrunk.close()

        val lLen = md * 0.036f
        val tip = pBase - pH
        val angles = floatArrayOf(-1.1f, -0.5f, 0.1f, 0.65f, 1.2f)
        for (i in angles.indices) {
            val a = angles[i]
            val ex = sin(a) * lLen
            val ey = -cos(a) * lLen * 0.5f + lLen * 0.4f
            val mx = sin(a) * lLen * 0.5f - cos(a) * lLen * 0.07f
            val my = -cos(a) * lLen * 0.3f + lLen * 0.15f
            islandLeaves[i].reset()
            islandLeaves[i].moveTo(px + md * 0.011f, tip)
            islandLeaves[i].quadTo(px + md * 0.011f + mx, tip + my, px + md * 0.011f + ex, tip + ey)
        }
    }

    private fun buildPier() {
        val md = minDim
        pierBaseX = width * 0.45f
        pierEndX  = width * 0.72f
        val deckH  = md * 0.014f
        val railH  = md * 0.022f
        val postW  = md * 0.007f
        // Fix: stilt depth below pierY into water
        val stiltH = (waterBottom - pierY) + md * 0.015f

        pierDeck.reset()
        pierDeck.addRect(pierBaseX, pierY, pierEndX, pierY + deckH, Path.Direction.CW)

        pierRail.reset()
        pierRail.addRect(pierBaseX, pierY - railH, pierEndX, pierY - railH + deckH * 0.55f, Path.Direction.CW)
        var x = pierBaseX + md * 0.05f
        while (x < pierEndX - md * 0.03f) {
            pierRail.addRect(x - postW * 0.3f, pierY - railH, x + postW * 0.3f, pierY, Path.Direction.CW)
            x += md * 0.07f
        }

        pierPosts.reset()
        x = pierBaseX + md * 0.07f
        while (x < pierEndX - md * 0.05f) {
            pierPosts.addRect(x - postW / 2, pierY + deckH, x + postW / 2, pierY + deckH + stiltH, Path.Direction.CW)
            x += md * 0.1f
        }

        // Mini deniz feneri at pier end
        val lhX = pierEndX - md * 0.018f
        val lhBase = pierY - railH
        val lhH = md * 0.052f
        val lhW = md * 0.018f
        lighthousePath.reset()
        lighthousePath.addRect(lhX - lhW / 2, lhBase - lhH, lhX + lhW / 2, lhBase, Path.Direction.CW)
        // Lamp room (wider top)
        lighthousePath.addRect(lhX - lhW * 0.65f, lhBase - lhH - md * 0.014f,
            lhX + lhW * 0.65f, lhBase - lhH, Path.Direction.CW)
        // Dome top
        lighthousePath.moveTo(lhX - lhW * 0.65f, lhBase - lhH - md * 0.014f)
        lighthousePath.quadTo(lhX, lhBase - lhH - md * 0.028f,
            lhX + lhW * 0.65f, lhBase - lhH - md * 0.014f)
        lighthousePath.close()

        // Small kayık (boat) tied to end
        val bx = pierEndX - md * 0.01f
        val by = pierY + deckH * 0.5f
        val bw = md * 0.055f
        val bh = md * 0.018f
        boatPath.reset()
        boatPath.moveTo(bx - bw / 2, by)
        boatPath.quadTo(bx - bw * 0.3f, by + bh, bx, by + bh * 1.1f)
        boatPath.quadTo(bx + bw * 0.4f, by + bh * 0.9f, bx + bw / 2, by)
        boatPath.close()
        // Rope line
        boatPath.moveTo(bx, by)
        boatPath.lineTo(pierEndX, pierY)

        pierGlowX = pierEndX - md * 0.018f
        pierGlowY = pierY - railH - md * 0.014f - md * 0.007f
    }

    private fun buildBungalows() {
        val md = minDim
        // Bungalows on RIGHT side beach, NOT on water
        val beachBase = waterBottom + md * 0.03f
        val bungBaseX = floatArrayOf(width * 0.62f, width * 0.78f, width * 0.88f)

        for (i in 0..2) {
            val cx   = bungBaseX[i]
            val bw   = md * (0.082f + i * 0.004f)
            val bh   = md * 0.065f
            // Roof bottom edge meets wall top exactly (NO GAP)
            val rb   = beachBase - bh         // roof bottom = wall top
            val roofH    = md * 0.038f
            val roofOvhg = bw * 0.22f
            val stiltH   = md * 0.025f        // short wooden stilts/legs on beach

            // Body
            bungBody[i].reset()
            bungBody[i].addRect(cx - bw / 2, rb, cx + bw / 2, beachBase, Path.Direction.CW)

            // Thick thatched roof — 3 layers, roof bottom = rb exactly
            for (layer in 0..2) {
                val yOff = layer * md * 0.004f   // slight downward offset per layer
                val xShrink = layer * bw * 0.02f
                bungRoof[i][layer].reset()
                bungRoof[i][layer].moveTo(cx - bw / 2 - roofOvhg + xShrink, rb + yOff)
                bungRoof[i][layer].quadTo(
                    cx - bw * 0.28f, rb - roofH * 0.35f + yOff,
                    cx, rb - roofH + yOff)
                bungRoof[i][layer].quadTo(
                    cx + bw * 0.28f, rb - roofH * 0.35f + yOff,
                    cx + bw / 2 + roofOvhg - xShrink, rb + yOff)
                bungRoof[i][layer].quadTo(cx, rb - roofH * 0.5f + yOff,
                    cx - bw / 2 - roofOvhg + xShrink, rb + yOff)
                bungRoof[i][layer].close()
            }

            // Window
            val ww = bw * 0.3f; val wh = bh * 0.33f
            bungWindow[i].reset()
            bungWindow[i].addRect(cx - ww / 2, rb + bh * 0.22f, cx + ww / 2,
                rb + bh * 0.22f + wh, Path.Direction.CW)

            // Door
            val dw = bw * 0.22f; val dh = bh * 0.42f
            bungDoor[i].reset()
            bungDoor[i].moveTo(cx - dw / 2, beachBase)
            bungDoor[i].lineTo(cx - dw / 2, beachBase - dh)
            bungDoor[i].quadTo(cx, beachBase - dh - dw * 0.25f, cx + dw / 2, beachBase - dh)
            bungDoor[i].lineTo(cx + dw / 2, beachBase)
            bungDoor[i].close()

            // Short stilts/legs
            bungStilts[i].reset()
            val sw = md * 0.007f
            for (si in intArrayOf(-1, 1)) {
                val sx = cx + si * bw * 0.33f
                bungStilts[i].addRect(sx - sw / 2, beachBase, sx + sw / 2,
                    beachBase + stiltH, Path.Direction.CW)
            }

            // Veranda: small front platform
            val vw = bw * 1.1f; val vh = bh * 0.12f
            val vTop = beachBase - vh
            bungVeranda[i].reset()
            bungVeranda[i].addRect(cx - vw / 2, vTop, cx + vw / 2, beachBase, Path.Direction.CW)
            // Veranda posts
            for (si in intArrayOf(-1, 1)) {
                val px2 = cx + si * vw * 0.42f
                bungVeranda[i].addRect(px2 - sw / 2, vTop - md * 0.015f,
                    px2 + sw / 2, beachBase, Path.Direction.CW)
            }

            // Steps (2 steps down from veranda to sand)
            bungSteps[i].reset()
            val stepW = dw * 1.3f; val stepH = md * 0.008f
            for (st in 0..1) {
                bungSteps[i].addRect(cx - stepW / 2 - st * md * 0.006f,
                    beachBase + st * stepH,
                    cx + stepW / 2 + st * md * 0.006f,
                    beachBase + st * stepH + stepH, Path.Direction.CW)
            }

            // Sand shadow under bungalow
            bungShadow[i].set(cx - bw * 0.6f, beachBase + stiltH * 0.3f,
                cx + bw * 0.6f, beachBase + stiltH + md * 0.012f)

            bungGlowX[i]   = cx
            bungGlowY[i]   = rb + bh * 0.42f
            bungVerGlowX[i] = cx + vw * 0.3f
            bungVerGlowY[i] = vTop
        }
    }

    private fun buildPalmUnit() {
        palmTrunk.reset()
        palmTrunk.moveTo(-0.025f, 0f)
        palmTrunk.quadTo(-0.04f, -0.38f, -0.018f, -0.72f)
        palmTrunk.quadTo(0f, -0.9f, 0.012f, -1f)
        palmTrunk.lineTo(0.038f, -1f)
        palmTrunk.quadTo(0.052f, -0.9f, 0.045f, -0.72f)
        palmTrunk.quadTo(0.028f, -0.38f, 0.025f, 0f)
        palmTrunk.close()

        // 9 leaves fanning upward then arcing down with droop; serrated edges via quadTo notches
        val angles = floatArrayOf(-1.5f, -1.1f, -0.65f, -0.2f, 0.2f, 0.65f, 1.05f, 1.4f, 1.75f)
        for (i in angles.indices) {
            val a = angles[i]
            val lLen = 0.46f
            val droop = 0.18f
            val ex = sin(a) * lLen
            val ey = -cos(a) * lLen * 0.55f + droop
            val mx = sin(a) * lLen * 0.5f - cos(a) * lLen * 0.07f
            val my = -cos(a) * lLen * 0.3f + droop * 0.4f
            val pw = 0.030f
            val ppx = -cos(a) * pw; val ppy = sin(a) * pw
            // Build serrated leaf: notches along the edge using alternating quadTo
            palmLeaves[i].reset()
            val crown = -1f
            palmLeaves[i].moveTo(0f, crown)
            // top edge with notches (5 segments)
            val segs = 5
            for (s in 0 until segs) {
                val t0 = s.toFloat() / segs
                val t1 = (s + 0.5f) / segs
                val t2 = (s + 1f) / segs
                val notchDepth = pw * 0.4f
                // mid notch point: slightly inside the leaf
                val nmx = sin(a) * lLen * t1 - cos(a) * lLen * t1 * 0.1f
                val nmy = crown - cos(a) * lLen * t1 * 0.55f + droop * t1
                // end of segment
                val segX = sin(a) * lLen * t2
                val segY = crown - cos(a) * lLen * t2 * 0.55f + droop * t2
                // notch: offset perpendicular by notchDepth
                val perpX = -cos(a) * notchDepth; val perpY = sin(a) * notchDepth
                palmLeaves[i].quadTo(nmx + perpX, nmy + perpY, segX, segY)
            }
            // return bottom edge (smooth)
            palmLeaves[i].lineTo(ex + ppx, crown + ey + ppy)
            palmLeaves[i].quadTo(mx + ppx, crown + my + ppy, ppx, crown + ppy)
            palmLeaves[i].close()
            palmLeafAlt[i] = (i % 2 == 1)
            leafTipX[i] = ex
            leafTipY[i] = crown + ey
        }
    }

    private fun rebuildHammock() {
        val md = minDim
        val h1x = palm1X; val h1y = palm1BaseY - palmH * 0.60f
        val h2x = palm2X; val h2y = palm2BaseY - palmH * 0.60f
        val midY = maxOf(h1y, h2y) + md * 0.055f

        hammock.reset()
        hammock.moveTo(h1x, h1y)
        hammock.quadTo((h1x + h2x) / 2, midY, h2x, h2y)
        hammock.quadTo((h1x + h2x) / 2, midY + md * 0.015f, h1x, h1y + md * 0.008f)
        hammock.close()

        hammockRopes.reset()
        hammockRopes.moveTo(h1x, h1y - md * 0.005f)
        hammockRopes.lineTo(h1x, h1y + md * 0.025f)
        hammockRopes.moveTo(h2x, h2y - md * 0.005f)
        hammockRopes.lineTo(h2x, h2y + md * 0.025f)
    }

    private fun buildBeach() {
        val md = minDim
        beach.reset()
        beach.addRect(0f, waterBottom, width, height, Path.Direction.CW)

        for (k in waveFoam.indices) {
            val wy = waterBottom + md * 0.004f * (k + 1)
            waveFoam[k].reset()
            var wx = 0f
            while (wx < width) {
                val wl = width * (0.06f + 0.04f * ((k + (wx / width * 3).toInt()) % 3))
                waveFoam[k].moveTo(wx, wy)
                waveFoam[k].quadTo(wx + wl * 0.5f, wy - md * 0.004f, wx + wl, wy)
                wx += wl + width * 0.08f
            }
        }

        // Deniz yıldızı (sol taraf)
        val sfx = width * 0.32f; val sfy = waterBottom + minDim * 0.030f
        val sfr = minDim * 0.018f
        starfishPath.reset()
        for (k in 0..4) {
            val a1 = (k * 72f - 90f) * (PI / 180f).toFloat()
            val a2 = ((k * 72f + 36f) - 90f) * (PI / 180f).toFloat()
            if (k == 0) starfishPath.moveTo(sfx + cos(a1) * sfr, sfy + sin(a1) * sfr)
            else starfishPath.lineTo(sfx + cos(a1) * sfr, sfy + sin(a1) * sfr)
            starfishPath.lineTo(sfx + cos(a2) * sfr * 0.42f, sfy + sin(a2) * sfr * 0.42f)
        }
        starfishPath.close()

        val md2 = minDim
        val shx = floatArrayOf(width * 0.34f, width * 0.37f, width * 0.31f)
        val shy = floatArrayOf(waterBottom + md2 * 0.014f, waterBottom + md2 * 0.030f, waterBottom + md2 * 0.044f)
        val shr = floatArrayOf(md2 * 0.011f, md2 * 0.009f, md2 * 0.012f)
        for (k in shellPaths.indices) {
            shellPaths[k].reset()
            shellPaths[k].addOval(
                RectF(shx[k] - shr[k], shy[k] - shr[k] * 0.6f,
                    shx[k] + shr[k], shy[k] + shr[k] * 0.6f),
                Path.Direction.CW)
        }
    }

    private fun buildFurniture() {
        val md = minDim
        // Umbrella: single large thatched dome, center-left foreground
        umX    = width * 0.38f
        umBase = waterBottom + md * 0.025f
        umR    = md * 0.095f

        umbrellaPost.reset()
        umbrellaPost.addRect(umX - md * 0.006f, umBase - umR * 1.1f,
            umX + md * 0.006f, umBase, Path.Direction.CW)

        // Dome shape (flatter than mushroom)
        umbrella.reset()
        umbrella.moveTo(umX - umR, umBase - umR * 0.55f)
        umbrella.cubicTo(umX - umR * 0.9f, umBase - umR * 1.4f,
            umX + umR * 0.9f, umBase - umR * 1.4f,
            umX + umR, umBase - umR * 0.55f)
        umbrella.quadTo(umX, umBase - umR * 0.7f, umX - umR, umBase - umR * 0.55f)
        umbrella.close()

        // Fringe at bottom edge (small triangular teeth)
        umbrellaFringe.reset()
        val fringeCount = 14
        val fAngle0 = PI.toFloat()   // left edge angle
        val fAngle1 = 2f * PI.toFloat() // right edge angle
        for (f in 0 until fringeCount) {
            val t0 = f.toFloat() / fringeCount
            val t1 = (f + 0.5f) / fringeCount
            val t2 = (f + 1f) / fringeCount
            // Approximate bottom rim: lerp x from -umR to +umR, y = umBase - umR * 0.55f
            val x0 = umX + (-umR + 2f * umR * t0)
            val x1 = umX + (-umR + 2f * umR * t1)
            val x2 = umX + (-umR + 2f * umR * t2)
            val rimY0 = umBase - umR * 0.55f + umR * 0.08f * sin(PI.toFloat() * t0)
            val rimY1 = umBase - umR * 0.55f + umR * 0.08f * sin(PI.toFloat() * t1)
            val rimY2 = umBase - umR * 0.55f + umR * 0.08f * sin(PI.toFloat() * t2)
            val fringeLen = md * 0.016f
            umbrellaFringe.moveTo(x0, rimY0)
            umbrellaFringe.lineTo(x1, rimY1 + fringeLen)
            umbrellaFringe.lineTo(x2, rimY2)
        }

        // Sand shadow under umbrella
        umShadow.set(umX - umR * 1.1f, umBase - md * 0.008f,
            umX + umR * 1.1f, umBase + md * 0.018f)

        // Loungers: 2.5× bigger than v1, with dark wood frame + cushion + pillow
        val lw = md * 0.19f; val lh = md * 0.045f
        val legH = md * 0.016f
        val cushH = md * 0.030f
        val ly = umBase + md * 0.02f   // slightly below umbrella base

        // Lounger 1 (left of umbrella)
        val l1x = umX - umR * 1.1f - lw - md * 0.012f
        lounger1.reset()
        // Frame (dark wood outline)
        lounger1.addRect(l1x, ly, l1x + lw, ly + lh, Path.Direction.CW)
        // Legs
        lounger1.addRect(l1x + md * 0.012f, ly + lh, l1x + md * 0.022f, ly + lh + legH, Path.Direction.CW)
        lounger1.addRect(l1x + lw - md * 0.022f, ly + lh, l1x + lw - md * 0.012f, ly + lh + legH, Path.Direction.CW)
        // Head rest (slight rise at one end)
        lounger1.moveTo(l1x, ly)
        lounger1.quadTo(l1x + lw * 0.15f, ly - md * 0.016f, l1x + lw * 0.3f, ly)

        loungerShadow1.set(l1x + md * 0.006f, ly + lh + legH - md * 0.004f,
            l1x + lw - md * 0.006f, ly + lh + legH + md * 0.010f)

        // Lounger 2 (right of umbrella)
        val l2x = umX + umR * 1.1f + md * 0.012f
        lounger2.reset()
        lounger2.addRect(l2x, ly, l2x + lw, ly + lh, Path.Direction.CW)
        lounger2.addRect(l2x + md * 0.012f, ly + lh, l2x + md * 0.022f, ly + lh + legH, Path.Direction.CW)
        lounger2.addRect(l2x + lw - md * 0.022f, ly + lh, l2x + lw - md * 0.012f, ly + lh + legH, Path.Direction.CW)
        lounger2.moveTo(l2x, ly)
        lounger2.quadTo(l2x + lw * 0.15f, ly - md * 0.016f, l2x + lw * 0.3f, ly)

        loungerShadow2.set(l2x + md * 0.006f, ly + lh + legH - md * 0.004f,
            l2x + lw - md * 0.006f, ly + lh + legH + md * 0.010f)

        // Small table next to umbrella
        val tx = umX + umR * 0.55f; val ty = umBase - md * 0.012f
        val tR = md * 0.018f
        tablePath.reset()
        tablePath.addOval(RectF(tx - tR, ty - tR * 0.35f, tx + tR, ty + tR * 0.35f), Path.Direction.CW)
        tablePath.addRect(tx - md * 0.004f, ty + tR * 0.35f, tx + md * 0.004f, ty + tR * 0.35f + md * 0.016f, Path.Direction.CW)

        // Coconut drink on table
        cocktailPath.reset()
        val cx2 = tx; val cy2 = ty
        val cr = md * 0.013f
        cocktailPath.addOval(RectF(cx2 - cr, cy2 - cr * 1.3f, cx2 + cr, cy2 + cr * 0.4f), Path.Direction.CW)
        // Straw
        cocktailPath.moveTo(cx2 + cr * 0.5f, cy2 - cr)
        cocktailPath.lineTo(cx2 + cr * 0.8f, cy2 - cr * 3.5f)

        rebuildHammock()
    }

    private fun buildWaterStrips() {
        waterStrips.clear()
        val strips = 12
        val darkBlue  = Color.rgb(10, 60, 120)
        val turquoise = Color.rgb(90, 225, 215)
        for (i in 0 until strips) {
            val t0 = i.toFloat() / strips
            val t1 = (i + 1f) / strips
            val y0 = horizonY + (waterBottom - horizonY) * t0
            val y1 = horizonY + (waterBottom - horizonY) * t1
            val c0 = lerpColor(darkBlue, turquoise, t0)
            val c1 = lerpColor(darkBlue, turquoise, t1)
            waterStrips.add(WaterStrip(y0, y1, c0, c1))
        }
    }

    private fun buildEventShapes() {
        // Dolphin (travels right→left; nose points up at peak)
        val dh = 0.14f
        dolphinBody.reset()
        dolphinBody.moveTo(0.5f, 0f)
        dolphinBody.cubicTo(0.5f, -dh * 0.6f, -0.1f, -dh, -0.3f, -dh * 0.8f)
        dolphinBody.cubicTo(-0.5f, -dh * 0.5f, -0.5f, dh * 0.5f, -0.3f, dh * 0.8f)
        dolphinBody.cubicTo(-0.1f, dh, 0.5f, dh * 0.6f, 0.5f, 0f)
        dolphinBody.close()
        // Dorsal fin
        dolphinBody.moveTo(-0.05f, -dh * 0.8f)
        dolphinBody.quadTo(0.05f, -dh * 1.5f, 0.2f, -dh * 0.8f)
        dolphinBody.close()
        dolphinFluke.reset()
        dolphinFluke.moveTo(-0.5f, 0f)
        dolphinFluke.quadTo(-0.65f, -dh * 0.8f, -0.72f, -dh * 1.1f)
        dolphinFluke.lineTo(-0.68f, -dh * 1.1f)
        dolphinFluke.quadTo(-0.6f, -dh * 0.6f, -0.5f, -dh * 0.1f)
        dolphinFluke.moveTo(-0.5f, 0f)
        dolphinFluke.quadTo(-0.65f, dh * 0.8f, -0.72f, dh * 1.1f)
        dolphinFluke.lineTo(-0.68f, dh * 1.1f)
        dolphinFluke.quadTo(-0.6f, dh * 0.6f, -0.5f, dh * 0.1f)

        val fh = 0.18f
        fishBody.reset()
        fishBody.moveTo(0.5f, 0f)
        fishBody.quadTo(0.3f, -fh * 0.7f, -0.2f, -fh)
        fishBody.quadTo(-0.5f, -fh * 0.4f, -0.5f, 0f)
        fishBody.quadTo(-0.5f, fh * 0.4f, -0.2f, fh)
        fishBody.quadTo(0.3f, fh * 0.7f, 0.5f, 0f)
        fishBody.close()
        fishTail.reset()
        fishTail.moveTo(-0.5f, 0f)
        fishTail.quadTo(-0.65f, -fh * 0.9f, -0.75f, -fh * 1.1f)
        fishTail.lineTo(-0.72f, -fh * 1.1f)
        fishTail.quadTo(-0.62f, -fh * 0.4f, -0.5f, 0f)
        fishTail.quadTo(-0.62f, fh * 0.4f, -0.72f, fh * 1.1f)
        fishTail.lineTo(-0.75f, fh * 1.1f)
        fishTail.quadTo(-0.65f, fh * 0.9f, -0.5f, 0f)
        fishTail.close()

        schoolBody.reset()
        schoolBody.moveTo(0.5f, 0f)
        schoolBody.quadTo(0.0f, -0.22f, -0.4f, -0.18f)
        schoolBody.quadTo(-0.5f, 0f, -0.4f, 0.18f)
        schoolBody.quadTo(0.0f, 0.22f, 0.5f, 0f)
        schoolBody.close()
        schoolTail.reset()
        schoolTail.moveTo(-0.4f, 0f)
        schoolTail.quadTo(-0.6f, -0.3f, -0.72f, -0.38f)
        schoolTail.lineTo(-0.72f, 0.38f)
        schoolTail.quadTo(-0.6f, 0.3f, -0.4f, 0f)
        schoolTail.close()
        val rr = Random(1234L)
        for (i in 0 until 12) {
            schoolOffX[i] = (rr.nextFloat() - 0.5f) * 2.0f
            schoolOffY[i] = (rr.nextFloat() - 0.5f) * 0.6f
        }

        turtleBody.reset()
        turtleBody.addOval(RectF(-0.4f, -0.26f, 0.4f, 0.26f), Path.Direction.CW)
        turtleFlippers.reset()
        val flipOffs = floatArrayOf(-0.3f, -0.22f, -0.3f, 0.22f, 0.25f, -0.22f, 0.25f, 0.22f)
        for (i in 0 until 4) {
            val fx = flipOffs[i * 2]; val fy = flipOffs[i * 2 + 1]
            val sign = if (fy < 0) -1f else 1f
            turtleFlippers.addOval(RectF(fx - 0.14f, fy + sign * 0.06f,
                fx + 0.08f, fy + sign * 0.19f), Path.Direction.CW)
        }
        turtleBody.addCircle(0.46f, 0f, 0.1f, Path.Direction.CW)

        crabBody.reset()
        crabBody.addOval(RectF(-0.42f, -0.28f, 0.42f, 0.28f), Path.Direction.CW)
        crabClaws.reset()
        for (side in intArrayOf(-1, 1)) {
            val cx3 = side * 0.42f
            crabClaws.moveTo(cx3, -0.1f)
            crabClaws.quadTo(cx3 + side * 0.18f, -0.22f, cx3 + side * 0.26f, -0.08f)
            crabClaws.moveTo(cx3 + side * 0.26f, -0.08f)
            crabClaws.quadTo(cx3 + side * 0.32f, -0.2f, cx3 + side * 0.36f, -0.14f)
            crabClaws.moveTo(cx3 + side * 0.26f, -0.08f)
            crabClaws.quadTo(cx3 + side * 0.32f, 0.02f, cx3 + side * 0.36f, 0.0f)
            for (l in 0..2) {
                val lx2 = cx3 - side * l * 0.07f
                crabClaws.moveTo(lx2, 0.14f)
                crabClaws.lineTo(lx2 + side * 0.3f, 0.26f + l * 0.04f)
            }
        }

        sailHull.reset()
        sailHull.moveTo(-0.5f, 0f)
        sailHull.quadTo(-0.4f, 0.14f, 0f, 0.16f)
        sailHull.quadTo(0.4f, 0.14f, 0.5f, 0f)
        sailHull.close()
        sailSail.reset()
        sailSail.moveTo(0f, -1.1f)
        sailSail.lineTo(0.5f, 0f)
        sailSail.lineTo(-0.1f, 0f)
        sailSail.close()
        sailSail.moveTo(0f, -0.75f)
        sailSail.lineTo(-0.1f, 0f)
        sailSail.lineTo(-0.42f, 0f)
        sailSail.close()
    }

    // ── Güncelleme ────────────────────────────────────────────────────────────

    override fun update(c: SceneContext) {
        gulls.update(c, minDim)
        if (currentEvent == EVENT_SAILBOAT) sailGulls.update(c, minDim)
        updateEvents(c)
    }

    private fun updateEvents(c: SceneContext) {
        if (currentEvent == EVENT_NONE) {
            nextEventIn -= c.dt
            if (nextEventIn <= 0f) startEvent(c)
        } else {
            val dur = EVENT_DUR[currentEvent]
            eventP += if (dur > 0f) c.dt / dur else 1f
            when (currentEvent) {
                EVENT_DOLPHIN -> {
                    val sp = minDim * 0.14f
                    dolphin1X -= sp * c.dt
                    if (dolphinCount > 1) dolphin2X -= sp * c.dt
                }
                EVENT_FISH_SCHOOL -> { schoolLeadX += schoolDir * (width / 18f) * c.dt }
                EVENT_TURTLE      -> { turtleX += (width / 20f) * c.dt }
                EVENT_SAILBOAT    -> { sailX -= (width / 28f) * c.dt }
            }
            if (eventP >= 1f) {
                lastEvent = currentEvent
                currentEvent = EVENT_NONE
                eventP = 0f
                nextEventIn = 20f + rnd.nextFloat() * 40f
            }
        }
    }

    private fun startEvent(c: SceneContext) {
        val storm = c.blend.storm > 0.45f || c.blend.rain > 0.65f
        val candidates = (1..6).filter { ev ->
            ev != lastEvent &&
            !(storm && ev in intArrayOf(EVENT_DOLPHIN, EVENT_FISH_JUMP, EVENT_FISH_SCHOOL, EVENT_CRAB))
        }
        if (candidates.isEmpty()) { nextEventIn = 15f; return }
        currentEvent = candidates[rnd.nextInt(candidates.size)]
        eventP = 0f
        val waterY = pierY
        when (currentEvent) {
            EVENT_DOLPHIN -> {
                dolphinCount = if (rnd.nextFloat() < 0.35f) 2 else 1
                // Travel right→left
                dolphin1X    = width + minDim * 0.1f
                dolphin2X    = width + minDim * 0.22f
                dolphinBaseY = waterY
                dolphinPeakH = minDim * 0.12f
            }
            EVENT_FISH_JUMP -> {
                fishJumpX = width * (0.5f + rnd.nextFloat() * 0.3f)
                fishJumpY = waterY
            }
            EVENT_FISH_SCHOOL -> {
                schoolLeadX = width + minDim * 0.15f
                schoolLeadY = waterY + (waterBottom - waterY) * (0.15f + rnd.nextFloat() * 0.2f)
                schoolDir   = -1f
            }
            EVENT_TURTLE -> {
                turtleX = -minDim * 0.15f
                turtleY = waterY + (waterBottom - waterY) * (0.35f + rnd.nextFloat() * 0.3f)
            }
            EVENT_CRAB -> {
                crabX = width * (0.04f + rnd.nextFloat() * 0.18f)
                crabY = waterBottom + (height - waterBottom) * (0.3f + rnd.nextFloat() * 0.3f)
            }
            EVENT_SAILBOAT -> {
                sailX = width + minDim * 0.2f
                sailY = horizonY + (pierY - horizonY) * 0.4f
            }
        }
    }

    // ── Çizim: statik arka plan ───────────────────────────────────────────────

    override fun drawBackStatic1(c: SceneContext) {
        val canvas = c.canvas
        c.fill.color = c.pal.shade(ISLAND, 0.65f)
        canvas.drawPath(islandPath, c.fill)
        c.fill.color = c.pal.shade(TRUNK_COL, 0.65f)
        canvas.drawPath(islandTrunk, c.fill)
        val lc = c.pal.shade(if (c.pal.daylight < 0.25f) PALM_DARK else PALM_GREEN, 0.65f)
        c.stroke.color = withAlpha(lc, 0.85f)
        c.stroke.strokeWidth = minDim * 0.0045f
        for (leaf in islandLeaves) canvas.drawPath(leaf, c.stroke)
        c.fog(0)
    }

    // ── Çizim: hareketli arka plan ────────────────────────────────────────────

    override fun drawBackMoving1(c: SceneContext) {
        gulls.draw(c, minDim)
    }

    // ── Çizim: su yansımaları ─────────────────────────────────────────────────

    override fun drawReflection(c: SceneContext) {
        val canvas = c.canvas

        // Ada yansıması
        canvas.save()
        canvas.scale(1f, -1f, 0f, horizonY)
        c.fill.color = withAlpha(c.pal.shade(ISLAND, 0.65f), 0.28f)
        canvas.drawPath(islandPath, c.fill)
        canvas.restore()

        // Iskele yansıması (pierY'ye göre ayna)
        canvas.save()
        canvas.scale(1f, -1f, 0f, pierY)
        c.fill.color = withAlpha(c.pal.shade(PIER_WOOD, 0f), 0.3f)
        canvas.drawPath(pierDeck, c.fill)
        c.fill.color = withAlpha(c.pal.shade(POST_COL, 0f), 0.25f)
        canvas.drawPath(pierRail, c.fill)
        canvas.restore()

        // Bungalov yansımaları (waterBottom'a göre; bungalow on beach)
        val beachBase = waterBottom + minDim * 0.03f
        canvas.save()
        canvas.scale(1f, -1f, 0f, waterBottom)
        for (i in 0 until bungCount) {
            c.fill.color = withAlpha(c.pal.shade(BUNG_WALL, 0f), 0.22f)
            canvas.drawPath(bungBody[i], c.fill)
            c.fill.color = withAlpha(c.pal.shade(THATCH, 0.02f), 0.16f)
            canvas.drawPath(bungRoof[i][0], c.fill)
            if (c.nightLit > 0.1f) {
                c.fill.color = withAlpha(WINDOW_LIT, c.nightLit * 0.14f)
                canvas.drawPath(bungWindow[i], c.fill)
                // Warm lantern streak on water
                val gcol = withAlpha(LAMP, c.nightLit * 0.22f)
                val cx4  = bungGlowX[i]
                c.fill.color = gcol
                // Shimmer streak: narrow rect with wobble
                canvas.drawRect(cx4 - minDim * 0.008f, waterBottom,
                    cx4 + minDim * 0.008f,
                    waterBottom + (beachBase - waterBottom) * 0.6f, c.fill)
            }
        }
        canvas.restore()
    }

    // ── Çizim: su üstü ────────────────────────────────────────────────────────

    override fun drawOnWater(c: SceneContext) {
        val canvas = c.canvas

        // Water color overlay (12 strips)
        val dayAmt = clamp01(c.pal.daylight * 1.4f)
        val nightAmt = 1f - dayAmt
        val overlayAlpha = 0.55f * dayAmt + 0.35f * nightAmt
        for (strip in waterStrips) {
            // Night: darker blue-teal, day: bright turquoise
            val dayC0 = strip.c0; val dayC1 = strip.c1
            val nightC0 = Color.rgb(5, 20, 55); val nightC1 = Color.rgb(10, 80, 100)
            val rc0 = lerpColor(nightC0, dayC0, dayAmt)
            val rc1 = lerpColor(nightC1, dayC1, dayAmt)
            // Draw two sub-rects (top/bottom color) for approximating gradient
            val midY = (strip.y0 + strip.y1) / 2f
            c.fill.color = withAlpha(rc0, overlayAlpha)
            canvas.drawRect(0f, strip.y0, width, midY, c.fill)
            c.fill.color = withAlpha(rc1, overlayAlpha)
            canvas.drawRect(0f, midY, width, strip.y1, c.fill)
        }

        // Events in water
        drawWaterEvents(c)

        // Pier stilts (in water)
        c.fill.color = c.pal.shade(POST_COL, 0f)
        canvas.drawPath(pierPosts, c.fill)
        // Pier deck
        c.fill.color = c.pal.shade(PIER_WOOD, 0f)
        canvas.drawPath(pierDeck, c.fill)
        // Pier rail
        c.fill.color = c.pal.shade(POST_COL, 0f)
        canvas.drawPath(pierRail, c.fill)
        // Lighthouse
        c.fill.color = c.pal.shade(LIGHTHOUSE_COL, 0f)
        canvas.drawPath(lighthousePath, c.fill)
        // Boat
        c.fill.color = c.pal.shade(BOAT_COL, 0f)
        canvas.drawPath(boatPath, c.fill)

        if (c.nightLit > 0.05f) {
            pierGlow.draw(c, pierGlowX, pierGlowY, minDim * 0.12f, c.nightLit * 0.7f)
        }
    }

    private fun drawWaterEvents(c: SceneContext) {
        val canvas = c.canvas
        when (currentEvent) {
            EVENT_SAILBOAT -> {
                val sailSize = minDim * 0.095f
                c.fill.color = c.pal.shade(SAIL_HULL, 0.1f)
                canvas.save()
                canvas.translate(sailX, sailY)
                canvas.scale(sailSize, sailSize)
                canvas.drawPath(sailHull, c.fill)
                c.fill.color = withAlpha(c.pal.shade(SAIL_SAIL, 0.1f), 0.95f)
                canvas.drawPath(sailSail, c.fill)
                canvas.restore()
                sailGulls.draw(c, minDim)
            }
            EVENT_DOLPHIN -> {
                val dSize = minDim * 0.058f
                for (di in 0 until dolphinCount) {
                    val dx = if (di == 0) dolphin1X else dolphin2X
                    // phase: dolphin arc — 0=enter water on right, 0.5=peak, 1=exit water
                    val phase = clamp01(eventP + di * 0.4f)
                    val pp = (phase * 2f - 1f)   // -1..1
                    val arcFactor = maxOf(0f, 1f - pp * pp)
                    val dy = dolphinBaseY - dolphinPeakH * arcFactor
                    // Skip if fully submerged
                    if (dy > dolphinBaseY + dSize * 0.3f) continue
                    // Rotation: at peak (phase=0.5) rotates ~90° nose up; nose-first somersault
                    // The dolphin travels right→left so we flip X scale to -1
                    val peakAngle = -arcFactor * 90f   // 0 at water, -90 at peak (nose up)
                    c.fill.color = c.pal.shade(DOLPHIN, 0.05f)
                    canvas.save()
                    canvas.translate(dx, dy)
                    canvas.rotate(peakAngle)
                    canvas.scale(-dSize, dSize)   // negative X = faces left (traveling right→left)
                    canvas.drawPath(dolphinBody, c.fill)
                    canvas.drawPath(dolphinFluke, c.fill)
                    canvas.restore()
                    // Water splash circle at water entry/exit
                    if (arcFactor < 0.15f && dy >= dolphinBaseY - dSize * 0.5f) {
                        val splashAlpha = (1f - arcFactor / 0.15f) * 0.5f
                        c.fill.color = withAlpha(FOAM, splashAlpha)
                        canvas.drawCircle(dx, dolphinBaseY, dSize * 0.7f, c.fill)
                    }
                }
            }
            EVENT_FISH_JUMP -> {
                val pp = (eventP * 2f - 1f)
                val fdy = fishJumpY - minDim * 0.07f * maxOf(0f, 1f - pp * pp)
                if (fdy < fishJumpY) {
                    val fSize = minDim * 0.028f
                    c.fill.color = c.pal.shade(FISH_COL, 0.05f)
                    canvas.save()
                    canvas.translate(fishJumpX, fdy)
                    val angle = -(1f - pp * pp) * 70f * (if (eventP < 0.5f) 1f else -1f)
                    canvas.rotate(angle)
                    canvas.scale(fSize, fSize)
                    canvas.drawPath(fishBody, c.fill)
                    canvas.drawPath(fishTail, c.fill)
                    canvas.restore()
                }
            }
            EVENT_FISH_SCHOOL -> {
                val sSize = minDim * 0.016f
                val baseCol = c.pal.shade(FISH_COL, 0.08f)
                for (i in 0 until 12) {
                    val fx = schoolLeadX + schoolOffX[i] * sSize * 2.5f
                    val fy = schoolLeadY + schoolOffY[i] * sSize * 2.5f
                    if (fx < -sSize * 2 || fx > width + sSize * 2) continue
                    c.fill.color = withAlpha(baseCol, 0.75f + 0.25f * (i % 3) * 0.5f)
                    canvas.save()
                    canvas.translate(fx, fy)
                    canvas.scale(sSize * schoolDir, sSize)
                    canvas.drawPath(schoolBody, c.fill)
                    canvas.drawPath(schoolTail, c.fill)
                    canvas.restore()
                }
            }
            EVENT_TURTLE -> {
                val tSize = minDim * 0.055f
                c.fill.color = c.pal.shade(TURTLE_COL, 0.06f)
                canvas.save()
                canvas.translate(turtleX, turtleY)
                canvas.scale(tSize, tSize)
                canvas.drawPath(turtleBody, c.fill)
                c.fill.color = withAlpha(c.pal.shade(TURTLE_COL, 0.06f), 0.75f)
                canvas.drawPath(turtleFlippers, c.fill)
                canvas.restore()
            }
        }
    }

    // ── Çizim: ön plan ────────────────────────────────────────────────────────

    override fun drawFront(c: SceneContext) {
        c.fog(2)
        val canvas = c.canvas
        val md = minDim

        // Plaj zemini
        c.fill.color = c.pal.shade(SAND, 0f)
        canvas.drawPath(beach, c.fill)

        // Köpüklü dalga
        c.stroke.strokeWidth = (md * 0.0032f).coerceAtLeast(1.2f)
        for (k in waveFoam.indices) {
            val a = 0.38f + 0.12f * sin(c.t * 0.9f + k * 1.5f)
            c.stroke.color = withAlpha(FOAM, a)
            canvas.drawPath(waveFoam[k], c.stroke)
        }

        // Kabuklar ve yıldız
        c.fill.color = c.pal.shade(SHELL_COL, 0f)
        for (shell in shellPaths) canvas.drawPath(shell, c.fill)
        c.fill.color = c.pal.shade(STARFISH_COL, 0f)
        canvas.drawPath(starfishPath, c.fill)

        // Yengeç (event) — kumsal üstünde
        if (currentEvent == EVENT_CRAB) drawCrab(c)

        // Bungalovlar (beach side)
        drawBungalows(c)

        // Şemsiye gölgesi
        c.fill.color = withAlpha(SHADOW, 0.22f)
        canvas.drawOval(umShadow, c.fill)

        // Şezlong gölgeleri
        c.fill.color = withAlpha(SHADOW, 0.18f)
        canvas.drawOval(loungerShadow1, c.fill)
        canvas.drawOval(loungerShadow2, c.fill)

        // Şezlonglar — dark wood frame
        c.fill.color = c.pal.shade(LOUNGER_FRAME, 0f)
        canvas.drawPath(lounger1, c.fill)
        canvas.drawPath(lounger2, c.fill)

        // Şezlong yastıkları (white-turquoise stripes)
        drawLoungerCushion(c, umX - umR * 1.1f - md * 0.19f - md * 0.012f,
            umBase + md * 0.02f, md * 0.19f, md * 0.030f)
        drawLoungerCushion(c, umX + umR * 1.1f + md * 0.012f,
            umBase + md * 0.02f, md * 0.19f, md * 0.030f)

        // Şemsiye direği
        c.fill.color = c.pal.shade(POST_COL, 0f)
        canvas.drawPath(umbrellaPost, c.fill)
        // Şemsiye kubbe
        c.fill.color = c.pal.shade(UMBRELLA_COL, 0f)
        canvas.drawPath(umbrella, c.fill)
        // Çerçeve çizgileri (sazdan dokusu — ince çizgiler)
        c.stroke.color = withAlpha(c.pal.shade(THATCH_DARK, 0f), 0.35f)
        c.stroke.strokeWidth = md * 0.0028f
        val stripeCount = 7
        for (si in 0 until stripeCount) {
            val tx2 = umX - umR + (2f * umR * si / (stripeCount - 1))
            val ty2 = umBase - umR * 0.55f + umR * 0.08f * sin(PI.toFloat() * si.toFloat() / (stripeCount - 1))
            canvas.drawLine(umX, umBase - umR * 1.1f, tx2, ty2, c.stroke)
        }
        // Saçak (fringe)
        c.stroke.color = c.pal.shade(THATCH_DARK, 0f)
        c.stroke.strokeWidth = md * 0.0022f
        canvas.drawPath(umbrellaFringe, c.stroke)

        // Masa ve kokteyl
        c.fill.color = c.pal.shade(PIER_WOOD, 0f)
        canvas.drawPath(tablePath, c.fill)
        c.fill.color = c.pal.shade(COCKTAIL_COL, 0f)
        canvas.drawPath(cocktailPath, c.fill)
        c.stroke.color = c.pal.shade(POST_COL, 0f)
        c.stroke.strokeWidth = md * 0.003f
        canvas.drawPath(cocktailPath, c.stroke)

        // Sol palmiyeler
        drawPalm(c, palm1X, palm1BaseY, palmH, 0.17f, 1f, 0f)
        drawPalm(c, palm2X, palm2BaseY, palmH, -0.09f, -1f, 0.3f)

        // Hamak (iki palmiye arasında, sabit konum)
        c.fill.color = withAlpha(c.pal.shade(HAMMOCK_COL, 0f), 0.88f)
        canvas.drawPath(hammock, c.fill)
        c.stroke.color = c.pal.shade(POST_COL, 0f)
        c.stroke.strokeWidth = (md * 0.004f).coerceAtLeast(1.5f)
        canvas.drawPath(hammockRopes, c.stroke)
    }

    private fun drawLoungerCushion(c: SceneContext, lx: Float, ly: Float, lw: Float, lh: Float) {
        val canvas = c.canvas
        val stripes = 5
        for (s in 0 until stripes) {
            val t0 = s.toFloat() / stripes
            val t1 = (s + 1f) / stripes
            val x0 = lx + lw * t0; val x1 = lx + lw * t1
            c.fill.color = if (s % 2 == 0) CUSHION_WHITE else CUSHION_TEAL
            canvas.drawRect(x0, ly, x1, ly + lh, c.fill)
        }
        // Pillow at head end
        c.fill.color = CUSHION_WHITE
        canvas.drawRect(lx, ly - lh * 0.3f, lx + lw * 0.22f, ly + lh * 0.6f, c.fill)
    }

    private fun drawBungalows(c: SceneContext) {
        val canvas = c.canvas
        val md = minDim
        for (i in 0 until bungCount) {
            // Sand shadow
            c.fill.color = withAlpha(SHADOW, 0.20f)
            canvas.drawOval(bungShadow[i], c.fill)

            // Stilts
            c.fill.color = c.pal.shade(POST_COL, 0f)
            canvas.drawPath(bungStilts[i], c.fill)

            // Veranda
            c.fill.color = c.pal.shade(PIER_WOOD, 0f)
            canvas.drawPath(bungVeranda[i], c.fill)

            // Steps
            c.fill.color = c.pal.shade(POST_COL, 0f)
            canvas.drawPath(bungSteps[i], c.fill)

            // Body
            c.fill.color = c.pal.shade(BUNG_WALL, 0f)
            canvas.drawPath(bungBody[i], c.fill)

            // Door
            c.fill.color = c.pal.shade(PIER_WOOD, 0f)
            canvas.drawPath(bungDoor[i], c.fill)

            // Window
            val winCol = lerpColor(c.pal.shade(WINDOW_DARK, 0f), WINDOW_LIT, c.nightLit * 0.9f)
            c.fill.color = winCol
            canvas.drawPath(bungWindow[i], c.fill)

            // Roof — 3 thatch layers
            val thatchAlphas = floatArrayOf(1.0f, 0.65f, 0.40f)
            for (layer in 0..2) {
                val baseCol = if (layer == 0) THATCH else THATCH_DARK
                c.fill.color = withAlpha(c.pal.shade(baseCol, 0.02f), thatchAlphas[layer])
                canvas.drawPath(bungRoof[i][layer], c.fill)
            }

            // Night glows
            if (c.nightLit > 0.05f) {
                bungGlow[i].draw(c, bungGlowX[i], bungGlowY[i],
                    md * 0.18f, c.nightLit * 0.70f)
                bungVerGlow[i].draw(c, bungVerGlowX[i], bungVerGlowY[i],
                    md * 0.15f, c.nightLit * 0.55f)
            }
        }
    }

    private fun drawPalm(c: SceneContext, x: Float, baseY: Float, h: Float,
                          lean: Float, leanSign: Float, seed: Float) {
        c.beginSway(x, baseY, h, seed, c.sway * 1.25f, lean + c.lean * leanSign * 0.5f)
        val canvas = c.canvas
        c.fill.color = c.pal.shade(TRUNK_COL, 0f)
        canvas.drawPath(palmTrunk, c.fill)
        val sunset = c.pal.daylight < 0.28f && c.sunAlt > -7f
        for (i in palmLeaves.indices) {
            val leafBase = when {
                sunset -> PALM_DARK
                palmLeafAlt[i] -> PALM_DARK2
                else -> PALM_GREEN
            }
            val leafCol = multiply(c.pal.shade(leafBase, 0f), c.pal.light)
            c.fill.color = leafCol
            canvas.drawPath(palmLeaves[i], c.fill)
        }
        // Night: small glowing dots at leaf tips (string lights)
        if (c.nightLit > 0.25f) {
            c.fill.color = withAlpha(LIGHT_STR, c.nightLit * 0.9f)
            for (i in leafTipX.indices) {
                canvas.drawCircle(leafTipX[i], leafTipY[i], 0.016f, c.fill)
            }
        }
        canvas.restore()
    }

    private fun drawCrab(c: SceneContext) {
        val canvas = c.canvas
        val cSize = minDim * 0.028f
        val vis = clamp01(minOf(eventP / 0.1f, (1f - eventP) / 0.15f))
        if (vis < 0.01f) return
        val clawAngle = sin(c.t * 4f + crabX) * 15f
        c.fill.color = withAlpha(c.pal.shade(CRAB_COL, 0f), vis)
        canvas.save()
        canvas.translate(crabX, crabY)
        canvas.rotate(clawAngle)
        canvas.scale(cSize, cSize)
        canvas.drawPath(crabBody, c.fill)
        c.stroke.color = withAlpha(c.pal.shade(CRAB_COL, 0f), vis * 0.9f)
        c.stroke.strokeWidth = 0.08f
        canvas.drawPath(crabClaws, c.stroke)
        canvas.restore()
    }

    // ── Renkler ve sabitler ───────────────────────────────────────────────────

    companion object {
        private val SAND          = Color.rgb(250, 238, 212)   // warm white
        private val ISLAND        = Color.rgb(238, 220, 175)
        private val PIER_WOOD     = Color.rgb(168, 122, 66)
        private val POST_COL      = Color.rgb(135, 98, 58)
        private val BUNG_WALL     = Color.rgb(248, 243, 230)
        private val WINDOW_DARK   = Color.rgb(100, 130, 160)
        private val WINDOW_LIT    = 0xFFFFD27E.toInt()
        private val THATCH        = Color.rgb(195, 148, 60)
        private val THATCH_DARK   = Color.rgb(148, 110, 38)
        private val TRUNK_COL     = Color.rgb(148, 108, 56)
        private val PALM_GREEN    = Color.rgb(55, 148, 58)
        private val PALM_DARK     = Color.rgb(28, 68, 32)
        private val PALM_DARK2    = Color.rgb(42, 118, 46)
        private val FOAM          = 0xFFEEF4FF.toInt()
        private val LOUNGER_FRAME = Color.rgb(100, 70, 35)
        private val CUSHION_WHITE = 0xFFF5F5F5.toInt()
        private val CUSHION_TEAL  = Color.rgb(100, 210, 200)
        private val UMBRELLA_COL  = Color.rgb(195, 148, 60)
        private val COCKTAIL_COL  = Color.rgb(255, 200, 50)
        private val STARFISH_COL  = Color.rgb(230, 110, 60)
        private val SHELL_COL     = Color.rgb(240, 220, 180)
        private val HAMMOCK_COL   = Color.rgb(220, 180, 100)
        private val LAMP          = Color.rgb(255, 215, 130)
        private val LIGHT_STR     = 0xFFFFE050.toInt()
        private val SAIL_HULL     = Color.rgb(242, 240, 232)
        private val SAIL_SAIL     = Color.rgb(252, 250, 242)
        private val DOLPHIN       = Color.rgb(78, 128, 160)
        private val FISH_COL      = Color.rgb(255, 185, 55)
        private val TURTLE_COL    = Color.rgb(58, 108, 68)
        private val CRAB_COL      = Color.rgb(200, 75, 48)
        private val LIGHTHOUSE_COL= Color.rgb(240, 235, 210)
        private val BOAT_COL      = Color.rgb(180, 140, 80)
        private val SHADOW        = Color.rgb(80, 55, 20)

        const val EVENT_NONE        = 0
        const val EVENT_DOLPHIN     = 1
        const val EVENT_FISH_JUMP   = 2
        const val EVENT_FISH_SCHOOL = 3
        const val EVENT_TURTLE      = 4
        const val EVENT_CRAB        = 5
        const val EVENT_SAILBOAT    = 6

        val EVENT_DUR = floatArrayOf(0f, 3.5f, 2.2f, 10f, 16f, 5.5f, 26f)
    }
}

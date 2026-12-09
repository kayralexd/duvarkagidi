package com.duvarkagidi.canli.scene.istanbul

import android.graphics.Color
import android.graphics.Path
import com.duvarkagidi.canli.scene.QuadChain
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.Scenery
import com.duvarkagidi.canli.scene.SkyPalette.Companion.clamp01
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.multiply
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import java.util.Random
import kotlin.math.abs
import kotlin.math.sin

/**
 * İstanbul Boğazı: arkada Anadolu yakası ve Çamlıca, ortada Boğaz Köprüsü,
 * suda Kız Kulesi ve vapur, önde cami, Galata Kulesi ve renkli evler.
 * Gece camiler ve kuleler ışıklandırılır, pencereler teker teker yanar.
 */
class IstanbulScene : Scenery() {
    override val waterTint: Int = Color.rgb(196, 224, 234)

    // --- Anadolu yakası ---
    private val asiaChain = QuadChain(6)
    private val asiaHills = Path()
    private val asiaBuildings = Path()
    private val camlica = Path()
    private val farMosque = Path()
    private val lightX = FloatArray(LIGHTS)
    private val lightY = FloatArray(LIGHTS)
    private val lightThr = FloatArray(LIGHTS)
    private val lightPh = FloatArray(LIGHTS)

    // --- Köprü ---
    private val bridgeSolid = Path()
    private val bridgeCable = Path()
    private val hangers = FloatArray(HANGERS * 4)
    private val bLightX = FloatArray(BRIDGE_LIGHTS)
    private val bLightY = FloatArray(BRIDGE_LIGHTS)
    private var bridgeWaterY = 0f
    private var tower1X = 0f
    private var tower2X = 0f
    private var towerTop = 0f

    // --- Kız Kulesi ---
    private val kizRock = Path()
    private val kizStone = Path()
    private val kizRoof = Path()
    private val kizWindows = Path()
    private var kizBase = 0f

    // --- Vapur (birim şekiller) ---
    private val ferryDark = Path()
    private val ferryWhite = Path()
    private val ferryChimney = Path()
    private val ferryChimneyTop = Path()
    private val ferryWindows = Path()
    private var ferryX = 0f
    private var ferryY = 0f
    private var ferryLen = 0f
    private var ferrySpeed = 0f
    private var ferryWait = 0f
    private var ferryBob = 0f
    private val rand = Random(1453L)

    // --- Martılar ---
    private val gullX = FloatArray(GULLS)
    private val gullY = FloatArray(GULLS)
    private val gullV = FloatArray(GULLS)
    private val gullPh = FloatArray(GULLS)
    private val gullS = FloatArray(GULLS)
    private val gullPath = Path()
    private var gullAlpha = 0f

    // --- Avrupa yakası (ön plan) ---
    private val landChain = QuadChain(5)
    private val land = Path()
    private val landRidge = Path()
    private val mosqueStone = Path()
    private val mosqueLead = Path()
    private val mosqueWindows = Path()
    private val galataStone = Path()
    private val galataRoof = Path()
    private val galataWindows = Path()
    private val roofsA = Path()
    private val roofsB = Path()
    private val frontRoofs = Path()

    private var houseCount = 0
    private val hX = FloatArray(MAX_HOUSES)
    private val hBase = FloatArray(MAX_HOUSES)
    private val hW = FloatArray(MAX_HOUSES)
    private val hH = FloatArray(MAX_HOUSES)
    private val hColor = IntArray(MAX_HOUSES)
    private val hRow = IntArray(MAX_HOUSES)
    private val hThr1 = FloatArray(MAX_HOUSES)
    private val hThr2 = FloatArray(MAX_HOUSES)

    private var frontWinCount = 0
    private val fwX = FloatArray(MAX_FRONT_WIN)
    private val fwY = FloatArray(MAX_FRONT_WIN)
    private val fwThr = FloatArray(MAX_FRONT_WIN)
    private var frontWinSize = 0f

    private val cypress = Path()
    private val roundTree = Path()
    private val trunk = Path()
    private var treeCount = 0
    private val tX = FloatArray(MAX_TREES)
    private val tBase = FloatArray(MAX_TREES)
    private val tH = FloatArray(MAX_TREES)
    private val tCypress = BooleanArray(MAX_TREES)
    private val tLayer = IntArray(MAX_TREES)   // 0: evlerin arasında, 1: caminin yanında

    override fun buildScene() {
        val w = width; val h = height; val md = minDim
        val rnd = Random(1453L)
        horizonY = h * (if (portrait) 0.555f else 0.56f)
        waterBottom = h * (if (portrait) 0.84f else 0.86f)
        skyTopY = h * (if (portrait) 0.11f else 0.13f)
        sunBaseY = horizonY - h * 0.02f
        towerTop = h * (if (portrait) 0.43f else 0.35f)
        mountainTopY = towerTop

        buildAsia(rnd)
        buildBridge()
        buildKizKulesi()
        IstanbulShapes.buildFerry(ferryDark, ferryWhite, ferryChimney, ferryChimneyTop, ferryWindows)
        ferryLen = md * 0.2f
        ferryY = horizonY + (waterBottom - horizonY) * 0.24f
        ferrySpeed = w / 75f
        ferryX = w * 0.55f
        ferryWait = 0f
        buildGulls(rnd)
        buildFront(rnd)
    }

    // ---------------- Kurulum ----------------

    private fun buildAsia(rnd: Random) {
        val w = width; val h = height; val hz = horizonY; val md = minDim
        asiaChain.start(0f, hz - h * 0.030f)
        asiaChain.quad(w * 0.12f, hz - h * 0.046f, w * 0.24f, hz - h * 0.036f)
        asiaChain.quad(w * 0.36f, hz - h * 0.026f, w * 0.46f, hz - h * 0.034f)
        asiaChain.quad(w * 0.56f, hz - h * 0.062f, w * 0.64f, hz - h * 0.054f)
        asiaChain.quad(w * 0.74f, hz - h * 0.044f, w * 0.84f, hz - h * 0.032f)
        asiaChain.quad(w * 0.93f, hz - h * 0.024f, w, hz - h * 0.036f)
        asiaHills.reset()
        asiaChain.appendTo(asiaHills)
        asiaHills.lineTo(w, hz + 2f); asiaHills.lineTo(0f, hz + 2f); asiaHills.close()

        // Kıyıda sık, yamaçta seyrek küçük binalar
        asiaBuildings.reset()
        var x = 0f
        while (x < w) {
            val bw = md * (0.008f + rnd.nextFloat() * 0.012f)
            val bh = h * (0.004f + rnd.nextFloat() * 0.010f)
            asiaBuildings.addRect(x, hz - bh, x + bw * 0.92f, hz + 1f, Path.Direction.CW)
            x += bw
        }
        for (i in 0 until 70) {
            val bx = rnd.nextFloat() * w
            val top = asiaChain.yAt(bx)
            val by = hz + (top - hz) * rnd.nextFloat() * 0.75f
            val bw = md * (0.006f + rnd.nextFloat() * 0.008f)
            val bh = h * (0.003f + rnd.nextFloat() * 0.006f)
            asiaBuildings.addRect(bx, by - bh, bx + bw, by + h * 0.004f, Path.Direction.CW)
        }
        // Gece kıyı ışıkları
        for (i in 0 until LIGHTS) {
            val lx = rnd.nextFloat() * w
            val top = asiaChain.yAt(lx)
            lightX[i] = lx
            lightY[i] = hz - 2f + (top - hz) * rnd.nextFloat() * rnd.nextFloat()
            lightThr[i] = rnd.nextFloat() * 0.85f
            lightPh[i] = rnd.nextFloat() * 6.28f
        }

        // Çamlıca Kulesi: tepenin üstünde ince, sivrilen gövde
        camlica.reset()
        val cx = w * 0.635f
        val cb = asiaChain.yAt(cx) + 2f
        val ch = h * (if (portrait) 0.075f else 0.09f)
        camlica.moveTo(cx - md * 0.006f, cb)
        camlica.lineTo(cx - md * 0.0025f, cb - ch)
        camlica.lineTo(cx + md * 0.0025f, cb - ch)
        camlica.lineTo(cx + md * 0.006f, cb)
        camlica.close()
        camlica.addRect(cx - md * 0.010f, cb - ch * 0.80f, cx + md * 0.010f, cb - ch * 0.80f + h * 0.008f, Path.Direction.CW)
        camlica.addRect(cx - md * 0.001f, cb - ch - h * 0.025f, cx + md * 0.001f, cb - ch, Path.Direction.CW)

        // Çamlıca Camii (uzakta, küçük)
        farMosque.reset()
        val mx = w * 0.50f
        IstanbulShapes.addMosque(farMosque, farMosque, null, mx, asiaChain.yAt(mx) + h * 0.004f,
            md * 0.011f, 4, md * 0.06f)
    }

    private fun buildBridge() {
        val w = width; val h = height; val md = minDim
        tower1X = w * (if (portrait) 0.18f else 0.24f)
        tower2X = w * (if (portrait) 0.82f else 0.76f)
        bridgeWaterY = horizonY + h * 0.03f
        val deckY = bridgeWaterY - h * 0.024f
        val deckH = (h * 0.005f).coerceAtLeast(2f)
        val tw = md * 0.014f

        bridgeSolid.reset()
        for (tx in floatArrayOf(tower1X, tower2X)) {
            bridgeSolid.addRect(tx - tw / 2, towerTop, tx + tw / 2, bridgeWaterY, Path.Direction.CW)
            bridgeSolid.addRect(tx - tw * 0.8f, towerTop - h * 0.004f, tx + tw * 0.8f, towerTop + h * 0.004f, Path.Direction.CW)
            bridgeSolid.addRect(tx - tw * 0.75f, deckY - h * 0.002f, tx + tw * 0.75f, deckY + deckH + h * 0.002f, Path.Direction.CW)
        }
        bridgeSolid.addRect(-0.05f * w, deckY, 1.05f * w, deckY + deckH, Path.Direction.CW)

        // Ana kablo: kulelerin tepesinden ortada tabliyeye yaklaşan zincir eğrisi
        val low = deckY - h * 0.006f
        val ctrlY = 2 * low - towerTop
        val span = tower2X - tower1X
        val leftAnchor = tower1X - span * 0.45f
        val rightAnchor = tower2X + span * 0.45f
        bridgeCable.reset()
        bridgeCable.moveTo(leftAnchor, deckY)
        bridgeCable.quadTo((leftAnchor + tower1X) / 2, (deckY + towerTop) / 2 + h * 0.012f, tower1X, towerTop)
        bridgeCable.quadTo((tower1X + tower2X) / 2, ctrlY, tower2X, towerTop)
        bridgeCable.quadTo((tower2X + rightAnchor) / 2, (deckY + towerTop) / 2 + h * 0.012f, rightAnchor, deckY)

        for (k in 0 until HANGERS) {
            val u = (k + 1f) / (HANGERS + 1f)
            val m = 1 - u
            val x = tower1X + span * u
            val y = m * m * towerTop + 2 * m * u * ctrlY + u * u * towerTop
            hangers[k * 4] = x; hangers[k * 4 + 1] = y
            hangers[k * 4 + 2] = x; hangers[k * 4 + 3] = deckY
        }
        for (k in 0 until BRIDGE_LIGHTS) {
            val u = (k + 0.5f) / BRIDGE_LIGHTS
            val m = 1 - u
            bLightX[k] = tower1X + span * u
            bLightY[k] = m * m * towerTop + 2 * m * u * ctrlY + u * u * towerTop
        }
    }

    private fun buildKizKulesi() {
        val u = minDim * 0.045f
        val x = width * (if (portrait) 0.70f else 0.66f)
        kizBase = horizonY + (waterBottom - horizonY) * 0.42f
        val b = kizBase
        kizRock.reset(); kizStone.reset(); kizRoof.reset(); kizWindows.reset()
        kizRock.addRoundRect(x - 1.7f * u, b - 0.25f * u, x + 1.9f * u, b + 0.1f * u, 0.15f * u, 0.15f * u, Path.Direction.CW)
        kizStone.addRect(x - 1.2f * u, b - 0.85f * u, x + 1.3f * u, b - 0.24f * u, Path.Direction.CW)
        kizRoof.addRect(x - 1.27f * u, b - 0.95f * u, x + 1.37f * u, b - 0.84f * u, Path.Direction.CW)
        kizStone.addRect(x - 0.32f * u, b - 2.3f * u, x + 0.32f * u, b - 0.84f * u, Path.Direction.CW)
        kizStone.addRect(x - 0.42f * u, b - 2.36f * u, x + 0.42f * u, b - 2.26f * u, Path.Direction.CW)
        kizStone.addRect(x - 0.24f * u, b - 2.7f * u, x + 0.24f * u, b - 2.35f * u, Path.Direction.CW)
        kizRoof.moveTo(x - 0.3f * u, b - 2.69f * u)
        kizRoof.lineTo(x, b - 3.35f * u)
        kizRoof.lineTo(x + 0.3f * u, b - 2.69f * u)
        kizRoof.close()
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

    private fun buildGulls(rnd: Random) {
        for (i in 0 until GULLS) {
            gullX[i] = rnd.nextFloat() * width
            gullY[i] = skyTopY + (horizonY - height * 0.1f - skyTopY) * rnd.nextFloat()
            val dir = if (rnd.nextBoolean()) 1f else -1f
            gullV[i] = dir * minDim * (0.03f + rnd.nextFloat() * 0.03f)
            gullPh[i] = rnd.nextFloat() * 6.28f
            gullS[i] = minDim * (0.011f + rnd.nextFloat() * 0.01f)
        }
    }

    private fun ly(fPortrait: Float): Float =
        height * (if (portrait) fPortrait else 0.86f - (0.84f - fPortrait) * 0.9f)

    private fun buildFront(rnd: Random) {
        val w = width; val h = height; val md = minDim

        // Avrupa yakası: solda tarihi yarımada tepesi, ortada suya inen kıyı, sağda Galata sırtı
        landChain.start(0f, ly(0.73f))
        landChain.quad(w * 0.2f, ly(0.722f), w * 0.38f, ly(0.765f))
        landChain.quad(w * 0.5f, ly(0.80f), w * 0.58f, ly(0.845f))
        landChain.quad(w * 0.68f, ly(0.80f), w * 0.82f, ly(0.775f))
        landChain.quad(w * 0.92f, ly(0.76f), w, ly(0.765f))
        land.reset(); landRidge.reset()
        landChain.appendTo(land)
        land.lineTo(w, h); land.lineTo(0f, h); land.close()
        landChain.appendTo(landRidge)

        // Cami
        val cx = w * (if (portrait) 0.26f else 0.24f)
        val s = md * 0.07f
        val mBase = landChain.yAt(cx) + h * 0.006f
        mosqueStone.reset(); mosqueLead.reset(); mosqueWindows.reset()
        IstanbulShapes.addMosque(mosqueStone, mosqueLead, mosqueWindows, cx, mBase, s, 4, md * 0.33f)

        // Galata Kulesi
        val gx = w * (if (portrait) 0.86f else 0.84f)
        val gb = landChain.yAt(gx) + h * 0.004f
        val gw = md * 0.06f
        val gh = md * 0.2f
        galataStone.reset(); galataRoof.reset(); galataWindows.reset()
        galataStone.addRect(gx - gw / 2, gb - gh, gx + gw / 2, gb, Path.Direction.CW)
        galataStone.addRect(gx - gw * 0.6f, gb - gh - md * 0.012f, gx + gw * 0.6f, gb - gh, Path.Direction.CW)
        galataStone.addRect(gx - gw * 0.46f, gb - gh - md * 0.042f, gx + gw * 0.46f, gb - gh - md * 0.011f, Path.Direction.CW)
        galataRoof.moveTo(gx - gw * 0.54f, gb - gh - md * 0.041f)
        galataRoof.lineTo(gx, gb - gh - md * 0.118f)
        galataRoof.lineTo(gx + gw * 0.54f, gb - gh - md * 0.041f)
        galataRoof.close()
        galataRoof.addRect(gx - md * 0.0015f, gb - gh - md * 0.135f, gx + md * 0.0015f, gb - gh - md * 0.11f, Path.Direction.CW)
        for (row in 0 until 3) {
            val y = gb - gh * (0.25f + row * 0.25f)
            for (col in -1..1) {
                val x = gx + col * gw * 0.3f
                galataWindows.addRect(x - gw * 0.06f, y - md * 0.012f, x + gw * 0.06f, y, Path.Direction.CW)
            }
        }
        for (col in 0 until 4) {
            val x = gx - gw * 0.3f + col * gw * 0.2f
            galataWindows.addRect(x - gw * 0.05f, gb - gh - md * 0.036f, x + gw * 0.05f, gb - gh - md * 0.018f, Path.Direction.CW)
        }

        // Evler: A sırası kıyı çizgisinde (caminin ve kulenin arkası boş), B sırası aşağıda
        houseCount = 0
        roofsA.reset(); roofsB.reset()
        var x = md * 0.02f
        while (x < w) {
            val hw = md * (0.035f + rnd.nextFloat() * 0.02f)
            val free = abs(x - cx) > 2.9f * s && abs(x - gx) > gw * 0.95f
            if (free) addHouse(rnd, x, landChain.yAt(x) + md * 0.012f, hw, md * (0.04f + rnd.nextFloat() * 0.025f), 0)
            x += hw + md * (0.008f + rnd.nextFloat() * 0.02f)
        }
        x = md * 0.03f
        while (x < w) {
            val hw = md * (0.04f + rnd.nextFloat() * 0.025f)
            addHouse(rnd, x, landChain.yAt(x) + md * (0.085f + rnd.nextFloat() * 0.025f), hw,
                md * (0.045f + rnd.nextFloat() * 0.025f), 1)
            x += hw + md * (0.01f + rnd.nextFloat() * 0.02f)
        }

        // En önde çatı sırası (alt ikonların arkasını sakinleştirir) ve pencereleri
        frontRoofs.reset()
        frontWinCount = 0
        frontWinSize = md * 0.012f
        val y0 = h * (if (portrait) 0.915f else 0.93f)
        frontRoofs.moveTo(0f, h)
        frontRoofs.lineTo(0f, y0)
        x = 0f
        while (x < w) {
            val gwid = md * (0.06f + rnd.nextFloat() * 0.05f)
            val eave = y0 + (rnd.nextFloat() - 0.5f) * h * 0.012f
            frontRoofs.lineTo(x, eave)
            frontRoofs.lineTo(x + gwid / 2, eave - gwid * 0.32f)
            frontRoofs.lineTo(x + gwid, eave)
            if (frontWinCount < MAX_FRONT_WIN && rnd.nextFloat() < 0.8f) {
                fwX[frontWinCount] = x + gwid * (0.3f + rnd.nextFloat() * 0.3f)
                fwY[frontWinCount] = eave + h * (0.012f + rnd.nextFloat() * 0.02f)
                fwThr[frontWinCount] = rnd.nextFloat() * 0.9f
                frontWinCount++
            }
            x += gwid
        }
        frontRoofs.lineTo(w, y0)
        frontRoofs.lineTo(w, h)
        frontRoofs.close()

        // Ağaçlar: caminin iki yanında serviler, evlerin arasında yuvarlak ağaçlar
        IstanbulShapes.buildTrees(cypress, roundTree, trunk)
        treeCount = 0
        addTree(cx - 2.95f * s, landChain.yAt(cx - 2.95f * s) + md * 0.01f, md * 0.14f, true, 1)
        addTree(cx + 2.95f * s, landChain.yAt(cx + 2.95f * s) + md * 0.01f, md * 0.12f, true, 1)
        addTree(cx + 3.25f * s, landChain.yAt(cx + 3.25f * s) + md * 0.012f, md * 0.10f, true, 1)
        addTree(gx - gw * 1.3f, landChain.yAt(gx - gw * 1.3f) + md * 0.012f, md * 0.11f, true, 1)
        for (fx in floatArrayOf(0.04f, 0.47f, 0.70f, 0.97f)) {
            val tx = w * fx
            addTree(tx, landChain.yAt(tx) + md * 0.02f, md * (0.07f + rnd.nextFloat() * 0.03f), false, 0)
        }
    }

    private fun addHouse(rnd: Random, x: Float, base: Float, w: Float, h: Float, row: Int) {
        if (houseCount >= MAX_HOUSES) return
        val i = houseCount++
        hX[i] = x; hBase[i] = base; hW[i] = w; hH[i] = h; hRow[i] = row
        hColor[i] = rnd.nextInt(HOUSE_COLORS.size)
        hThr1[i] = rnd.nextFloat() * 0.95f
        hThr2[i] = rnd.nextFloat() * 0.95f
        val roofs = if (row == 0) roofsA else roofsB
        val top = base - h
        val o = w * 0.08f
        roofs.moveTo(x - o, top)
        roofs.lineTo(x + w / 2, top - w * 0.34f)
        roofs.lineTo(x + w + o, top)
        roofs.close()
    }

    private fun addTree(x: Float, base: Float, h: Float, isCypress: Boolean, layer: Int) {
        if (treeCount >= MAX_TREES) return
        tX[treeCount] = x; tBase[treeCount] = base; tH[treeCount] = h
        tCypress[treeCount] = isCypress; tLayer[treeCount] = layer
        treeCount++
    }

    // ---------------- Hareket ----------------

    override fun update(c: SceneContext) {
        val dt = c.dt
        // Vapur: sağdan sola geçer, bir süre bekler, yeniden gelir
        if (ferryWait > 0f) {
            ferryWait -= dt
            if (ferryWait <= 0f) ferryX = width + ferryLen
        } else {
            ferryX -= ferrySpeed * dt
            if (ferryX < -ferryLen) ferryWait = 8f + rand.nextFloat() * 14f
        }
        ferryBob = sin(c.t * 1.3f) * minDim * 0.0012f

        // Martılar: gündüz, yağmur ve sis yokken
        val b = c.blend
        val want = if (c.pal.daylight > 0.35f && b.rain < 0.4f && b.storm < 0.2f && b.fog < 0.6f) 1f else 0f
        gullAlpha += (want - gullAlpha) * clamp01(dt / 2f)
        for (i in 0 until GULLS) {
            gullX[i] += gullV[i] * dt
            gullY[i] += sin(c.t * 0.4f + gullPh[i]) * minDim * 0.004f * dt
            val m = gullS[i] * 2f
            if (gullX[i] > width + m) gullX[i] = -m else if (gullX[i] < -m) gullX[i] = width + m
        }
    }

    // ---------------- Çizim ----------------

    override fun drawBack(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit

        drawGulls(c)

        fill.color = pal.shade(ASIA_HILL, 0.42f)
        canvas.drawPath(asiaHills, fill)
        fill.color = pal.shade(ASIA_BLD, 0.45f)
        canvas.drawPath(asiaBuildings, fill)
        fill.color = pal.shade(CAMLICA, 0.4f)
        canvas.drawPath(camlica, fill)
        fill.color = lerpColor(pal.shade(ASIA_BLD, 0.4f), multiply(FLOOD, ASIA_BLD), lit * 0.35f)
        canvas.drawPath(farMosque, fill)

        // Karşı kıyının gece ışıkları
        if (lit > 0.02f) {
            val r = (minDim * 0.0018f).coerceAtLeast(1f)
            val fogDim = 1f - c.blend.fog * 0.7f
            for (i in 0 until LIGHTS) {
                val on = clamp01((lit - lightThr[i]) * 4f)
                if (on <= 0f) continue
                val tw = 0.8f + 0.2f * sin(c.t * 1.7f + lightPh[i])
                fill.color = withAlpha(CITY_LIGHT, on * tw * fogDim)
                canvas.drawCircle(lightX[i], lightY[i], r, fill)
            }
        }
        c.fog(0)

        // Köprü
        drawBridge(c, 1f)
    }

    private fun drawBridge(c: SceneContext, alpha: Float) {
        val canvas = c.canvas
        val pal = c.pal
        val col = withAlpha(pal.shade(BRIDGE, 0.22f), alpha)
        c.fill.color = col
        canvas.drawPath(bridgeSolid, c.fill)
        c.stroke.color = col
        c.stroke.strokeWidth = (minDim * 0.0035f).coerceAtLeast(1.5f)
        canvas.drawPath(bridgeCable, c.stroke)
        if (alpha < 1f) return
        c.stroke.strokeWidth = (minDim * 0.0011f).coerceAtLeast(1f)
        c.stroke.color = withAlpha(col, 0.7f)
        canvas.drawLines(hangers, c.stroke)

        // Gece: kablo boyunca yavaşça renk değiştiren ışıklar ve kule tepelerinde kırmızı ikaz
        val lit = c.nightLit
        if (lit > 0.02f) {
            val r = minDim * 0.0026f
            for (k in 0 until BRIDGE_LIGHTS) {
                val hue = 0.5f + 0.5f * sin(c.t * 0.35f + k * 0.28f)
                val lc = lerpColor(BRIDGE_LIGHT_A, BRIDGE_LIGHT_B, hue)
                c.fill.color = withAlpha(lc, 0.18f * lit)
                canvas.drawCircle(bLightX[k], bLightY[k], r * 3f, c.fill)
                c.fill.color = withAlpha(lc, lit)
                canvas.drawCircle(bLightX[k], bLightY[k], r, c.fill)
            }
            val blink = if (sin(c.t * 2.4f) > 0.55f) 1f else 0.2f
            c.fill.color = withAlpha(AVIATION, lit * blink)
            canvas.drawCircle(tower1X, towerTop - height * 0.006f, r * 1.3f, c.fill)
            canvas.drawCircle(tower2X, towerTop - height * 0.006f, r * 1.3f, c.fill)
        }
    }

    private fun drawGulls(c: SceneContext) {
        if (gullAlpha < 0.02f) return
        val canvas = c.canvas
        c.stroke.color = withAlpha(c.pal.shade(GULL, 0.1f), gullAlpha * 0.9f)
        c.stroke.strokeWidth = (minDim * 0.0028f).coerceAtLeast(1.2f)
        for (i in 0 until GULLS) {
            val s = gullS[i]
            val x = gullX[i]; val y = gullY[i]
            // Çoğunlukla süzülür, arada kanat çırpar
            val flap = 0.55f + 0.45f * sin(c.t * 5f + gullPh[i]) * (0.4f + 0.6f * clamp01(sin(c.t * 0.5f + gullPh[i])))
            gullPath.reset()
            gullPath.moveTo(x - s, y + s * (0.5f - flap) * 0.6f)
            gullPath.quadTo(x - s * 0.45f, y - s * 0.6f * flap, x, y)
            gullPath.quadTo(x + s * 0.45f, y - s * 0.6f * flap, x + s, y + s * (0.5f - flap) * 0.6f)
            canvas.drawPath(gullPath, c.stroke)
        }
    }

    override fun drawReflection(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill

        canvas.save()
        canvas.scale(1f, -1f, 0f, horizonY)
        fill.color = withAlpha(pal.shade(ASIA_HILL, 0.42f), 0.5f)
        canvas.drawPath(asiaHills, fill)
        fill.color = withAlpha(pal.shade(ASIA_BLD, 0.45f), 0.45f)
        canvas.drawPath(asiaBuildings, fill)
        canvas.restore()

        canvas.save()
        canvas.scale(1f, -1f, 0f, bridgeWaterY)
        drawBridge(c, 0.35f)
        canvas.restore()

        canvas.save()
        canvas.scale(1f, -1f, 0f, kizBase)
        fill.color = withAlpha(kizStoneColor(c), 0.4f)
        canvas.drawPath(kizStone, fill)
        fill.color = withAlpha(kizRoofColor(c), 0.4f)
        canvas.drawPath(kizRoof, fill)
        canvas.restore()

        if (ferryWait <= 0f) {
            canvas.save()
            canvas.translate(ferryX, ferryY + ferryBob)
            canvas.scale(ferryLen, -ferryLen)
            fill.color = withAlpha(pal.shade(FERRY_WHITE, 0.15f), 0.3f)
            canvas.drawPath(ferryWhite, fill)
            fill.color = withAlpha(pal.shade(FERRY_DARK, 0.15f), 0.3f)
            canvas.drawPath(ferryDark, fill)
            canvas.restore()
        }
    }

    override fun drawOnWater(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit

        // Vapur (Kız Kulesi'nden daha uzakta)
        if (ferryWait <= 0f) {
            fill.color = withAlpha(multiply(WAKE, pal.light), 0.25f)
            canvas.drawOval(ferryX + ferryLen * 0.45f, ferryY - ferryLen * 0.012f,
                ferryX + ferryLen * 1.1f, ferryY + ferryLen * 0.012f, fill)
            canvas.save()
            canvas.translate(ferryX, ferryY + ferryBob)
            canvas.scale(ferryLen, ferryLen)
            fill.color = pal.shade(FERRY_DARK, 0.15f); canvas.drawPath(ferryDark, fill)
            fill.color = pal.shade(FERRY_WHITE, 0.15f); canvas.drawPath(ferryWhite, fill)
            fill.color = pal.shade(FERRY_CHIMNEY, 0.15f); canvas.drawPath(ferryChimney, fill)
            fill.color = pal.shade(FERRY_DARK, 0.15f); canvas.drawPath(ferryChimneyTop, fill)
            fill.color = lerpColor(pal.shade(WINDOW_DARK, 0.15f), WINDOW_LIT, lit)
            canvas.drawPath(ferryWindows, fill)
            canvas.restore()
        }

        // Kız Kulesi
        fill.color = pal.shade(ROCK, 0.18f); canvas.drawPath(kizRock, fill)
        fill.color = kizStoneColor(c); canvas.drawPath(kizStone, fill)
        fill.color = kizRoofColor(c); canvas.drawPath(kizRoof, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.45f)
            canvas.drawPath(kizRoof, fill)
        }
        fill.color = lerpColor(pal.shade(WINDOW_DARK, 0.18f), WINDOW_LIT, lit)
        canvas.drawPath(kizWindows, fill)
    }

    private fun kizStoneColor(c: SceneContext) =
        lerpColor(c.pal.shade(KIZ_STONE, 0.18f), FLOOD, c.nightLit * 0.5f)

    private fun kizRoofColor(c: SceneContext) =
        lerpColor(c.pal.shade(LEAD, 0.18f), multiply(FLOOD, LEAD), c.nightLit * 0.45f)

    override fun drawFront(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit

        fill.color = pal.shade(LAND, 0.04f)
        canvas.drawPath(land, fill)
        c.drawFrostOver(land, landRidge, 0.8f, minDim * 0.004f)

        // A sırası evler ve aralarındaki ağaçlar
        drawHouses(c, 0, 0.06f)
        drawTrees(c, 0)

        // Cami: gece ışıklandırılır
        fill.color = lerpColor(pal.shade(MOSQUE_STONE, 0.06f), FLOOD, lit * 0.55f)
        canvas.drawPath(mosqueStone, fill)
        fill.color = lerpColor(pal.shade(LEAD, 0.06f), multiply(FLOOD, LEAD_LIT), lit * 0.5f)
        canvas.drawPath(mosqueLead, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.5f)
            canvas.drawPath(mosqueLead, fill)
        }
        fill.color = lerpColor(pal.shade(WINDOW_DARK, 0.06f), WINDOW_LIT, lit * 0.8f)
        canvas.drawPath(mosqueWindows, fill)
        drawTrees(c, 1)

        // Galata Kulesi
        fill.color = lerpColor(pal.shade(GALATA_STONE, 0.05f), FLOOD, lit * 0.5f)
        canvas.drawPath(galataStone, fill)
        fill.color = lerpColor(pal.shade(GALATA_ROOF, 0.05f), multiply(FLOOD, LEAD_LIT), lit * 0.45f)
        canvas.drawPath(galataRoof, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.5f)
            canvas.drawPath(galataRoof, fill)
        }
        fill.color = lerpColor(pal.shade(WINDOW_DARK, 0.05f), WINDOW_LIT, lit * 0.7f)
        canvas.drawPath(galataWindows, fill)

        c.fog(2)

        // B sırası evler (daha yakın)
        drawHouses(c, 1, 0.02f)

        // En öndeki çatılar ve pencereleri
        fill.color = pal.shade(FRONT_ROOF, 0f)
        canvas.drawPath(frontRoofs, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.3f)
            canvas.drawPath(frontRoofs, fill)
        }
        val dark = pal.shade(WINDOW_DARK, 0f)
        val ws = frontWinSize
        for (i in 0 until frontWinCount) {
            fill.color = windowColor(dark, lit, fwThr[i])
            canvas.drawRect(fwX[i], fwY[i], fwX[i] + ws, fwY[i] + ws * 1.3f, fill)
        }
    }

    private fun windowColor(dark: Int, lit: Float, thr: Float): Int {
        val on = clamp01((lit - thr) * 4f)
        return if (on <= 0f) dark else lerpColor(dark, WINDOW_LIT, on)
    }

    private fun drawHouses(c: SceneContext, row: Int, haze: Float) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit
        val dark = pal.shade(WINDOW_DARK, haze)
        for (i in 0 until houseCount) {
            if (hRow[i] != row) continue
            val x = hX[i]; val b = hBase[i]; val w = hW[i]; val h = hH[i]
            fill.color = pal.shade(HOUSE_COLORS[hColor[i]], haze)
            canvas.drawRect(x, b - h, x + w, b, fill)
            val ww = w * 0.2f
            val wy = b - h * 0.72f
            fill.color = windowColor(dark, lit, hThr1[i])
            canvas.drawRect(x + w * 0.18f, wy, x + w * 0.18f + ww, wy + h * 0.26f, fill)
            fill.color = windowColor(dark, lit, hThr2[i])
            canvas.drawRect(x + w * 0.62f, wy, x + w * 0.62f + ww, wy + h * 0.26f, fill)
        }
        val roofs = if (row == 0) roofsA else roofsB
        fill.color = pal.shade(HOUSE_ROOF, haze)
        canvas.drawPath(roofs, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.55f)
            canvas.drawPath(roofs, fill)
        }
    }

    private fun drawTrees(c: SceneContext, layer: Int) {
        val canvas = c.canvas
        val pal = c.pal
        for (i in 0 until treeCount) {
            if (tLayer[i] != layer) continue
            c.beginSway(tX[i], tBase[i], tH[i], tX[i] * 0.013f + i * 0.7f,
                c.sway * (if (tCypress[i]) 0.6f else 1f), c.lean)
            c.fill.color = pal.shade(TRUNK, 0.04f)
            canvas.drawPath(trunk, c.fill)
            c.fill.color = pal.shade(if (tCypress[i]) CYPRESS else PLANE, 0.04f)
            canvas.drawPath(if (tCypress[i]) cypress else roundTree, c.fill)
            if (c.frost > 0f) {
                c.fill.color = withAlpha(c.frostColor, c.frost * 0.3f)
                canvas.drawPath(if (tCypress[i]) cypress else roundTree, c.fill)
            }
            canvas.restore()
        }
    }

    private companion object {
        const val LIGHTS = 70
        const val HANGERS = 30
        const val BRIDGE_LIGHTS = 26
        const val GULLS = 5
        const val MAX_HOUSES = 60
        const val MAX_FRONT_WIN = 40
        const val MAX_TREES = 12

        val ASIA_HILL = 0xFF6F8A86.toInt()
        val ASIA_BLD = 0xFFB2AFA6.toInt()
        val CAMLICA = 0xFFC0C4CC.toInt()
        val BRIDGE = 0xFF8C95A2.toInt()
        val KIZ_STONE = 0xFFE3D7C3.toInt()
        val ROCK = 0xFF5D5A55.toInt()
        val LEAD = 0xFF7E8894.toInt()
        val LEAD_LIT = 0xFFB8BEC6.toInt()
        val FERRY_DARK = 0xFF2E3640.toInt()
        val FERRY_WHITE = 0xFFF1F1EC.toInt()
        val FERRY_CHIMNEY = 0xFFE8D9B0.toInt()
        val WAKE = 0xFFFFFFFF.toInt()
        val LAND = 0xFF7D8A63.toInt()
        val MOSQUE_STONE = 0xFFD9CFC0.toInt()
        val GALATA_STONE = 0xFFBFAF98.toInt()
        val GALATA_ROOF = 0xFF5E6670.toInt()
        val HOUSE_ROOF = 0xFFA0523F.toInt()
        val FRONT_ROOF = 0xFF5E4038.toInt()
        val CYPRESS = 0xFF2D4A36.toInt()
        val PLANE = 0xFF4F7240.toInt()
        val TRUNK = 0xFF5C4232.toInt()
        val GULL = 0xFF4A4F57.toInt()
        val WINDOW_DARK = 0xFF3A4450.toInt()
        val WINDOW_LIT = 0xFFFFCF7A.toInt()
        val FLOOD = 0xFFF0D2A0.toInt()
        val CITY_LIGHT = 0xFFFFD58A.toInt()
        val BRIDGE_LIGHT_A = 0xFF8FB0FF.toInt()
        val BRIDGE_LIGHT_B = 0xFFC79BFF.toInt()
        val AVIATION = 0xFFFF4A3A.toInt()
        val HOUSE_COLORS = intArrayOf(
            0xFFD9A57A.toInt(), 0xFFC8D0B8.toInt(), 0xFFE3C88E.toInt(),
            0xFFB8C6D4.toInt(), 0xFFD69A8C.toInt(), 0xFFE8DCC8.toInt()
        )
    }
}

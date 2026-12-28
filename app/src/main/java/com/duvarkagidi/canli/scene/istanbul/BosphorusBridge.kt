package com.duvarkagidi.canli.scene.istanbul

import android.graphics.Path
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.Scenery
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import java.util.Random
import kotlin.math.sin

/**
 * 15 Temmuz Şehitler Köprüsü, yandan görünüş.
 *
 *  - İki eş yükseklikte kule, iki ayrı kıyıda; ayakları kıyıya basar.
 *  - Tabliye ekranı bir kenardan diğerine kesintisiz geçer, kalınlığı vardır,
 *    ortası hafifçe yukarı kavislidir ve kulelerin alt üçte birindedir.
 *  - Ana halat kule tepelerinden parabol çizer, ortada tabliyenin hemen üstüne iner;
 *    hiçbir noktada tabliyenin altına inmez. Kulelerin dışında kıyıdaki ankraj bloklarına bağlanır.
 *  - Halattan tabliyeye eşit aralıklı ince dikey askılar.
 *  - Gece tabliyede araç ışıkları, halatlarda renk değiştiren ışıklar.
 *
 * Dikey ve yatay ekranın koordinatları ayrı hesaplanır (layoutPortrait / layoutLandscape).
 */
class BosphorusBridge {
    // Dışarıya açık düzen bilgisi (kıyılar bunlara göre kurulur)
    var leftX = 0f; private set
    var rightX = 0f; private set
    /** Kule ayaklarının bastığı y (kıyı seviyesi) */
    var footY = 0f; private set
    /** Kule tepesi */
    var topY = 0f; private set
    /** Kenardaki ankraj bloklarının genişliği */
    var anchorW = 0f; private set

    private var width = 1f
    private var height = 1f
    private var md = 1f
    private var towerWBottom = 0f
    private var towerWTop = 0f
    private var deckEndY = 0f     // tabliyenin ekran kenarlarındaki üst kenarı
    private var deckRise = 0f     // ortadaki kavis yüksekliği
    private var deckThick = 0f
    private var hangerCount = 0
    private var cableW = 0f
    private var carCount = 0
    private var x0 = 0f
    private var x1 = 0f

    private val towers = Path()
    private val towerHighlight = Path()
    private val deckBody = Path()
    private val deckTopStrip = Path()
    private val deckEdge = Path()
    private val mainCable = Path()
    private val sideCables = Path()
    private val anchors = Path()
    private val hangers = FloatArray(MAX_HANGERS * 4)
    private var hangerLines = 0

    private var lightCount = 0
    private val lightX = FloatArray(MAX_LIGHTS)
    private val lightY = FloatArray(MAX_LIGHTS)
    private val lightK = FloatArray(MAX_LIGHTS)   // 0 = uzak uç, 1 = orta (boyut için)

    private val carX = FloatArray(MAX_CARS)
    private val carDir = FloatArray(MAX_CARS)
    private val carSpeed = FloatArray(MAX_CARS)
    private val carColor = IntArray(MAX_CARS)

    fun build(sc: Scenery) {
        width = sc.width; height = sc.height; md = sc.minDim
        x0 = -0.02f * width
        x1 = 1.02f * width
        if (sc.portrait) layoutPortrait(sc) else layoutLandscape(sc)
        // Tabliye kule hizasında kule yüksekliğinin alt üçte birinde
        val towerH = footY - topY
        val deckAtTower = footY - towerH / 3f
        val uT = (leftX - x0) / (x1 - x0)
        deckEndY = deckAtTower + 4f * deckRise * uT * (1f - uT)
        buildTowers()
        buildDeck()
        buildCables()
        buildCars()
    }

    /** Dikey ekran: dar, kuleler kenarlara yakın, ana açıklık ekranın çoğunu kaplar. */
    private fun layoutPortrait(sc: Scenery) {
        val w = sc.width; val h = sc.height
        leftX = w * 0.15f
        rightX = w * 0.85f
        footY = sc.horizonY + h * 0.11f
        topY = footY - h * 0.29f
        deckRise = h * 0.010f
        deckThick = h * 0.011f
        towerWBottom = md * 0.026f
        towerWTop = md * 0.018f
        anchorW = w * 0.045f
        hangerCount = 26
        cableW = md * 0.0045f
        carCount = 12
    }

    /** Yatay ekran: geniş, kuleler içeride, daha uzun ana açıklık ve daha çok askı. */
    private fun layoutLandscape(sc: Scenery) {
        val w = sc.width; val h = sc.height
        leftX = w * 0.20f
        rightX = w * 0.80f
        footY = sc.horizonY + h * 0.10f
        topY = footY - h * 0.31f
        deckRise = h * 0.014f
        deckThick = h * 0.013f
        towerWBottom = md * 0.03f
        towerWTop = md * 0.021f
        anchorW = w * 0.03f
        hangerCount = 44
        cableW = md * 0.005f
        carCount = 20
    }

    /** Tabliyenin üst kenarı: kenarlarda deckEndY, ortada deckRise kadar yukarıda. */
    fun deckTop(x: Float): Float {
        val u = (x - x0) / (x1 - x0)
        return deckEndY - 4f * deckRise * u * (1f - u)
    }

    private fun buildTowers() {
        towers.reset(); towerHighlight.reset()
        for (tx in floatArrayOf(leftX, rightX)) {
            val wb = towerWBottom; val wt = towerWTop
            // Hafifçe incelen kule gövdesi
            towers.moveTo(tx - wb / 2, footY)
            towers.lineTo(tx - wt / 2, topY)
            towers.lineTo(tx + wt / 2, topY)
            towers.lineTo(tx + wb / 2, footY)
            towers.close()
            // Tepe başlığı (halat semeri) ve kıyıya basan kaide
            towers.addRect(tx - wt * 0.8f, topY - md * 0.008f, tx + wt * 0.8f, topY + md * 0.004f, Path.Direction.CW)
            towers.addRect(tx - wb * 0.85f, footY - height * 0.01f, tx + wb * 0.85f, footY + height * 0.004f, Path.Direction.CW)
            // Gövdeye hacim veren açık renkli şerit (sol yarı)
            towerHighlight.moveTo(tx - wb / 2, footY - height * 0.01f)
            towerHighlight.lineTo(tx - wt / 2, topY + md * 0.004f)
            towerHighlight.lineTo(tx - wt * 0.1f, topY + md * 0.004f)
            towerHighlight.lineTo(tx - wb * 0.1f, footY - height * 0.01f)
            towerHighlight.close()
        }
    }

    private fun buildDeck() {
        val cx = (x0 + x1) / 2
        val ctrl = deckEndY - 2f * deckRise   // quad kontrol noktası: ortada deckRise kadar kavis
        deckBody.reset(); deckTopStrip.reset(); deckEdge.reset()
        deckBody.moveTo(x0, deckEndY)
        deckBody.quadTo(cx, ctrl, x1, deckEndY)
        deckBody.lineTo(x1, deckEndY + deckThick)
        deckBody.quadTo(cx, ctrl + deckThick, x0, deckEndY + deckThick)
        deckBody.close()
        val strip = deckThick * 0.38f
        deckTopStrip.moveTo(x0, deckEndY)
        deckTopStrip.quadTo(cx, ctrl, x1, deckEndY)
        deckTopStrip.lineTo(x1, deckEndY + strip)
        deckTopStrip.quadTo(cx, ctrl + strip, x0, deckEndY + strip)
        deckTopStrip.close()
        // Korkuluk çizgisi: tabliyenin biraz üstünde
        val rail = md * 0.004f
        deckEdge.moveTo(x0, deckEndY - rail)
        deckEdge.quadTo(cx, ctrl - rail, x1, deckEndY - rail)
    }

    private fun buildCables() {
        val midX = (leftX + rightX) / 2
        // Ana halat: ortada tabliyenin hemen üstüne iner (parabol = simetrik quad)
        val yLow = deckTop(midX) - md * 0.006f
        val ctrlY = 2f * yLow - topY
        mainCable.reset()
        mainCable.moveTo(leftX, topY)
        mainCable.quadTo(midX, ctrlY, rightX, topY)

        // Yan halatlar: kule tepesinden kenardaki ankraj bloğunun üstüne
        val axL = anchorW * 0.5f
        val axR = width - anchorW * 0.5f
        val ayL = deckTop(axL) - md * 0.01f
        val ayR = deckTop(axR) - md * 0.01f
        sideCables.reset()
        sideCables.moveTo(leftX, topY)
        sideCables.quadTo((leftX + axL) / 2, (topY + ayL) / 2 + md * 0.004f, axL, ayL)
        sideCables.moveTo(rightX, topY)
        sideCables.quadTo((rightX + axR) / 2, (topY + ayR) / 2 + md * 0.004f, axR, ayR)

        // Ankraj blokları: kenarlarda, halatın bağlandığı yerden kıyıya
        anchors.reset()
        anchors.addRect(-2f, ayL - md * 0.008f, anchorW, footY, Path.Direction.CW)
        anchors.addRect(width - anchorW, ayR - md * 0.008f, width + 2f, footY, Path.Direction.CW)

        // Eşit aralıklı dikey askılar (halat her yerde tabliyenin üstünde kalır)
        hangerLines = 0
        val n = hangerCount.coerceAtMost(MAX_HANGERS)
        for (k in 0 until n) {
            val u = (k + 1f) / (n + 1f)
            val m = 1 - u
            val x = leftX + (rightX - leftX) * u
            val cy = m * m * topY + 2 * m * u * ctrlY + u * u * topY
            val dy = deckTop(x)
            if (dy - cy < md * 0.002f) continue
            val i = hangerLines * 4
            hangers[i] = x; hangers[i + 1] = cy; hangers[i + 2] = x; hangers[i + 3] = dy
            hangerLines++
        }

        // Halat ışıkları: ana açıklıkta ve yan halatlarda
        lightCount = 0
        val mainN = if (hangerCount > 30) 36 else 26
        for (k in 0 until mainN) {
            val u = (k + 0.5f) / mainN
            val m = 1 - u
            addLight(leftX + (rightX - leftX) * u, m * m * topY + 2 * m * u * ctrlY + u * u * topY, u)
        }
        for (side in 0..1) {
            val tx = if (side == 0) leftX else rightX
            val ax = if (side == 0) axL else axR
            val ay = if (side == 0) ayL else ayR
            val cxs = (tx + ax) / 2
            val cys = (topY + ay) / 2 + md * 0.004f
            for (k in 1..6) {
                val u = k / 7f
                val m = 1 - u
                addLight(m * m * tx + 2 * m * u * cxs + u * u * ax, m * m * topY + 2 * m * u * cys + u * u * ay, 0f)
            }
        }
    }

    private fun addLight(x: Float, y: Float, k: Float) {
        if (lightCount >= MAX_LIGHTS) return
        lightX[lightCount] = x; lightY[lightCount] = y; lightK[lightCount] = k
        lightCount++
    }

    private fun buildCars() {
        val rnd = Random(715L)
        for (i in 0 until carCount) {
            carX[i] = x0 + rnd.nextFloat() * (x1 - x0)
            carDir[i] = if (i % 2 == 0) 1f else -1f
            carSpeed[i] = md * (0.05f + rnd.nextFloat() * 0.04f)
            carColor[i] = CAR_COLORS[rnd.nextInt(CAR_COLORS.size)]
        }
    }

    fun update(c: SceneContext) {
        for (i in 0 until carCount) {
            carX[i] += carDir[i] * carSpeed[i] * c.dt
            if (carX[i] > x1) carX[i] = x0 else if (carX[i] < x0) carX[i] = x1
        }
    }

    fun draw(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val lit = c.nightLit
        val haze = 0.14f

        val steel = lerpColor(pal.shade(TOWER, haze), TOWER_NIGHT, lit * 0.35f)
        val cableCol = lerpColor(pal.shade(CABLE, haze), CABLE_NIGHT, lit * 0.3f)

        // Askılar (tabliyenin arkasında biter)
        c.stroke.color = withAlpha(cableCol, 0.9f)
        c.stroke.strokeWidth = (md * 0.0011f).coerceAtLeast(1f)
        canvas.drawLines(hangers, 0, hangerLines * 4, c.stroke)

        // Kuleler
        c.fill.color = steel
        canvas.drawPath(towers, c.fill)
        c.fill.color = lerpColor(pal.shade(TOWER_HI, haze), TOWER_NIGHT, lit * 0.35f)
        canvas.drawPath(towerHighlight, c.fill)

        // Ana halat; yan halatlar (kule → ankraj) uzaktan gri çizgi görüntüsü verdiği için çizilmez
        c.stroke.color = cableCol
        c.stroke.strokeWidth = cableW.coerceAtLeast(1.5f)
        canvas.drawPath(mainCable, c.stroke)

        // Ankraj blokları ve tabliye
        c.fill.color = pal.shade(ANCHOR, haze)
        canvas.drawPath(anchors, c.fill)
        c.fill.color = pal.shade(DECK, haze)
        canvas.drawPath(deckBody, c.fill)
        c.fill.color = pal.shade(DECK_TOP, haze)
        canvas.drawPath(deckTopStrip, c.fill)
        c.stroke.color = cableCol
        c.stroke.strokeWidth = (md * 0.0012f).coerceAtLeast(1f)
        canvas.drawPath(deckEdge, c.stroke)

        drawCars(c)

        // Gece: halatlarda renk değiştiren ışıklar, kule tepelerinde kırmızı ikaz
        if (lit > 0.02f) {
            for (k in 0 until lightCount) {
                val r = md * (0.0022f + 0.0012f * lightK[k])
                val wave = 0.5f + 0.5f * sin(c.t * 0.6f - k * 0.22f)
                val col = if (wave < 0.5f) lerpColor(LED_A, LED_B, wave * 2f) else lerpColor(LED_B, LED_C, (wave - 0.5f) * 2f)
                c.fill.color = withAlpha(col, 0.2f * lit)
                canvas.drawCircle(lightX[k], lightY[k], r * 3f, c.fill)
                c.fill.color = withAlpha(col, lit)
                canvas.drawCircle(lightX[k], lightY[k], r, c.fill)
            }
            val blink = if (sin(c.t * 2.4f) > 0.55f) 1f else 0.2f
            c.fill.color = withAlpha(AVIATION, lit * blink)
            canvas.drawCircle(leftX, topY - md * 0.011f, md * 0.0035f, c.fill)
            canvas.drawCircle(rightX, topY - md * 0.011f, md * 0.0035f, c.fill)
        }
    }

    /** Araçlar: gündüz küçük renkli gövdeler, gece ön (beyaz) ve arka (kırmızı) lambalar. */
    private fun drawCars(c: SceneContext) {
        val canvas = c.canvas
        val lit = c.nightLit
        val cl = md * 0.013f
        val ch = deckThick * 0.5f
        for (i in 0 until carCount) {
            val x = carX[i]
            val dt = deckTop(x)
            // Karşı yöndeki şerit biraz daha arkada (daha yukarıda ve soluk)
            val far = carDir[i] < 0f
            val y = if (far) dt - md * 0.0015f else dt
            c.fill.color = withAlpha(c.pal.shade(carColor[i], 0.14f), (if (far) 0.75f else 1f) * (1f - lit * 0.6f))
            canvas.drawRect(x - cl / 2, y - ch, x + cl / 2, y, c.fill)
            if (lit > 0.02f) {
                val front = x + carDir[i] * cl / 2
                val back = x - carDir[i] * cl / 2
                val r = md * 0.0022f
                c.fill.color = withAlpha(HEADLIGHT, lit)
                canvas.drawCircle(front, y - ch * 0.4f, r, c.fill)
                c.fill.color = withAlpha(HEADLIGHT, lit * 0.18f)
                canvas.drawCircle(front, y - ch * 0.4f, r * 3.5f, c.fill)
                c.fill.color = withAlpha(TAILLIGHT, lit * 0.9f)
                canvas.drawCircle(back, y - ch * 0.4f, r * 0.8f, c.fill)
            }
        }
    }

    /** Sudaki yansıma: kıyı seviyesine göre ters, soluk. Renderer bunu yalnızca suya kırpar. */
    fun drawReflection(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        canvas.save()
        canvas.scale(1f, -1f, 0f, footY)
        val col = withAlpha(pal.shade(TOWER, 0.2f), 0.18f)
        c.fill.color = col
        canvas.drawPath(towers, c.fill)
        canvas.drawPath(deckBody, c.fill)
        c.stroke.color = col
        c.stroke.strokeWidth = cableW.coerceAtLeast(1.5f)
        canvas.drawPath(mainCable, c.stroke)
        canvas.restore()
    }

    private companion object {
        const val MAX_HANGERS = 48
        const val MAX_LIGHTS = 56
        const val MAX_CARS = 24

        val TOWER = 0xFFC4CAD3.toInt()
        val TOWER_HI = 0xFFDDE2E8.toInt()
        val TOWER_NIGHT = 0xFFB4BED8.toInt()
        val CABLE = 0xFF8D95A1.toInt()
        val CABLE_NIGHT = 0xFF8C96C0.toInt()
        val DECK = 0xFF6F7682.toInt()
        val DECK_TOP = 0xFF9AA1AB.toInt()
        val ANCHOR = 0xFFA9A39A.toInt()
        val LED_A = 0xFF7FA8FF.toInt()
        val LED_B = 0xFFC48CFF.toInt()
        val LED_C = 0xFFFF8FC8.toInt()
        val AVIATION = 0xFFFF4A3A.toInt()
        val HEADLIGHT = 0xFFFFF4D6.toInt()
        val TAILLIGHT = 0xFFFF3B30.toInt()
        val CAR_COLORS = intArrayOf(
            0xFFE8E8E8.toInt(), 0xFF2E3440.toInt(), 0xFFB23A3A.toInt(),
            0xFF3A6EA5.toInt(), 0xFFE0C040.toInt(), 0xFF8A8F96.toInt()
        )
    }
}

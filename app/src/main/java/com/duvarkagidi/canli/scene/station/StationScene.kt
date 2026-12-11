package com.duvarkagidi.canli.scene.station

import android.graphics.Paint
import android.graphics.Path
import com.duvarkagidi.canli.scene.Glow
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.Scenery
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.smooth
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import kotlin.math.sin

/**
 * Eski bir tren istasyonu, raylar arasından tek kaçış noktalı perspektifle:
 * solda lombozlu eski elektrikli lokomotif, sağda tabelalı peron sundurması,
 * uzakta yolcu treni, ışık direkleri ve kataner telleri. Ortadaki hattan bir
 * lokomotif farlarıyla gelir, perona yanaşır, bekler ve geri uzaklaşır.
 * Gece lambalar ve ışık konileri yanar; karda zemin beyazlar.
 *
 * Dünya koordinatları metre: X sağa, Y yukarı, Z ileri. Kamera X=0, Y=CAM_H.
 */
class StationScene : Scenery() {
    override val hasWater = false

    private var vx = 0f
    private var vy = 0f
    private var f = 1f

    private fun px(x: Float, z: Float) = vx + x * f / z
    private fun py(y: Float, z: Float) = vy + (CAM_H - y) * f / z

    // Statik katmanlar
    private val ground = Path()
    private val platformTop = Path()
    private val platformEdge = Path()
    private val safetyLine = Path()
    private val sleepers = Path()
    private val rails = Path()
    private val railShine = Path()
    private val farCanopy = Path()
    private val farTrain = Path()
    private val farTrainBand = Path()
    private val farTrainWindows = Path()
    private val masts = Path()
    private val lampHeads = Path()
    private val cones = Path()
    private val pools = Path()
    private val wires = FloatArray(MAX_LINES * 4)
    private var wireCount = 0
    private val canopyRoof = Path()
    private val canopyFascia = Path()
    private val canopyColumns = Path()
    private val canopyLampX = FloatArray(MAX_LAMPS)
    private val canopyLampY = FloatArray(MAX_LAMPS)
    private val canopyLampR = FloatArray(MAX_LAMPS)
    private var canopyLamps = 0
    private val signBoard = Path()
    private val signFace = Path()
    private var signX = 0f
    private var signY = 0f
    private val signPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; isFakeBoldText = true }
    private val board = Path()
    private val boardText = Path()
    private val people = Path()

    // Park etmiş lokomotif (yakın, solda)
    private val locoBody = Path()
    private val locoStripe = Path()
    private val locoUnder = Path()
    private val locoWheels = Path()
    private val locoRoof = Path()
    private val portholeRims = Path()
    private val portholes = Path()
    private val pantograph = FloatArray(16)
    private val nearMast = Path()
    private val nearMastLines = FloatArray(MAX_LINES * 4)
    private var nearMastCount = 0

    // Gelen lokomotif: birim ön yüz (metre, taban y=0, yukarı negatif)
    private val tFace = Path()
    private val tStripe = Path()
    private val tWindows = Path()
    private val tBuffers = Path()
    private val tPanto = FloatArray(16)
    private val beam = Path()
    private val warmGlow = Glow(WARM)
    private val headGlow = Glow(HEADLIGHT)
    private val tailGlow = Glow(TAILLIGHT)
    private val coldGlow = Glow(LAMP_COLD)
    private val mastLampX = FloatArray(8)
    private val mastLampY = FloatArray(8)
    private val mastLampR = FloatArray(8)
    private var mastLamps = 0
    private var trainZ = 400f
    private var cycle = 0f
    private var approaching = true

    private fun hy(v: Float) = height * v * (if (portrait) 1f else 0.9f)

    override fun buildScene() {
        val w = width; val h = height
        vx = w * (if (portrait) 0.56f else 0.58f)
        vy = h * (if (portrait) 0.50f else 0.48f)
        f = if (portrait) w * 0.62f else w * 0.40f
        horizonY = vy
        waterBottom = h * 0.9f
        skyTopY = h * (if (portrait) 0.11f else 0.13f)
        sunBaseY = vy - hy(0.03f)
        mountainTopY = vy - hy(0.24f)
        buildGround()
        buildFar()
        buildMastsAndWires()
        buildCanopy()
        buildLoco()
        buildTrainShape()
        cycle = 70f   // ilk açılışta tren peronda dursun
    }

    private fun quadV(p: Path, x: Float, y0: Float, y1: Float, z0: Float, z1: Float) {
        p.moveTo(px(x, z0), py(y0, z0)); p.lineTo(px(x, z0), py(y1, z0))
        p.lineTo(px(x, z1), py(y1, z1)); p.lineTo(px(x, z1), py(y0, z1)); p.close()
    }

    private fun quadH(p: Path, y: Float, x0: Float, x1: Float, z0: Float, z1: Float) {
        p.moveTo(px(x0, z0), py(y, z0)); p.lineTo(px(x1, z0), py(y, z0))
        p.lineTo(px(x1, z1), py(y, z1)); p.lineTo(px(x0, z1), py(y, z1)); p.close()
    }

    private fun rectZ(p: Path, x0: Float, x1: Float, y0: Float, y1: Float, z: Float) {
        p.addRect(px(x0, z), py(y1, z), px(x1, z), py(y0, z), Path.Direction.CW)
    }

    private fun addLine(arr: FloatArray, count: Int, x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float): Int {
        if (count >= MAX_LINES) return count
        val i = count * 4
        arr[i] = px(x0, z0); arr[i + 1] = py(y0, z0); arr[i + 2] = px(x1, z1); arr[i + 3] = py(y1, z1)
        return count + 1
    }

    private fun buildGround() {
        ground.reset(); platformTop.reset(); platformEdge.reset(); safetyLine.reset()
        sleepers.reset(); rails.reset(); railShine.reset()
        ground.addRect(-2f, vy - 1f, width + 2f, height + 2f, Path.Direction.CW)
        // Sağ peron
        quadH(platformTop, PLAT_Y, PLAT_X0, 14f, NEAR, FAR)
        quadV(platformEdge, PLAT_X0, 0f, PLAT_Y, NEAR, FAR)
        quadH(safetyLine, PLAT_Y + 0.005f, PLAT_X0 + 0.35f, PLAT_X0 + 0.5f, NEAR, FAR)
        // Sol uzak peron
        quadH(platformTop, PLAT_Y, -16f, -7.4f, 24f, FAR)
        quadV(platformEdge, -7.4f, 0f, PLAT_Y, 24f, FAR)
        // Traversler ve raylar
        for (tx in floatArrayOf(TRACK_A, TRACK_B, -12f)) {
            var z = NEAR
            while (z < 90f) {
                quadH(sleepers, 0.02f, tx - 1.3f, tx + 1.3f, z, z + 0.26f)
                z += 0.65f + z * 0.004f
            }
            for (s in floatArrayOf(-GAUGE / 2, GAUGE / 2)) {
                quadH(rails, 0.16f, tx + s - 0.04f, tx + s + 0.04f, NEAR, FAR)
                quadV(rails, tx + s - 0.04f, 0f, 0.16f, NEAR, FAR)
                quadH(railShine, 0.165f, tx + s - 0.02f, tx + s + 0.02f, NEAR, FAR)
            }
        }
    }

    private fun buildFar() {
        farCanopy.reset(); farTrain.reset(); farTrainBand.reset(); farTrainWindows.reset()
        // Sol uzak sundurma: alttan görünen çatı, alın bandı, sütunlar
        quadH(farCanopy, 4.4f, -15f, -8.2f, 30f, FAR)
        quadV(farCanopy, -8.2f, 4.4f, 4.9f, 30f, FAR)
        var z = 34f
        while (z < 150f) { quadV(farCanopy, -11f, PLAT_Y, 4.4f, z, z + 0.35f); z += 11f }
        // Peronda bekleyen yolcu treni (sağ yan yüzü görünür)
        quadV(farTrain, -6.1f, 0.5f, 4.0f, 36f, 170f)
        quadV(farTrainBand, -6.09f, 2.0f, 2.25f, 36f, 170f)
        z = 37f
        while (z < 165f) {
            quadV(farTrainWindows, -6.08f, 2.4f, 3.25f, z, z + 1.1f)
            z += 1.8f
        }
    }

    private fun buildMastsAndWires() {
        masts.reset(); lampHeads.reset(); cones.reset(); pools.reset()
        wireCount = 0
        mastLamps = 0
        val mastSpots = floatArrayOf(-6.6f, 28f, -6.6f, 62f, -6.6f, 110f, 3.0f, 40f, 3.0f, 85f, 12f, 30f, 12f, 70f)
        var i = 0
        while (i < mastSpots.size) {
            val mx = mastSpots[i]; val mz = mastSpots[i + 1]
            val top = 15f
            quadV(masts, mx, 0f, top, mz, mz + 0.4f)
            rectZ(masts, mx - 0.25f, mx + 0.25f, top - 0.2f, top + 0.15f, mz)
            rectZ(lampHeads, mx - 0.35f, mx + 0.35f, top - 0.5f, top - 0.2f, mz)
            if (mastLamps < mastLampX.size) {
                mastLampX[mastLamps] = px(mx, mz); mastLampY[mastLamps] = py(top - 0.4f, mz); mastLampR[mastLamps] = 2.2f * f / mz
                mastLamps++
            }
            // Işık konisi ve zemindeki ışık havuzu
            cones.moveTo(px(mx - 0.3f, mz), py(top - 0.5f, mz))
            cones.lineTo(px(mx + 0.3f, mz), py(top - 0.5f, mz))
            cones.lineTo(px(mx + 5f, mz - 3f), py(0f, mz - 3f))
            cones.lineTo(px(mx - 5f, mz - 3f), py(0f, mz - 3f))
            cones.close()
            pools.addOval(px(mx - 6f, mz - 3f), py(0f, mz - 8f), px(mx + 6f, mz - 3f), py(0f, mz + 2f), Path.Direction.CW)
            // Kataner direği: yatay kol hatların üstüne
            if (mx < 5f) {
                wireCount = addLine(wires, wireCount, mx, 7f, mz, if (mx < 0f) TRACK_B + 1f else TRACK_A - 1f, 7f, mz)
            }
            i += 2
        }
        // Portal köprüsü
        quadV(masts, -8f, 0f, 8f, 48f, 48.5f)
        quadV(masts, 6.5f, 0f, 8f, 48f, 48.5f)
        rectZ(masts, -8f, 6.5f, 7.6f, 8.1f, 48f)
        // Kataner telleri: her hattın üstünde iki tel
        for (tx in floatArrayOf(TRACK_A, TRACK_B, -12f)) {
            wireCount = addLine(wires, wireCount, tx, 5.6f, 1.2f, tx, 5.6f, FAR)
            wireCount = addLine(wires, wireCount, tx, 6.6f, 1.2f, tx, 6.6f, FAR)
        }
        // Gergi askıları (üst telden alta)
        var z = 6f
        while (z < 120f) {
            for (tx in floatArrayOf(TRACK_A, TRACK_B)) wireCount = addLine(wires, wireCount, tx, 5.6f, z, tx, 6.6f, z)
            z += 6f + z * 0.05f
        }
        // Ufka uzanan sinyal/elektrik hatları
        wireCount = addLine(wires, wireCount, -9f, 12f, 3f, -9f, 12f, FAR)
        wireCount = addLine(wires, wireCount, 11f, 11f, 3f, 11f, 11f, FAR)
    }

    private fun buildCanopy() {
        canopyRoof.reset(); canopyFascia.reset(); canopyColumns.reset()
        signBoard.reset(); signFace.reset(); board.reset(); boardText.reset(); people.reset()
        quadH(canopyRoof, ROOF_Y, CAN_X0, 15f, 5f, 150f)
        quadV(canopyFascia, CAN_X0, ROOF_Y, ROOF_Y + 0.55f, 5f, 150f)
        canopyLamps = 0
        var z = 8f
        while (z < 140f) {
            quadV(canopyColumns, COL_X, PLAT_Y, ROOF_Y, z, z + 0.3f)
            rectZ(canopyColumns, COL_X - 0.9f, COL_X + 0.9f, ROOF_Y - 0.35f, ROOF_Y, z)
            z += 9f + z * 0.03f
        }
        z = 7f
        while (z < 140f && canopyLamps < MAX_LAMPS) {
            canopyLampX[canopyLamps] = px(CAN_X0 + 0.8f, z)
            canopyLampY[canopyLamps] = py(ROOF_Y - 0.15f, z)
            canopyLampR[canopyLamps] = 0.12f * f / z
            canopyLamps++
            z += 5f + z * 0.06f
        }
        // İstasyon tabelası
        val sz = 13f
        rectZ(signBoard, CAN_X0 + 0.2f, CAN_X0 + 4.8f, ROOF_Y - 0.95f, ROOF_Y - 0.25f, sz)
        rectZ(signFace, CAN_X0 + 0.3f, CAN_X0 + 4.7f, ROOF_Y - 0.88f, ROOF_Y - 0.32f, sz)
        // Askı çubukları
        rectZ(signBoard, CAN_X0 + 0.8f, CAN_X0 + 0.86f, ROOF_Y - 0.25f, ROOF_Y, sz)
        rectZ(signBoard, CAN_X0 + 4.14f, CAN_X0 + 4.2f, ROOF_Y - 0.25f, ROOF_Y, sz)
        signX = px(CAN_X0 + 2.5f, sz)
        signY = py(ROOF_Y - 0.75f, sz)
        signPaint.textSize = 0.36f * f / sz
        // Kalkış panosu
        val bz = 30f
        rectZ(board, CAN_X0 + 0.5f, CAN_X0 + 2.3f, ROOF_Y - 1.2f, ROOF_Y - 0.4f, bz)
        for (r in 0 until 3) rectZ(boardText, CAN_X0 + 0.62f, CAN_X0 + 1.6f + r * 0.2f, ROOF_Y - 0.62f - r * 0.2f, ROOF_Y - 0.52f - r * 0.2f, bz)
        // Yolcular
        for (pp in floatArrayOf(5.2f, 18f, 7.6f, 26f, 5.8f, 40f, 9f, 55f, -9.5f, 45f, -8.8f, 52f, -10.2f, 70f).toList().chunked(2)) {
            addPerson(pp[0], pp[1])
        }
    }

    private fun addPerson(x: Float, z: Float) {
        val s = f / z
        val bx = px(x, z); val by = py(PLAT_Y, z)
        people.addRect(bx - 0.22f * s, by - 1.45f * s, bx + 0.22f * s, by - 0.75f * s, Path.Direction.CW)
        people.addRect(bx - 0.17f * s, by - 0.78f * s, bx + 0.17f * s, by, Path.Direction.CW)
        people.addCircle(bx, by - 1.6f * s, 0.14f * s, Path.Direction.CW)
    }

    private fun buildLoco() {
        locoBody.reset(); locoStripe.reset(); locoUnder.reset(); locoWheels.reset(); locoRoof.reset()
        portholeRims.reset(); portholes.reset(); nearMast.reset()
        val sx = TRACK_A + 1.45f   // yan yüz düzlemi
        val z0 = 2.6f; val z1 = 22f
        quadV(locoBody, sx, 1.1f, 4.2f, z0, z1)
        // Burun: uç yüz (uzak uçta, hafif içe)
        locoBody.moveTo(px(sx, z1), py(1.1f, z1)); locoBody.lineTo(px(sx, z1), py(4.2f, z1))
        locoBody.lineTo(px(sx - 0.5f, z1 + 0.6f), py(4.0f, z1 + 0.6f)); locoBody.lineTo(px(sx - 0.5f, z1 + 0.6f), py(1.1f, z1 + 0.6f)); locoBody.close()
        quadV(locoRoof, sx - 0.2f, 4.2f, 4.45f, z0, z1)
        quadV(locoStripe, sx + 0.01f, 2.05f, 2.2f, z0, z1)
        quadV(locoStripe, sx + 0.01f, 2.35f, 2.42f, z0, z1)
        quadV(locoUnder, sx - 0.2f, 0.25f, 1.1f, z0, z1)
        for (wz in floatArrayOf(4.5f, 6.4f, 15.5f, 17.4f)) {
            val r = 0.5f
            locoWheels.addOval(px(sx - 0.1f, wz - r), py(0.15f + 2 * r, wz), px(sx - 0.1f, wz + r), py(0.15f, wz), Path.Direction.CW)
        }
        for (pz in floatArrayOf(4.2f, 7.0f, 9.8f, 12.6f)) {
            val r = 0.62f
            portholeRims.addOval(px(sx, pz - r), py(3.2f + r, pz), px(sx, pz + r), py(3.2f - r, pz), Path.Direction.CW)
            val ri = 0.5f
            portholes.addOval(px(sx, pz - ri), py(3.2f + ri, pz), px(sx, pz + ri), py(3.2f - ri, pz), Path.Direction.CW)
        }
        // Pantograf: çatıdan tele
        val pz = 15f
        val pts = floatArrayOf(sx - 1.2f, 4.45f, pz, sx - 1.2f, 5.0f, pz + 1.4f,
            sx - 1.2f, 5.0f, pz + 1.4f, sx - 1.2f, 5.6f, pz,
            sx - 1.2f, 4.45f, pz + 2.6f, sx - 1.2f, 5.0f, pz + 1.4f,
            sx - 1.6f, 5.6f, pz, sx - 0.8f, 5.6f, pz)
        for (k in 0 until 4) {
            val j = k * 6
            pantograph[k * 4] = px(pts[j], pts[j + 2]); pantograph[k * 4 + 1] = py(pts[j + 1], pts[j + 2])
            pantograph[k * 4 + 2] = px(pts[j + 3], pts[j + 5]); pantograph[k * 4 + 3] = py(pts[j + 4], pts[j + 5])
        }
        // Sağ önde kafes direk
        val mx = 7.5f; val mz = 4.2f
        quadV(nearMast, mx, 0f, 16f, mz, mz + 0.12f)
        quadV(nearMast, mx + 0.8f, 0f, 16f, mz, mz + 0.12f)
        nearMastCount = 0
        var y = 0f
        while (y < 16f) {
            nearMastCount = addLine(nearMastLines, nearMastCount, mx, y, mz, mx + 0.8f, y + 0.8f, mz)
            nearMastCount = addLine(nearMastLines, nearMastCount, mx + 0.8f, y, mz, mx, y + 0.8f, mz)
            y += 0.8f
        }
    }

    /** Gelen lokomotifin ön yüzü, metre cinsinden; x merkezde 0, y yukarı negatif. */
    private fun buildTrainShape() {
        tFace.reset(); tStripe.reset(); tWindows.reset(); tBuffers.reset()
        tFace.moveTo(-1.5f, -0.5f); tFace.lineTo(-1.5f, -3.6f)
        tFace.quadTo(-1.45f, -4.2f, -0.9f, -4.25f); tFace.lineTo(0.9f, -4.25f)
        tFace.quadTo(1.45f, -4.2f, 1.5f, -3.6f); tFace.lineTo(1.5f, -0.5f); tFace.close()
        tFace.addRect(-1.3f, -0.5f, 1.3f, -0.15f, Path.Direction.CW)
        tStripe.addRect(-1.5f, -2.05f, 1.5f, -1.85f, Path.Direction.CW)
        tWindows.addRect(-1.25f, -3.5f, -0.1f, -2.6f, Path.Direction.CW)
        tWindows.addRect(0.1f, -3.5f, 1.25f, -2.6f, Path.Direction.CW)
        tBuffers.addRect(-1.25f, -1.25f, -0.85f, -0.95f, Path.Direction.CW)
        tBuffers.addRect(0.85f, -1.25f, 1.25f, -0.95f, Path.Direction.CW)
        val p = floatArrayOf(-0.8f, -4.25f, 0f, -4.9f, 0f, -4.9f, 0.8f, -4.25f,
            0f, -4.9f, -0.6f, -5.4f, -0.9f, -5.4f, 0.9f, -5.4f)
        for (k in p.indices) tPanto[k] = p[k]
    }

    override fun update(c: SceneContext) {
        cycle = (cycle + c.dt) % CYCLE
        when {
            cycle < 40f -> { val u = cycle / 40f; trainZ = STOP_Z + (START_Z - STOP_Z) * (1f - u) * (1f - u); approaching = true }
            cycle < 75f -> { trainZ = STOP_Z; approaching = true }
            cycle < 115f -> { val u = (cycle - 75f) / 40f; trainZ = STOP_Z + (START_Z - STOP_Z) * u * u; approaching = false }
            else -> trainZ = START_Z + 100f
        }
    }

    override fun drawBack(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit
        val snow = c.frost

        fill.color = lerpColor(pal.shade(BALLAST, 0.1f), c.frostColor, snow * 0.8f); canvas.drawPath(ground, fill)
        fill.color = withAlpha(pal.shade(LAMP_COLD, 0.05f), 0.13f * lit); canvas.drawPath(pools, fill)
        fill.color = withAlpha(pal.shade(SLEEPER, 0.1f), 1f - snow * 0.75f); canvas.drawPath(sleepers, fill)
        fill.color = lerpColor(pal.shade(PLATFORM, 0.1f), c.frostColor, snow * 0.85f); canvas.drawPath(platformTop, fill)
        fill.color = pal.shade(PLATFORM_EDGE, 0.1f); canvas.drawPath(platformEdge, fill)
        fill.color = withAlpha(pal.shade(SAFETY, 0.1f), 1f - snow * 0.7f); canvas.drawPath(safetyLine, fill)
        fill.color = pal.shade(RAIL, 0.1f); canvas.drawPath(rails, fill)
        fill.color = lerpColor(pal.shade(RAIL_SHINE, 0.1f), LAMP_COLD, lit * 0.5f); canvas.drawPath(railShine, fill)

        // Uzak sundurma ve yolcu treni
        fill.color = pal.shade(TRAIN_FAR, 0.3f); canvas.drawPath(farTrain, fill)
        fill.color = pal.shade(CREAM, 0.3f); canvas.drawPath(farTrainBand, fill)
        fill.color = lerpColor(pal.shade(GLASS, 0.3f), WARM, lit); canvas.drawPath(farTrainWindows, fill)
        fill.color = pal.shade(CANOPY, 0.3f); canvas.drawPath(farCanopy, fill)
        c.fog(0)

        // Direkler, teller
        fill.color = pal.shade(STEEL, 0.2f); canvas.drawPath(masts, fill)
        c.stroke.color = withAlpha(pal.shade(WIRE, 0.2f), 0.85f)
        c.stroke.strokeWidth = (minDim * 0.0012f).coerceAtLeast(1f)
        canvas.drawLines(wires, 0, wireCount * 4, c.stroke)
        fill.color = lerpColor(pal.shade(STEEL, 0.2f), LAMP_COLD, lit); canvas.drawPath(lampHeads, fill)
        if (lit > 0.02f) {
            fill.color = withAlpha(LAMP_COLD, 0.07f * lit); canvas.drawPath(cones, fill)
            for (k in 0 until mastLamps) coldGlow.draw(c, mastLampX[k], mastLampY[k], mastLampR[k], lit)
        }

        // Sağ sundurma
        fill.color = pal.shade(CANOPY, 0.12f); canvas.drawPath(canopyRoof, fill)
        fill.color = pal.shade(CANOPY_DARK, 0.12f); canvas.drawPath(canopyFascia, fill)
        canvas.drawPath(canopyColumns, fill)
        fill.color = pal.shade(PERSON, 0.15f); canvas.drawPath(people, fill)
        fill.color = pal.shade(CANOPY_DARK, 0.12f); canvas.drawPath(board, fill)
        fill.color = lerpColor(pal.shade(0xFF7A3A30.toInt(), 0.12f), BOARD_RED, lit); canvas.drawPath(boardText, fill)
        fill.color = pal.shade(CANOPY_DARK, 0.1f); canvas.drawPath(signBoard, fill)
        fill.color = lerpColor(pal.shade(SIGN_DAY, 0.1f), SIGN_NIGHT, lit); canvas.drawPath(signFace, fill)
        signPaint.color = lerpColor(pal.shade(SIGN_TEXT, 0.1f), SIGN_TEXT_NIGHT, lit)
        canvas.drawText(STATION_NAME, signX, signY, signPaint)
        if (lit > 0.02f) {
            for (k in 0 until canopyLamps) {
                val r = canopyLampR[k]
                warmGlow.draw(c, canopyLampX[k], canopyLampY[k], r * 7f, lit * 0.8f)
                fill.color = withAlpha(WARM, lit); canvas.drawCircle(canopyLampX[k], canopyLampY[k], r, fill)
            }
        }
        drawTrain(c)
    }

    private fun drawTrain(c: SceneContext) {
        if (trainZ > START_Z) return
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit
        val z = trainZ
        val s = f / z
        val x = px(TRACK_B, z)
        val y = py(0f, z)
        val haze = 0.3f * smooth((z - 15f) / 150f)
        // Gece önündeki raylara düşen far ışığı
        if (approaching && lit > 0.02f && z > STOP_Z + 1f) {
            beam.reset()
            val z1 = (z - 30f).coerceAtLeast(2f)
            beam.moveTo(px(TRACK_B - 1f, z), py(0f, z)); beam.lineTo(px(TRACK_B + 1f, z), py(0f, z))
            beam.lineTo(px(TRACK_B + 2.5f, z1), py(0f, z1)); beam.lineTo(px(TRACK_B - 2.5f, z1), py(0f, z1)); beam.close()
            fill.color = withAlpha(HEADLIGHT, 0.12f * lit)
            canvas.drawPath(beam, fill)
        }
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(s, s)
        c.stroke.color = pal.shade(WIRE, haze); c.stroke.strokeWidth = 0.05f
        canvas.drawLines(tPanto, c.stroke)
        fill.color = pal.shade(TRAIN_GREEN, haze); canvas.drawPath(tFace, fill)
        fill.color = pal.shade(CREAM, haze); canvas.drawPath(tStripe, fill)
        fill.color = lerpColor(pal.shade(GLASS, haze), WARM, lit * 0.8f); canvas.drawPath(tWindows, fill)
        fill.color = pal.shade(CANOPY_DARK, haze); canvas.drawPath(tBuffers, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.35f); canvas.drawPath(tFace, fill)
        }
        // Farlar: gelirken beyaz (durunca kısık), giderken kırmızı arka lambalar
        val stopped = z <= STOP_Z + 0.5f
        val col = if (approaching) HEADLIGHT else TAILLIGHT
        val k = if (approaching && stopped) 0.45f else 1f
        val glowA = (0.3f + 0.7f * lit) * k
        val glow = if (approaching) headGlow else tailGlow
        for (lx in LIGHT_X) {
            glow.draw(c, lx, -0.75f, 1.3f, glowA)
            fill.color = withAlpha(col, 0.6f + 0.4f * k); canvas.drawCircle(lx, -0.75f, 0.16f, fill)
        }
        if (approaching) {
            glow.draw(c, 0f, -3.85f, 1.0f, glowA * 0.8f)
            fill.color = withAlpha(col, 0.6f + 0.4f * k); canvas.drawCircle(0f, -3.85f, 0.13f, fill)
        }
        canvas.restore()
    }

    override fun drawReflection(c: SceneContext) {}

    override fun drawFront(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit
        c.fog(2)
        // Park etmiş lokomotif
        fill.color = pal.shade(UNDER, 0f); canvas.drawPath(locoUnder, fill)
        fill.color = pal.shade(WHEEL, 0f); canvas.drawPath(locoWheels, fill)
        fill.color = pal.shade(LOCO, 0f); canvas.drawPath(locoBody, fill)
        fill.color = pal.shade(LOCO_ROOF, 0f); canvas.drawPath(locoRoof, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.8f); canvas.drawPath(locoRoof, fill)
        }
        fill.color = pal.shade(CREAM, 0f); canvas.drawPath(locoStripe, fill)
        fill.color = pal.shade(RIM, 0f); canvas.drawPath(portholeRims, fill)
        val glass = lerpColor(pal.shade(GLASS, 0f), PORTHOLE_LIT, lit * 0.75f)
        fill.color = glass; canvas.drawPath(portholes, fill)
        // Lombozlarda gökyüzü yansıması (gündüz) ya da içerden sıcak ışık (gece)
        fill.color = withAlpha(lerpColor(pal.skyHorizon, WARM, lit), 0.25f + 0.1f * sin(c.t * 0.5f))
        canvas.drawPath(portholes, fill)
        c.stroke.color = pal.shade(WIRE, 0f); c.stroke.strokeWidth = (minDim * 0.003f).coerceAtLeast(1.5f)
        canvas.drawLines(pantograph, c.stroke)
        // Ön sağda kafes direk
        fill.color = pal.shade(STEEL, 0f); canvas.drawPath(nearMast, fill)
        c.stroke.color = pal.shade(STEEL, 0f); c.stroke.strokeWidth = (minDim * 0.002f).coerceAtLeast(1f)
        canvas.drawLines(nearMastLines, 0, nearMastCount * 4, c.stroke)
    }

    private companion object {
        const val CAM_H = 1.7f
        const val NEAR = 1.2f
        const val FAR = 400f
        const val GAUGE = 1.435f
        const val TRACK_A = -3.8f
        const val TRACK_B = 1.1f
        const val PLAT_X0 = 3.4f
        const val PLAT_Y = 0.55f
        const val CAN_X0 = 3.9f
        const val COL_X = 7.2f
        const val ROOF_Y = 4.6f
        const val START_Z = 260f
        const val STOP_Z = 17f
        const val CYCLE = 140f
        const val MAX_LINES = 120
        const val MAX_LAMPS = 24
        val LIGHT_X = floatArrayOf(-1.0f, 1.0f)
        const val STATION_NAME = "POVAŽSKÁ BYSTRICA"

        val BALLAST = 0xFF5F5A54.toInt()
        val SLEEPER = 0xFF43362D.toInt()
        val RAIL = 0xFF5B5855.toInt()
        val RAIL_SHINE = 0xFFB9B9B6.toInt()
        val PLATFORM = 0xFF8D8982.toInt()
        val PLATFORM_EDGE = 0xFF6E6A64.toInt()
        val SAFETY = 0xFFE8D9A6.toInt()
        val CANOPY = 0xFF454B4F.toInt()
        val CANOPY_DARK = 0xFF2C3134.toInt()
        val STEEL = 0xFF3A4044.toInt()
        val WIRE = 0xFF2A2F33.toInt()
        val PERSON = 0xFF24282B.toInt()
        val TRAIN_FAR = 0xFF6E3B31.toInt()
        val TRAIN_GREEN = 0xFF46604F.toInt()
        val LOCO = 0xFF3E4A40.toInt()
        val LOCO_ROOF = 0xFF59615B.toInt()
        val UNDER = 0xFF23272A.toInt()
        val WHEEL = 0xFF1A1D1F.toInt()
        val RIM = 0xFF6E6656.toInt()
        val CREAM = 0xFFCDBB8A.toInt()
        val GLASS = 0xFF2C3A42.toInt()
        val PORTHOLE_LIT = 0xFFE2B677.toInt()
        val WARM = 0xFFFFD58A.toInt()
        val LAMP_COLD = 0xFFD8F4EE.toInt()
        val HEADLIGHT = 0xFFFFF3D2.toInt()
        val TAILLIGHT = 0xFFFF3B30.toInt()
        val BOARD_RED = 0xFFFF5A3C.toInt()
        val SIGN_DAY = 0xFFE9E2CC.toInt()
        val SIGN_NIGHT = 0xFFFFE6B0.toInt()
        val SIGN_TEXT = 0xFF1F2326.toInt()
        val SIGN_TEXT_NIGHT = 0xFF2A2116.toInt()
    }
}

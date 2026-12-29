package com.duvarkagidi.canli.scene.effects

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.duvarkagidi.canli.scene.Rand
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.SceneId
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Sürpriz: nadiren "kamera merceği" lekelenir, aşağıdan biri çıkıp camı siler,
 * göz kırpıp başparmağını kaldırır ve gider. Etkin değilken hiçbir şey çizmez.
 * Gelen kişi sahneye göre değişir: Paris'te bereli, Londra'da melon şapkalı, ormanda ayı yavrusu.
 *
 * Birim: karakterin boyu 1; orijin ekranın alt kenarı, y yukarı doğru eksi.
 */
class LensCleaner {
    private val rand = Rand(4242L)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val p = Path()

    /** Bir sonraki temizliğe kalan süre (yalnızca çizilirken sayılır): 20-60 dk */
    private var next = 1200f + rand.next() * 2400f
    private var time = -1f
    val active: Boolean get() = time >= 0f

    private var cx = 0f; private var s = 1f; private var halfW = 0.7f; private var h = 0f
    private val dx = FloatArray(DIRT); private val dy = FloatArray(DIRT)
    private val dr = FloatArray(DIRT); private val da = FloatArray(DIRT)
    private val trailX = FloatArray(TRAIL); private val trailY = FloatArray(TRAIL); private val trailA = FloatArray(TRAIL)
    private var trailN = 0; private var trailT = 0f
    private var handX = 0f; private var handY = 0f

    private var place = SceneId.ISTANBUL
    private val bear get() = place == SceneId.NATURE

    fun trigger(w: Float, hh: Float, scene: SceneId) {
        h = hh; place = scene
        val portrait = hh > w
        s = if (portrait) w * 0.92f else minOf(hh * 0.62f, w * 0.40f)
        // Yatayda yana geçer ki alttaki yazıyı kapatmasın
        cx = if (portrait) w * 0.5f else w * (if (rand.next() < 0.5f) 0.27f else 0.73f)
        halfW = minOf(0.66f, minOf(cx, w - cx) / s - 0.06f)
        for (i in 0 until DIRT) {
            // Lekeler elin geçtiği yerlere düşer
            val q = (i + 0.5f) / DIRT
            val k = q * (PATH_X.size - 1); val a = k.toInt(); val f = k - a
            dx[i] = (PATH_X[a] + (PATH_X[a + 1] - PATH_X[a]) * f) * halfW + (rand.next() - 0.5f) * 0.07f
            dy[i] = PATH_Y[a] + (PATH_Y[a + 1] - PATH_Y[a]) * f + (rand.next() - 0.5f) * 0.07f
            dr[i] = 0.030f + rand.next() * 0.035f
            da[i] = 1f
        }
        trailA.fill(0f); trailN = 0; time = 0f
    }

    fun update(dt: Float, w: Float, hh: Float, scene: SceneId) {
        if (time < 0f) {
            next -= dt
            if (next <= 0f) { next = 1200f + rand.next() * 2400f; trigger(w, hh, scene) }
            return
        }
        time += dt
        if (time > END) { time = -1f; return }
        val wp = clamp((time - WIPE0) / (WIPE1 - WIPE0))
        val restX = 0.30f; val restY = -0.30f
        if (time < WIPE0 || time > WIPE1) {
            // Bez dinlenme yerinde; silmeye girip çıkarken yumuşak geçiş
            val k = if (time < WIPE0) smooth((time - WIPE0 + 0.5f) / 0.5f) else 1f - smooth((time - WIPE1) / 0.6f)
            val i = if (time < WIPE0) 0 else PATH_X.size - 1
            handX = restX + (PATH_X[i] * halfW - restX) * k
            handY = restY + (PATH_Y[i] - restY) * k
        } else {
            val k = wp * (PATH_X.size - 1); val a = k.toInt().coerceAtMost(PATH_X.size - 2); val f = smooth(k - a)
            handX = (PATH_X[a] + (PATH_X[a + 1] - PATH_X[a]) * f) * halfW
            handY = PATH_Y[a] + (PATH_Y[a + 1] - PATH_Y[a]) * f + sin(time * 17f) * 0.012f
            for (i in 0 until DIRT) if (hypot(dx[i] - handX, dy[i] - handY) < 0.13f) da[i] = (da[i] - dt * 7f).coerceAtLeast(0f)
            trailT += dt
            if (trailT > 0.03f) { trailT = 0f; trailX[trailN] = handX; trailY[trailN] = handY; trailA[trailN] = 1f; trailN = (trailN + 1) % TRAIL }
        }
        if (time > WIPE1) for (i in 0 until DIRT) da[i] = (da[i] - dt * 3f).coerceAtLeast(0f)
        for (i in 0 until TRAIL) trailA[i] = (trailA[i] - dt * 1.5f).coerceAtLeast(0f)
    }

    fun draw(canvas: Canvas, c: SceneContext) {
        if (time < 0f) return
        canvas.save(); canvas.translate(cx, h); canvas.scale(s, s)
        drawDirt(canvas)
        drawTrail(canvas)
        // Önce yalnızca gözleriyle bakar, sonra tam çıkar; işi bitince iner
        val y = when {
            time < PEEK -> 1.15f
            time < PEEK + 0.6f -> 1.15f - 0.72f * smooth((time - PEEK) / 0.6f)
            time < RISE -> 0.43f
            time < RISE + 0.6f -> 0.43f * (1f - overshoot((time - RISE) / 0.6f))
            time < LEAVE -> 0f
            else -> 1.2f * smooth((time - LEAVE) / 0.7f)
        }
        if (y < 1.1f) { canvas.save(); canvas.translate(0f, y); drawPerson(canvas, c); canvas.restore() }
        drawSparkles(canvas)
        canvas.restore()
    }

    // ── Cam: lekeler, ıslak iz, parıltı ───────────────────────────────────────

    private fun drawDirt(k: Canvas) {
        for (i in 0 until DIRT) {
            val inA = clamp((time - i * 0.13f) / 0.5f)
            val a = da[i] * inA
            if (a <= 0f) continue
            val x = dx[i]; val y = dy[i]; val r = dr[i]
            when (i % 3) {
                0 -> { // parmak izi
                    fill.color = withAlpha(0xFFFFFFFF.toInt(), 0.13f * a); k.drawOval(x - r * 0.95f, y - r * 1.3f, x + r * 0.95f, y + r * 1.3f, fill)
                    line.strokeWidth = r * 0.10f; line.color = withAlpha(0xFFFFFFFF.toInt(), 0.40f * a)
                    for (q in 1..4) { val m = q / 4.4f; k.drawOval(x - r * 0.95f * m, y - r * 1.3f * m, x + r * 0.95f * m, y + r * 1.3f * m, line) }
                }
                1 -> { // çamur lekesi
                    fill.color = withAlpha(MUD, 0.50f * a)
                    k.drawOval(x - r * 1.15f, y - r * 0.75f, x + r * 1.15f, y + r * 0.75f, fill)
                    k.drawCircle(x + r * 0.75f, y - r * 0.60f, r * 0.42f, fill)
                    k.drawCircle(x - r * 1.25f, y + r * 0.72f, r * 0.20f, fill); k.drawCircle(x + r * 1.45f, y + r * 0.35f, r * 0.14f, fill)
                }
                else -> { // su damlası
                    fill.color = withAlpha(0xFFDDF0FF.toInt(), 0.34f * a); k.drawCircle(x, y, r * 0.72f, fill)
                    fill.color = withAlpha(0xFF2A4058.toInt(), 0.20f * a); k.drawOval(x - r * 0.50f, y + r * 0.18f, x + r * 0.50f, y + r * 0.66f, fill)
                    fill.color = withAlpha(0xFFFFFFFF.toInt(), 0.85f * a); k.drawCircle(x - r * 0.25f, y - r * 0.28f, r * 0.15f, fill)
                }
            }
        }
    }

    private fun drawTrail(k: Canvas) {
        // Tek yol olarak çizilir; parça parça olsa üst üste binen yerler halka gibi görünür
        p.reset(); var on = false
        for (i in 0 until TRAIL) {
            val j = (trailN + i) % TRAIL
            if (trailA[j] <= 0.01f) continue
            if (on) p.lineTo(trailX[j], trailY[j]) else { p.moveTo(trailX[j], trailY[j]); on = true }
        }
        if (!on) return
        val fade = 1f - clamp((time - WIPE1) / 0.5f)
        line.strokeWidth = 0.17f; line.color = withAlpha(0xFFFFFFFF.toInt(), 0.07f * fade); k.drawPath(p, line)
        line.strokeWidth = 0.09f; line.color = withAlpha(0xFFFFFFFF.toInt(), 0.07f * fade); k.drawPath(p, line)
    }

    private fun drawSparkles(k: Canvas) {
        for (i in 0..2) {
            val q = (time - WIPE1 - 0.35f - i * 0.28f) / 0.8f
            if (q <= 0f || q >= 1f) continue
            val a = sin(q * PI.toFloat()); val r = 0.085f * a * (1f - i * 0.15f)
            val x = SPARK_X[i] * halfW; val y = SPARK_Y[i]
            p.reset(); p.moveTo(x, y - r); p.quadTo(x, y, x + r, y); p.quadTo(x, y, x, y + r); p.quadTo(x, y, x - r, y); p.quadTo(x, y, x, y - r); p.close()
            fill.color = withAlpha(0xFFFFFFFF.toInt(), 0.95f * a); k.drawPath(p, fill)
        }
    }

    // ── Karakter ──────────────────────────────────────────────────────────────

    private fun drawPerson(k: Canvas, c: SceneContext) {
        // Kameranın dibinde durduğu için geceleri de seçilsin
        fun col(b: Int) = lerpColor(c.pal.shade(b, 0f), b, 0.38f)
        val wiping = smooth((time - WIPE0 + 0.3f) / 0.4f) * (1f - smooth((time - WIPE1) / 0.4f))
        val done = smooth((time - WIPE1 - 0.35f) / 0.35f)
        val lean = handX * 0.13f * wiping
        val skin = col(if (bear) FUR else SKIN); val skinD = col(if (bear) FUR_DARK else SKIN_DARK); val dark = col(if (place == SceneId.TROPICAL) 0xFF6A4326.toInt() else HAIR)
        val shirt: Int; val shirtD: Int
        when (place) {
            SceneId.PARIS -> { shirt = col(0xFFF6F3EA.toInt()); shirtD = col(0xFF2F4A78.toInt()) }
            SceneId.LONDON -> { shirt = col(0xFF3A4152.toInt()); shirtD = col(0xFF2A3040.toInt()) }
            SceneId.NEW_YORK -> { shirt = col(0xFFF08A32.toInt()); shirtD = col(0xFFC76A1E.toInt()) }
            SceneId.TROPICAL -> { shirt = col(0xFF2FA79B.toInt()); shirtD = col(0xFF23877D.toInt()) }
            SceneId.NATURE -> { shirt = skin; shirtD = skinD }
            else -> { shirt = col(SHIRT); shirtD = col(SHIRT_DARK) }
        }

        // Gövde
        canvasSkew(k, -lean * 0.8f)
        p.reset(); p.moveTo(-0.30f, 0.05f); p.cubicTo(-0.31f, -0.22f, -0.30f, -0.38f, -0.20f, -0.425f)
        p.quadTo(0f, -0.49f, 0.20f, -0.425f); p.cubicTo(0.30f, -0.38f, 0.31f, -0.22f, 0.30f, 0.05f); p.close()
        fill.color = shirt; k.drawPath(p, fill)
        if (place == SceneId.PARIS) { line.strokeWidth = 0.026f; line.color = shirtD; for (i in 0..6) { val yy = -0.395f + i * 0.066f; val hw = STRIPE[i]; k.drawLine(-hw, yy, hw, yy, line) } }
        if (place == SceneId.TROPICAL) { for (i in 0 until 9) flower(k, (i % 3 - 1) * 0.205f + (i / 3 % 2) * 0.030f, -0.345f + (i / 3) * 0.155f, 0.040f, col(if (i % 2 == 0) 0xFFFFE9B0.toInt() else 0xFFFF8A7A.toInt()), col(0xFFE8A23C.toInt())) }
        // Boyun
        p.reset(); p.moveTo(-0.062f, -0.56f); p.lineTo(0.062f, -0.56f); p.lineTo(0.075f, -0.445f); p.quadTo(0f, -0.385f, -0.075f, -0.445f); p.close()
        fill.color = skinD; k.drawPath(p, fill)
        outfit(k, ::col)

        // Sol kol (ekranda solda): dururken aşağıda, iş bitince başparmak
        val lx = -0.245f; val ly = -0.355f
        val gx = -0.34f - 0.05f * done; val gy = 0.02f - 0.42f * done
        arm(k, lx, ly, gx, gy, 0.50f, -1f, shirt, shirtD)
        k.restore()

        // Baş
        k.save(); k.translate(lean, 0f); k.rotate(handX * 9f * wiping + sin(time * 2.1f) * 1.2f, 0f, -0.50f)
        drawHead(k, skin, skinD, dark, ::col, done)
        k.restore()

        val sk = -lean * 0.8f
        val gxs = gx + sk * gy
        val gl = col(if (bear) FUR else if (place == SceneId.LONDON) 0xFFF4F2EC.toInt() else if (place == SceneId.NEW_YORK) 0xFFE8BE4A.toInt() else if (place == SceneId.TROPICAL) 0xFFFF8A7A.toInt() else GLOVE)
        val glD = col(if (bear) FUR_DARK else if (place == SceneId.LONDON) 0xFFCFCBC0.toInt() else if (place == SceneId.NEW_YORK) 0xFFC2972A.toInt() else if (place == SceneId.TROPICAL) 0xFFD9655A.toInt() else GLOVE_DARK)
        glove(k, gxs, gy, gl, glD, done)
        // Sağ kol ve bez (baştan sonra: cama en yakın)
        val ry = -0.355f; val rx = 0.235f + sk * ry
        arm(k, rx, ry, handX, handY, 0.80f, 1f, shirt, shirtD)
        if (bear) leaf(k, handX, handY, col(0xFF6FA648.toInt()), col(0xFF4B7F33.toInt()), wiping) else cloth(k, handX, handY, col(CLOTH), col(CLOTH_DARK), wiping)
        glove(k, handX, handY + 0.012f, gl, glD, 0f)
    }

    private fun canvasSkew(k: Canvas, v: Float) { k.save(); k.skew(v, 0f) }

    /** Sahneye özgü üst kıyafet (gömleğin üstü). */
    private fun outfit(k: Canvas, col: (Int) -> Int) {
        when (place) {
            SceneId.PARIS -> { // kırmızı fular
                fill.color = col(0xFFD0403A.toInt()); p.reset(); p.moveTo(-0.115f, -0.475f); p.quadTo(0f, -0.395f, 0.115f, -0.475f); p.lineTo(0.125f, -0.425f); p.quadTo(0f, -0.335f, -0.125f, -0.425f); p.close(); k.drawPath(p, fill)
                p.reset(); p.moveTo(0.045f, -0.385f); p.lineTo(0.135f, -0.255f); p.lineTo(0.065f, -0.235f); p.lineTo(0.010f, -0.375f); p.close(); k.drawPath(p, fill)
                fill.color = col(0xFFA82E2A.toInt()); k.drawCircle(0.030f, -0.385f, 0.026f, fill)
            }
            SceneId.LONDON -> { // ceket yakası, gömlek ve kravat
                fill.color = col(0xFFF4F2EC.toInt()); p.reset(); p.moveTo(-0.085f, -0.455f); p.lineTo(0.085f, -0.455f); p.lineTo(0f, -0.130f); p.close(); k.drawPath(p, fill)
                fill.color = col(0xFFB23A3A.toInt()); p.reset(); p.moveTo(-0.024f, -0.425f); p.lineTo(0.024f, -0.425f); p.lineTo(0.016f, -0.390f); p.lineTo(0.034f, -0.235f); p.lineTo(0f, -0.180f); p.lineTo(-0.034f, -0.235f); p.lineTo(-0.016f, -0.390f); p.close(); k.drawPath(p, fill)
                fill.color = col(0xFF2A3040.toInt()); for (o in intArrayOf(-1, 1)) { p.reset(); p.moveTo(o * 0.078f, -0.470f); p.lineTo(o * 0.150f, -0.420f); p.lineTo(o * 0.122f, -0.340f); p.lineTo(o * 0.142f, -0.318f); p.lineTo(0f, -0.105f); p.close(); k.drawPath(p, fill) }
                fill.color = col(0xFFF4F2EC.toInt()); p.reset(); p.moveTo(0.165f, -0.300f); p.lineTo(0.185f, -0.335f); p.lineTo(0.203f, -0.305f); p.lineTo(0.222f, -0.330f); p.lineTo(0.230f, -0.285f); p.lineTo(0.165f, -0.285f); p.close(); k.drawPath(p, fill)
                fill.color = col(BRASS); k.drawCircle(0f, -0.070f, 0.014f, fill); k.drawCircle(0f, 0.0f, 0.014f, fill)
            }
            SceneId.NEW_YORK -> { // reflektörlü yelek
                fill.color = col(0xFF3B4658.toInt()); p.reset(); p.moveTo(-0.090f, -0.455f); p.lineTo(0.090f, -0.455f); p.lineTo(0.052f, 0.05f); p.lineTo(-0.052f, 0.05f); p.close(); k.drawPath(p, fill)
                fill.color = col(0xFFF6F08A.toInt()); for (o in intArrayOf(-1, 1)) k.drawRect(minOf(o * 0.150f, o * 0.192f), -0.425f, maxOf(o * 0.150f, o * 0.192f), 0.05f, fill)
                k.drawRect(-0.292f, -0.165f, -0.068f, -0.118f, fill); k.drawRect(0.068f, -0.165f, 0.292f, -0.118f, fill)
            }
            SceneId.TROPICAL -> { // çiçek kolye
                for (i in 0..8) { val a = 0.35f + i * 0.305f; flower(k, cos(a) * 0.150f, -0.455f + sin(a) * 0.150f, 0.034f, col(if (i % 2 == 0) 0xFFFF6FA0.toInt() else 0xFFFFF4E4.toInt()), col(0xFFF2B63C.toInt())) }
            }
            SceneId.NATURE -> { // açık renk göbek
                fill.color = col(FUR_LIGHT); k.drawOval(-0.165f, -0.385f, 0.165f, 0.12f, fill)
            }
            else -> {
                p.reset(); p.moveTo(-0.165f, -0.265f); p.quadTo(0f, -0.285f, 0.165f, -0.265f); p.lineTo(0.205f, 0.05f); p.lineTo(-0.205f, 0.05f); p.close()
                fill.color = col(DENIM); k.drawPath(p, fill)
                line.strokeWidth = 0.050f; line.color = col(DENIM)
                k.drawLine(-0.140f, -0.255f, -0.165f, -0.425f, line); k.drawLine(0.140f, -0.255f, 0.165f, -0.425f, line)
                fill.color = col(DENIM_DARK); p.reset(); p.addRoundRect(-0.080f, -0.195f, 0.080f, -0.075f, 0.018f, 0.018f, Path.Direction.CW); k.drawPath(p, fill)
                line.strokeWidth = 0.006f; line.color = col(DENIM); k.drawLine(-0.072f, -0.160f, 0.072f, -0.160f, line)
                fill.color = col(BRASS); k.drawCircle(-0.140f, -0.245f, 0.018f, fill); k.drawCircle(0.140f, -0.245f, 0.018f, fill)
            }
        }
    }

    private fun flower(k: Canvas, x: Float, y: Float, r: Float, c: Int, mid: Int) {
        fill.color = c; for (i in 0 until 5) { val a = i * 1.2566f - 1.57f; k.drawCircle(x + cos(a) * r * 0.62f, y + sin(a) * r * 0.62f, r * 0.46f, fill) }
        fill.color = mid; k.drawCircle(x, y, r * 0.30f, fill)
    }

    /** Ayı yavrusunun bezi: kocaman bir yaprak. */
    private fun leaf(k: Canvas, x: Float, y: Float, c: Int, cd: Int, w: Float) {
        k.save(); k.rotate(-28f + sin(time * 13f) * 7f * w, x, y)
        p.reset(); p.moveTo(x - 0.215f, y); p.quadTo(x - 0.10f, y - 0.165f, x + 0.06f, y - 0.120f); p.quadTo(x + 0.16f, y - 0.085f, x + 0.215f, y); p.quadTo(x + 0.16f, y + 0.085f, x + 0.06f, y + 0.120f); p.quadTo(x - 0.10f, y + 0.165f, x - 0.215f, y); p.close()
        fill.color = c; k.drawPath(p, fill); line.color = cd; line.strokeWidth = 0.010f; k.drawLine(x - 0.270f, y, x + 0.195f, y, line)
        line.strokeWidth = 0.006f; for (i in -2..2) { val q = x + i * 0.070f; k.drawLine(q - 0.02f, y, q + 0.035f, y - 0.075f, line); k.drawLine(q - 0.02f, y, q + 0.035f, y + 0.075f, line) }
        k.restore()
    }

    /** Sahneye özgü şapka. */
    private fun hat(k: Canvas, col: (Int) -> Int) {
        when (place) {
            SceneId.PARIS -> { // yana yatık bere
                p.reset(); p.moveTo(-0.150f, -0.752f); p.cubicTo(-0.245f, -0.800f, -0.225f, -0.915f, -0.060f, -0.925f); p.cubicTo(0.090f, -0.935f, 0.205f, -0.880f, 0.155f, -0.752f); p.quadTo(0f, -0.815f, -0.150f, -0.752f); p.close()
                fill.color = col(0xFFC03A38.toInt()); k.drawPath(p, fill)
                p.reset(); p.moveTo(-0.153f, -0.738f); p.quadTo(0f, -0.808f, 0.153f, -0.738f); p.lineTo(0.150f, -0.768f); p.quadTo(0f, -0.838f, -0.150f, -0.768f); p.close(); fill.color = col(0xFF93292A.toInt()); k.drawPath(p, fill)
                line.strokeWidth = 0.014f; line.color = col(0xFF93292A.toInt()); k.drawLine(-0.045f, -0.920f, -0.035f, -0.955f, line)
            }
            SceneId.LONDON -> { // melon şapka
                fill.color = col(0xFF2B2E38.toInt()); p.reset(); p.moveTo(-0.138f, -0.770f); p.cubicTo(-0.150f, -0.905f, -0.090f, -0.965f, 0f, -0.965f); p.cubicTo(0.090f, -0.965f, 0.150f, -0.905f, 0.138f, -0.770f); p.close(); k.drawPath(p, fill)
                fill.color = col(0xFF565C6E.toInt()); k.drawRect(-0.141f, -0.815f, 0.141f, -0.780f, fill)
                fill.color = col(0xFF2B2E38.toInt()); p.reset(); p.moveTo(-0.215f, -0.795f); p.quadTo(-0.205f, -0.748f, 0f, -0.748f); p.quadTo(0.205f, -0.748f, 0.215f, -0.795f); p.quadTo(0.120f, -0.778f, 0f, -0.780f); p.quadTo(-0.120f, -0.778f, -0.215f, -0.795f); p.close(); k.drawPath(p, fill)
            }
            SceneId.NEW_YORK -> { // sarı baret
                fill.color = col(0xFFF2C230.toInt()); p.reset(); p.moveTo(-0.158f, -0.752f); p.cubicTo(-0.168f, -0.890f, -0.090f, -0.945f, 0f, -0.945f); p.cubicTo(0.090f, -0.945f, 0.168f, -0.890f, 0.158f, -0.752f); p.close(); k.drawPath(p, fill)
                fill.color = col(0xFFD9A41C.toInt()); p.reset(); p.addRoundRect(-0.022f, -0.962f, 0.022f, -0.775f, 0.018f, 0.018f, Path.Direction.CW); k.drawPath(p, fill)
                line.strokeWidth = 0.010f; line.color = col(0xFFD9A41C.toInt()); k.drawLine(-0.085f, -0.915f, -0.100f, -0.785f, line); k.drawLine(0.085f, -0.915f, 0.100f, -0.785f, line)
                p.reset(); p.moveTo(-0.190f, -0.752f); p.quadTo(0f, -0.812f, 0.190f, -0.752f); p.quadTo(0.150f, -0.722f, 0f, -0.752f); p.quadTo(-0.150f, -0.722f, -0.190f, -0.752f); p.close(); fill.color = col(0xFFE3B023.toInt()); k.drawPath(p, fill)
            }
            SceneId.TROPICAL -> { // hasır şapka
                fill.color = col(0xFFE9C883.toInt()); p.reset(); p.moveTo(-0.130f, -0.785f); p.cubicTo(-0.135f, -0.905f, -0.080f, -0.945f, 0f, -0.945f); p.cubicTo(0.080f, -0.945f, 0.135f, -0.905f, 0.130f, -0.785f); p.close(); k.drawPath(p, fill)
                fill.color = col(0xFFE2584E.toInt()); k.drawRect(-0.133f, -0.828f, 0.133f, -0.785f, fill)
                fill.color = col(0xFFDDB768.toInt()); p.reset(); p.moveTo(-0.285f, -0.762f); p.quadTo(-0.13f, -0.800f, 0f, -0.800f); p.quadTo(0.13f, -0.800f, 0.285f, -0.762f); p.quadTo(0.15f, -0.732f, 0f, -0.752f); p.quadTo(-0.15f, -0.732f, -0.285f, -0.762f); p.close(); k.drawPath(p, fill)
                flower(k, 0.105f, -0.812f, 0.042f, col(0xFFFFF4E4.toInt()), col(0xFFF2B63C.toInt()))
            }
            else -> {
                p.reset(); p.moveTo(-0.162f, -0.738f); p.cubicTo(-0.170f, -0.880f, -0.090f, -0.930f, 0f, -0.930f)
                p.cubicTo(0.090f, -0.930f, 0.170f, -0.880f, 0.162f, -0.738f); p.quadTo(0f, -0.800f, -0.162f, -0.738f); p.close()
                fill.color = col(CAP); k.drawPath(p, fill)
                p.reset(); p.moveTo(-0.150f, -0.752f); p.quadTo(0f, -0.830f, 0.150f, -0.752f); p.quadTo(0.128f, -0.722f, 0f, -0.752f - 0.012f); p.quadTo(-0.128f, -0.722f, -0.150f, -0.752f); p.close()
                fill.color = col(CAP_DARK); k.drawPath(p, fill)
                fill.color = col(0xFFFFFFFF.toInt()); k.drawCircle(0f, -0.856f, 0.034f, fill)
                fill.color = col(CAP_DARK); k.drawCircle(0f, -0.856f, 0.021f, fill)
                fill.color = col(0xFFBFE4FF.toInt()); k.drawCircle(-0.006f, -0.862f, 0.009f, fill)
                fill.color = col(CAP_DARK); k.drawCircle(0f, -0.930f, 0.013f, fill)
            }
        }
    }

    private fun drawHead(k: Canvas, skin: Int, skinD: Int, hair: Int, col: (Int) -> Int, done: Float) {
        if (bear) {
            for (o in intArrayOf(-1, 1)) { fill.color = skinD; k.drawCircle(o * 0.130f, -0.840f, 0.062f, fill); fill.color = col(FUR_LIGHT); k.drawCircle(o * 0.130f, -0.836f, 0.034f, fill) }
            fill.color = skin; k.drawOval(-0.185f, -0.865f, 0.185f, -0.490f, fill)
            fill.color = col(FUR_LIGHT); k.drawOval(-0.088f, -0.660f, 0.088f, -0.505f, fill)
            fill.color = withAlpha(col(CHEEK), 0.40f); k.drawCircle(-0.120f, -0.612f, 0.028f, fill); k.drawCircle(0.120f, -0.612f, 0.028f, fill)
        } else {
        // Saç arkası, kulaklar
        fill.color = hair; k.drawOval(-0.155f, -0.800f, 0.155f, -0.560f, fill)
        fill.color = skinD; k.drawCircle(-0.150f, -0.655f, 0.030f, fill); k.drawCircle(0.150f, -0.655f, 0.030f, fill)
        // Yüz
        p.reset(); p.moveTo(-0.146f, -0.730f); p.cubicTo(-0.158f, -0.590f, -0.100f, -0.495f, 0f, -0.495f)
        p.cubicTo(0.100f, -0.495f, 0.158f, -0.590f, 0.146f, -0.730f); p.quadTo(0f, -0.860f, -0.146f, -0.730f); p.close()
        fill.color = skin; k.drawPath(p, fill)
        fill.color = withAlpha(col(CHEEK), 0.45f); k.drawCircle(-0.088f, -0.612f, 0.026f, fill); k.drawCircle(0.088f, -0.612f, 0.026f, fill)
        }

        // Gözler: sağa sola bakar, silerken eli izler, sonda göz kırpar
        val look = if (time < RISE) sin((time - PEEK - 0.5f) * 4.2f) * 0.9f else (handX / halfW).coerceIn(-1f, 1f) * (1f - done)
        val lookY = if (time in WIPE0..WIPE1) -0.6f else 0f
        val blink = (time % 2.7f) < 0.12f
        for (i in -1..1 step 2) {
            val ex = i * 0.058f; val ey = -0.672f
            val wink = i == 1 && time > WIPE1 + 0.8f && time < WIPE1 + 1.35f
            if (blink || wink) {
                line.strokeWidth = 0.011f; line.color = hair
                p.reset(); p.moveTo(ex - 0.030f, ey); p.quadTo(ex, ey + (if (wink) -0.020f else 0.014f), ex + 0.030f, ey); k.drawPath(p, line)
            } else {
                fill.color = col(0xFFFFFFFF.toInt()); k.drawOval(ex - 0.034f, ey - 0.038f, ex + 0.034f, ey + 0.036f, fill)
                fill.color = hair; k.drawCircle(ex + look * 0.013f, ey + lookY * 0.013f, 0.020f, fill)
                fill.color = 0xE6FFFFFF.toInt(); k.drawCircle(ex + look * 0.013f - 0.006f, ey + lookY * 0.013f - 0.008f, 0.0062f, fill)
            }
            line.strokeWidth = 0.014f; line.color = hair
            val up = if (time < RISE) 0.014f else 0f
            p.reset(); p.moveTo(ex - 0.034f, -0.727f - up); p.quadTo(ex, -0.742f - up, ex + 0.034f, -0.727f - up); k.drawPath(p, line)
        }
        // Burun
        if (bear) { fill.color = hair; k.drawOval(-0.036f, -0.648f, 0.036f, -0.600f, fill); fill.color = 0x99FFFFFF.toInt(); k.drawOval(-0.020f, -0.642f, 0.002f, -0.630f, fill) }
        else { line.strokeWidth = 0.010f; line.color = skinD; p.reset(); p.moveTo(-0.014f, -0.612f); p.quadTo(0f, -0.598f, 0.014f, -0.612f); k.drawPath(p, line) }
        // Bıyık: Paris'te ince ve kıvrık, Londra'da dolgun
        if (place == SceneId.PARIS) for (o in intArrayOf(-1, 1)) { line.strokeWidth = 0.013f; line.color = hair; p.reset(); p.moveTo(0f, -0.584f); p.quadTo(o * 0.045f, -0.574f, o * 0.076f, -0.588f); p.quadTo(o * 0.090f, -0.598f, o * 0.080f, -0.608f); k.drawPath(p, line) }
        if (place == SceneId.LONDON) for (o in intArrayOf(-1, 1)) { fill.color = hair; p.reset(); p.moveTo(0f, -0.596f); p.quadTo(o * 0.050f, -0.606f, o * 0.082f, -0.570f); p.quadTo(o * 0.040f, -0.562f, 0f, -0.576f); p.close(); k.drawPath(p, fill) }
        // Ağız: silerken dili dışarıda, bitince geniş gülümseme
        if (done > 0.4f) {
            p.reset(); p.moveTo(-0.058f, -0.572f); p.quadTo(0f, -0.560f, 0.058f, -0.572f); p.quadTo(0.040f, -0.516f, 0f, -0.516f); p.quadTo(-0.040f, -0.516f, -0.058f, -0.572f); p.close()
            fill.color = col(MOUTH); k.drawPath(p, fill)
            p.reset(); p.moveTo(-0.050f, -0.569f); p.quadTo(0f, -0.558f, 0.050f, -0.569f); p.lineTo(0.044f, -0.553f); p.quadTo(0f, -0.543f, -0.044f, -0.553f); p.close()
            fill.color = col(0xFFFFFFFF.toInt()); k.drawPath(p, fill)
        } else {
            if (time > WIPE0) { fill.color = col(TONGUE); k.drawOval(0.012f, -0.562f, 0.040f, -0.528f, fill) }
            line.strokeWidth = 0.011f; line.color = col(MOUTH)
            p.reset(); p.moveTo(-0.034f, -0.560f); p.quadTo(0.004f, -0.545f, 0.040f, -0.562f); k.drawPath(p, line)
        }
        if (!bear) hat(k, col)
    }

    /** Omuzdan ele iki parçalı kol; dirsek [side] yönüne kırılır. */
    private fun arm(k: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, len: Float, side: Float, c: Int, cd: Int) {
        val ddx = x1 - x0; val ddy = y1 - y0; val d = sqrt(ddx * ddx + ddy * ddy).coerceAtLeast(0.01f)
        val ln = maxOf(len, d * 1.03f)
        val b = sqrt((ln * ln - d * d).coerceAtLeast(0f)) * 0.5f
        val ex = (x0 + x1) / 2 + side * abs(ddy / d) * b; val ey = (y0 + y1) / 2 + abs(ddx / d) * b
        // Dirsek hafif yuvarlak
        p.reset(); p.moveTo(x0, y0); p.lineTo(x0 + (ex - x0) * 0.78f, y0 + (ey - y0) * 0.78f)
        p.quadTo(ex, ey, ex + (x1 - ex) * 0.22f, ey + (y1 - ey) * 0.22f); p.lineTo(x1, y1)
        line.strokeWidth = 0.128f; line.color = cd; k.drawPath(p, line)
        line.strokeWidth = 0.112f; line.color = c; k.drawPath(p, line)
    }

    private fun glove(k: Canvas, x: Float, y: Float, c: Int, cd: Int, thumb: Float) {
        fill.color = c
        if (thumb > 0.05f) {
            line.color = c; line.strokeWidth = 0.044f; k.drawLine(x + 0.020f, y - 0.03f, x + 0.026f, y - 0.03f - 0.092f * thumb, line)
        }
        p.reset(); p.addRoundRect(x - 0.066f, y - 0.060f, x + 0.066f, y + 0.060f, 0.046f, 0.046f, Path.Direction.CW); k.drawPath(p, fill)
        line.color = cd; line.strokeWidth = 0.008f
        for (i in -1..1) k.drawLine(x - 0.040f, y + i * 0.027f, x + 0.026f, y + i * 0.027f, line)
    }

    private fun cloth(k: Canvas, x: Float, y: Float, c: Int, cd: Int, w: Float) {
        // Hareketle dalgalanan sarı bez
        val f = sin(time * 13f) * 0.018f * w
        p.reset(); p.moveTo(x - 0.125f, y - 0.085f + f); p.quadTo(x - 0.02f, y - 0.135f, x + 0.115f, y - 0.095f - f)
        p.quadTo(x + 0.165f, y, x + 0.130f, y + 0.090f + f); p.quadTo(x + 0.05f, y + 0.070f, x, y + 0.115f - f)
        p.quadTo(x - 0.07f, y + 0.075f, x - 0.135f, y + 0.100f + f); p.quadTo(x - 0.105f, y, x - 0.125f, y - 0.085f + f); p.close()
        fill.color = c; k.drawPath(p, fill)
        line.color = cd; line.strokeWidth = 0.009f
        k.drawLine(x - 0.100f, y + 0.070f + f, x - 0.080f, y - 0.055f, line); k.drawLine(x + 0.095f, y + 0.060f, x + 0.090f, y - 0.065f - f, line)
    }

    private fun clamp(v: Float) = v.coerceIn(0f, 1f)
    private fun smooth(v: Float): Float { val x = clamp(v); return x * x * (3f - 2f * x) }
    private fun overshoot(v: Float): Float { val x = clamp(v) - 1f; return 1f + 2.2f * x * x * x + 1.2f * x * x }

    private companion object {
        const val DIRT = 13; const val TRAIL = 26
        const val PEEK = 2.6f; const val RISE = 4.6f; const val WIPE0 = 5.7f; const val WIPE1 = 10.2f; const val LEAVE = 12.4f; const val END = 13.2f
        /** Bezin yolu: üstte zikzak, sonra iki yan (x, yarı genişliğe göre) */
        val PATH_X = floatArrayOf(0.95f, -0.80f, 0.90f, -0.95f, 0.80f, -0.95f, -0.72f, 0.0f, 0.95f, 0.85f)
        val PATH_Y = floatArrayOf(-1.40f, -1.46f, -1.27f, -1.24f, -1.06f, -1.02f, -0.74f, -1.10f, -0.88f, -0.62f)
        /** Çizgili tişörtün yarı genişlikleri */
        val STRIPE = floatArrayOf(0.205f, 0.250f, 0.268f, 0.277f, 0.283f, 0.286f, 0.287f)
        val SPARK_X = floatArrayOf(-0.75f, 0.70f, -0.15f)
        val SPARK_Y = floatArrayOf(-1.22f, -1.38f, -1.12f)

        const val SKIN = 0xFFF2C6A0.toInt(); const val SKIN_DARK = 0xFFD9A27C.toInt(); const val CHEEK = 0xFFF08A7A.toInt()
        const val HAIR = 0xFF3A2A24.toInt(); const val MOUTH = 0xFF8A3B3B.toInt(); const val TONGUE = 0xFFE8808A.toInt()
        const val FUR = 0xFF9A6A43.toInt(); const val FUR_DARK = 0xFF7B5233.toInt(); const val FUR_LIGHT = 0xFFE3C29A.toInt()
        const val SHIRT = 0xFFF2F2EA.toInt(); const val SHIRT_DARK = 0xFFCFCFC8.toInt()
        const val DENIM = 0xFF3F6FA8.toInt(); const val DENIM_DARK = 0xFF315A8C.toInt(); const val BRASS = 0xFFE8B84A.toInt()
        const val CAP = 0xFFD9534A.toInt(); const val CAP_DARK = 0xFFA83A34.toInt()
        const val GLOVE = 0xFF5BB5A2.toInt(); const val GLOVE_DARK = 0xFF43917F.toInt()
        const val CLOTH = 0xFFFFD35C.toInt(); const val CLOTH_DARK = 0xFFE0AE36.toInt(); const val MUD = 0xFF6B5138.toInt()
    }
}

package com.duvarkagidi.canli.scene.effects

import android.graphics.Path
import com.duvarkagidi.canli.scene.Glow
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import com.duvarkagidi.canli.scene.city.CityDetail
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

private fun hash(a: Int, b: Int): Float { var x = a * 374761393 + b * 668265263; x = (x xor (x ushr 13)) * 1274126177; return ((x xor (x ushr 16)) and 0xFFFFFF) / 16777216f }
private fun sm(v: Float): Float { val x = v.coerceIn(0f, 1f); return x * x * (3f - 2f * x) }

/** Gece havai fişekleri: roket yükselir, açılır, kıvılcımlar yerçekimiyle söner. */
class Fireworks {
    private val glow = Glow(0xFFFFE6C0.toInt())

    /** (l..r, top..bottom) patlamaların olacağı alan, ground roketlerin çıktığı y. */
    fun draw(c: SceneContext, time: Float, seed: Int, l: Float, r: Float, top: Float, bottom: Float, ground: Float, size: Float) {
        val k = c.canvas
        for (b in 0 until BURSTS) {
            val t0 = 0.3f + b * 0.95f + hash(seed, b) * 0.5f; val t = time - t0
            if (t < 0f || t > 3.2f) continue
            val x = l + (r - l) * hash(seed + 7, b); val y = top + (bottom - top) * hash(seed + 13, b)
            if (t < RISE) { // yükselen roket
                val q = t / RISE; val e = 1f - (1f - q) * (1f - q); val yy = ground + (y - ground) * e
                c.stroke.strokeWidth = size * 0.022f; c.stroke.color = withAlpha(0xFFFFE2A8.toInt(), 0.75f * (1f - q * 0.5f))
                k.drawLine(x, yy, x, yy + size * 0.22f * (1f - q), c.stroke); continue
            }
            val a = t - RISE; val life = 2.1f; if (a > life) continue
            val rad = size * (0.65f + 0.5f * hash(seed + 3, b)); val fade = (1f - a / life).coerceIn(0f, 1f)
            val col = COLORS[(hash(seed + 5, b) * COLORS.size).toInt().coerceAtMost(COLORS.size - 1)]
            val col2 = COLORS[(hash(seed + 9, b) * COLORS.size).toInt().coerceAtMost(COLORS.size - 1)]
            glow.draw(c, x, y, rad * 1.8f, 0.55f * exp(-a * 3.5f))
            val n = 34
            for (i in 0 until n) {
                val ang = 6.2832f * (i + hash(b, i) * 0.5f) / n; val ring = i % 2
                val v = rad * (if (ring == 0) 1f else 0.60f) * (0.92f + 0.16f * hash(b + 31, i))
                fun d(q: Float) = v * (1f - exp(-q * 2.6f))
                val g = size * 0.16f
                val tail = (a - 0.10f).coerceAtLeast(0f)
                c.stroke.strokeWidth = size * 0.020f * (0.4f + 0.6f * fade)
                val tw = if (a > 1.0f) 0.45f + 0.55f * hash((time * 14f).toInt(), i + b * 50) else 1f
                c.stroke.color = withAlpha(lerpColor(if (ring == 0) col else col2, 0xFFFFFFFF.toInt(), 0.35f * exp(-a * 4f)), fade * tw)
                k.drawLine(x + cos(ang) * d(tail), y + sin(ang) * d(tail) + g * tail * tail, x + cos(ang) * d(a), y + sin(ang) * d(a) + g * a * a, c.stroke)
            }
        }
    }

    companion object {
        const val BURSTS = 11; const val RISE = 0.75f
        const val DURATION = 14f
        private val COLORS = intArrayOf(0xFFFF6B6B.toInt(), 0xFFFFD166.toInt(), 0xFF6BE3A8.toInt(), 0xFF6BB8FF.toInt(), 0xFFFF8FD8.toInt(), 0xFFB79CFF.toInt(), 0xFFFFF2C8.toInt())
    }
}

/** Sıcak hava balonu. */
class HotAirBalloon(private val a: Int, private val b: Int) {
    private val env = Path(); private val gores = Path(); private val basket = Path(); private val shade = Path(); private val band = Path()
    private val fire = Glow(0xFFFFB858.toInt())
    init {
        fun half(p: Path, w: Float) { // enine w oranında daraltılmış balon dilimi
            p.moveTo(0f, -1.0f); p.cubicTo(0.46f * w, -1.0f, 0.50f * w, -0.62f, 0.32f * w, -0.36f); p.quadTo(0.16f * w, -0.16f, 0.07f * w, -0.08f); p.lineTo(-0.07f * w, -0.08f)
            p.quadTo(-0.16f * w, -0.16f, -0.32f * w, -0.36f); p.cubicTo(-0.50f * w, -0.62f, -0.46f * w, -1.0f, 0f, -1.0f); p.close()
        }
        half(env, 1f)
        for (s in intArrayOf(-1, 1)) {
            gores.moveTo(0f, -1f); gores.cubicTo(s * 0.33f, -1f, s * 0.36f, -0.62f, s * 0.23f, -0.36f); gores.quadTo(s * 0.12f, -0.16f, s * 0.05f, -0.08f)
            gores.lineTo(s * 0.025f, -0.08f); gores.quadTo(s * 0.06f, -0.16f, s * 0.10f, -0.36f); gores.cubicTo(s * 0.16f, -0.62f, s * 0.15f, -1f, 0f, -1f); gores.close()
        }
        shade.moveTo(0.02f, -1.0f); shade.cubicTo(0.46f, -1.0f, 0.50f, -0.62f, 0.32f, -0.36f); shade.quadTo(0.16f, -0.16f, 0.07f, -0.08f); shade.quadTo(0.34f, -0.5f, 0.02f, -1.0f); shade.close()
        band.addRect(-0.076f, -0.10f, 0.076f, -0.075f, Path.Direction.CW)
        basket.addRoundRect(-0.062f, 0.02f, 0.062f, 0.11f, 0.015f, 0.015f, Path.Direction.CW)
    }
    fun draw(c: SceneContext, x: Float, y: Float, size: Float, haze: Float, alpha: Float = 1f) {
        val k = c.canvas; val f = c.fill
        k.save(); k.translate(x, y); k.scale(size, size); k.rotate(sin(c.t * 0.5f) * 1.6f)
        val burn = (sin(c.t * 0.9f) > 0.55f)
        val lit = c.nightLit * (if (burn) 0.8f else 0.35f)
        c.stroke.color = withAlpha(c.pal.shade(0xFF5A4636.toInt(), haze), alpha); c.stroke.strokeWidth = 0.008f
        k.drawLine(-0.065f, -0.08f, -0.055f, 0.03f, c.stroke); k.drawLine(0.065f, -0.08f, 0.055f, 0.03f, c.stroke)
        f.color = withAlpha(lerpColor(c.pal.shade(a, haze), a, lit), alpha); k.drawPath(env, f)
        f.color = withAlpha(lerpColor(c.pal.shade(b, haze), b, lit), alpha); k.drawPath(gores, f)
        f.color = CityDetail.shade(c, alpha); k.drawPath(shade, f)
        f.color = withAlpha(c.pal.shade(0xFF6A4A34.toInt(), haze), alpha); k.drawPath(band, f); k.drawPath(basket, f)
        if (burn) { f.color = withAlpha(0xFFFFC46A.toInt(), 0.9f * alpha); k.drawOval(-0.018f, -0.085f, 0.018f, 0.0f, f); fire.draw(c, 0f, -0.05f, 0.30f, 0.5f * alpha) }
        k.restore()
    }
}

/** V biçiminde göç eden kuş sürüsü. */
class Flock {
    private val path = Path()
    fun draw(c: SceneContext, x: Float, y: Float, s: Float, dir: Float, alpha: Float) {
        path.reset()
        for (i in -5..5) {
            val a = abs(i); val bx = x - dir * a * s * 2.3f + hash(i + 20, 1) * s * 0.5f; val by = y + i * s * 1.05f + a * s * 0.15f
            val fl = sin(c.t * 5.2f + a * 0.7f + hash(i + 20, 2) * 2f)
            path.moveTo(bx - s * 0.95f, by - s * 0.45f * fl); path.quadTo(bx - s * 0.42f, by - s * 0.32f * fl - s * 0.14f, bx, by); path.quadTo(bx + s * 0.42f, by - s * 0.32f * fl - s * 0.14f, bx + s * 0.95f, by - s * 0.45f * fl)
        }
        c.stroke.color = withAlpha(c.pal.shade(0xFF3E444E.toInt(), 0.12f), alpha * 0.9f); c.stroke.strokeWidth = s * 0.22f
        c.canvas.drawPath(path, c.stroke)
    }
}

/** Yunus: sudan çıkar, takla atar, dalar. */
class Dolphin {
    private val body = Path(); private val belly = Path()
    init {
        body.moveTo(0.56f, 0.030f); body.quadTo(0.47f, -0.005f, 0.41f, -0.030f); body.cubicTo(0.33f, -0.135f, 0.10f, -0.150f, -0.02f, -0.130f)
        body.quadTo(-0.08f, -0.235f, -0.19f, -0.250f); body.quadTo(-0.14f, -0.170f, -0.15f, -0.105f); body.cubicTo(-0.28f, -0.070f, -0.38f, -0.030f, -0.44f, -0.010f)
        body.quadTo(-0.52f, -0.100f, -0.62f, -0.105f); body.quadTo(-0.55f, -0.020f, -0.545f, 0.015f); body.quadTo(-0.57f, 0.070f, -0.63f, 0.110f); body.quadTo(-0.50f, 0.100f, -0.43f, 0.030f)
        body.cubicTo(-0.28f, 0.070f, -0.08f, 0.125f, 0.10f, 0.115f); body.quadTo(0.06f, 0.200f, -0.02f, 0.225f); body.quadTo(0.14f, 0.215f, 0.20f, 0.105f); body.quadTo(0.38f, 0.085f, 0.56f, 0.045f); body.close()
        belly.moveTo(0.50f, 0.045f); belly.cubicTo(0.30f, 0.040f, 0.05f, 0.060f, -0.30f, 0.050f); belly.cubicTo(-0.10f, 0.115f, 0.10f, 0.115f, 0.20f, 0.100f); belly.quadTo(0.38f, 0.080f, 0.50f, 0.045f); belly.close()
    }

    /** p: bir sıçrayışın ilerlemesi; spin: takla atsın mı. */
    fun leap(c: SceneContext, ox: Float, oy: Float, size: Float, dir: Float, p: Float, spin: Boolean, width: Float) {
        val reach = size * 2.5f; val high = size * 1.25f; val k = c.canvas
        if (p > 0f && p < 1f) {
            val slope = atan2(-(high * 4f) * (1f - 2f * p), reach) * 180f / PI.toFloat()
            k.save(); k.clipRect(0f, 0f, width, oy)
            k.translate(ox + dir * reach * (p - 0.5f), oy + size * 0.35f - (high + size * 0.35f) * 4f * p * (1f - p)); k.scale(dir * size, size)
            k.rotate(slope - (if (spin) 360f * sm((p - 0.15f) / 0.7f) else 0f))
            c.fill.color = c.pal.shade(0xFF5E7C96.toInt(), 0.1f); k.drawPath(body, c.fill)
            c.fill.color = c.pal.shade(0xFFD9E4EA.toInt(), 0.1f); k.drawPath(belly, c.fill)
            c.fill.color = 0xFF1B2540.toInt(); k.drawCircle(0.36f, -0.022f, 0.014f, c.fill); k.restore()
        }
        splash(c, ox - dir * reach * 0.45f, oy, (p - 0.02f) / 0.42f, size * 0.7f); splash(c, ox + dir * reach * 0.45f, oy, (p - 0.90f) / 0.42f, size * 0.9f)
    }
}

/** Suya giriş/çıkış sıçraması. */
fun splash(c: SceneContext, x: Float, y: Float, p: Float, size: Float) {
    if (p <= 0f || p >= 1f) return
    val foam = c.pal.shade(0xFFF4FAFC.toInt(), 0f)
    c.fill.color = withAlpha(foam, (1f - p) * 0.9f)
    for (i in -4..4) { val h = size * (1f - i * i / 26f); c.canvas.drawCircle(x + i * size * 0.17f * (0.5f + p), y - h * 3.6f * p * (1f - p), size * 0.075f * (1f - 0.5f * p), c.fill) }
    c.stroke.color = withAlpha(foam, (1f - p) * 0.7f); c.stroke.strokeWidth = size * 0.05f
    c.canvas.drawOval(x - size * (0.3f + p), y - size * 0.11f * (0.4f + p), x + size * (0.3f + p), y + size * 0.11f * (0.4f + p), c.stroke)
}

/** Yerde yem arayan güvercin. */
class Pigeon {
    private val body = Path(); private val wing = Path(); private val head = Path()
    init {
        body.moveTo(-0.62f, -0.30f); body.quadTo(-0.30f, -0.52f, 0.05f, -0.56f); body.quadTo(0.34f, -0.54f, 0.34f, -0.34f); body.quadTo(0.26f, -0.12f, -0.05f, -0.14f); body.quadTo(-0.30f, -0.18f, -0.62f, -0.24f); body.close()
        wing.moveTo(-0.44f, -0.30f); wing.quadTo(-0.16f, -0.48f, 0.12f, -0.46f); wing.quadTo(0.10f, -0.22f, -0.12f, -0.22f); wing.close()
        head.addCircle(0.30f, -0.62f, 0.115f, Path.Direction.CW); head.moveTo(0.16f, -0.52f); head.lineTo(0.23f, -0.70f); head.lineTo(0.38f, -0.56f); head.lineTo(0.32f, -0.38f); head.close()
        head.moveTo(0.40f, -0.65f); head.lineTo(0.52f, -0.60f); head.lineTo(0.40f, -0.585f); head.close()
    }
    fun draw(c: SceneContext, x: Float, y: Float, s: Float, dir: Float, phase: Float) {
        val k = c.canvas; val f = c.fill
        val cyc = (c.t * 0.35f + phase) % 1f; val peck = if (cyc < 0.45f) abs(sin(cyc * 28f)) else 0f
        k.save(); k.translate(x, y); k.scale(s * dir, s)
        f.color = CityDetail.shade(c, 0.9f); k.drawOval(-0.45f, -0.03f, 0.35f, 0.04f, f)
        c.stroke.color = c.pal.shade(0xFFC46A5A.toInt(), 0f); c.stroke.strokeWidth = 0.045f; k.drawLine(-0.02f, -0.16f, 0f, 0f, c.stroke); k.drawLine(0.09f, -0.16f, 0.12f, 0f, c.stroke)
        k.rotate(peck * 14f, 0f, -0.2f)
        f.color = c.pal.shade(0xFF8E99A8.toInt(), 0f); k.drawPath(body, f)
        f.color = c.pal.shade(0xFFB7C0CB.toInt(), 0f); k.drawPath(wing, f)
        k.save(); k.rotate(peck * 62f, 0.20f, -0.46f); f.color = c.pal.shade(0xFF5F7280.toInt(), 0f); k.drawPath(head, f); f.color = c.pal.shade(0xFFE8A23C.toInt(), 0f); k.drawCircle(0.33f, -0.64f, 0.024f, f); k.restore()
        k.restore()
    }
}

/** Arkasında pankart çeken küçük pervaneli uçak. */
class BannerPlane {
    private val plane = Path(); private val glass = Path(); private val stripe = Path(); private val cloth = Path()
    init {
        plane.moveTo(0.52f, -0.02f); plane.quadTo(0.50f, -0.12f, 0.30f, -0.14f); plane.lineTo(0.16f, -0.25f); plane.lineTo(-0.06f, -0.25f); plane.lineTo(-0.16f, -0.13f); plane.lineTo(-0.46f, -0.08f)
        plane.lineTo(-0.58f, -0.27f); plane.lineTo(-0.66f, -0.27f); plane.lineTo(-0.60f, 0.0f); plane.quadTo(-0.20f, 0.10f, 0.20f, 0.09f); plane.quadTo(0.48f, 0.08f, 0.52f, -0.02f); plane.close()
        glass.moveTo(0.26f, -0.145f); glass.lineTo(0.14f, -0.225f); glass.lineTo(-0.03f, -0.225f); glass.lineTo(-0.09f, -0.140f); glass.close()
        stripe.moveTo(0.50f, 0.0f); stripe.lineTo(-0.59f, -0.03f); stripe.lineTo(-0.595f, 0.0f); stripe.quadTo(-0.2f, 0.055f, 0.49f, 0.03f); stripe.close()
        stripe.addRoundRect(-0.22f, -0.275f, 0.30f, -0.245f, 0.014f, 0.014f, Path.Direction.CW)
    }
    /** x: uçağın burnu; soldan sağa uçar. Pankartın sol ucu ekrandan çıkınca biter. */
    fun draw(c: SceneContext, x: Float, y0: Float, s: Float, text: String): Float {
        val k = c.canvas; val f = c.fill; val y = y0 + sin(c.t * 0.9f) * s * 0.05f
        f.textSize = s * 0.36f; val bw = text.length * s * 0.205f + s * 0.4f; val bx = x - s * 1.6f
        c.stroke.color = withAlpha(c.pal.shade(0xFF4A4F57.toInt(), 0f), 0.8f); c.stroke.strokeWidth = s * 0.012f; k.drawLine(x - s * 0.6f, y, bx, y, c.stroke)
        cloth.reset(); val n = 14; val hh = s * 0.26f
        fun wy(q: Float) = sin(c.t * 4f + q * 9f) * s * 0.035f * q
        cloth.moveTo(bx, y - hh); for (i in 1..n) { val q = i / n.toFloat(); cloth.lineTo(bx - bw * q, y - hh + wy(q)) }
        for (i in n downTo 0) { val q = i / n.toFloat(); cloth.lineTo(bx - bw * q, y + hh + wy(q)) }; cloth.close()
        f.color = c.pal.shade(0xFFFDF8EC.toInt(), 0f); k.drawPath(cloth, f)
        c.stroke.color = c.pal.shade(0xFFD9534A.toInt(), 0f); c.stroke.strokeWidth = s * 0.03f; k.drawPath(cloth, c.stroke)
        f.color = c.pal.shade(0xFFB23A34.toInt(), 0f); f.textAlign = android.graphics.Paint.Align.CENTER; k.drawText(text, bx - bw / 2, y + s * 0.13f + wy(0.5f), f)
        k.save(); k.translate(x - s * 0.52f, y); k.scale(s, s); k.rotate(sin(c.t * 0.9f + 1f) * 1.5f)
        f.color = c.pal.shade(0xFFF4F1EA.toInt(), 0f); k.drawPath(plane, f)
        f.color = c.pal.shade(0xFFD9534A.toInt(), 0f); k.drawPath(stripe, f)
        f.color = c.pal.shade(0xFF5F7F99.toInt(), 0f); k.drawPath(glass, f)
        f.color = withAlpha(0xFFFFFFFF.toInt(), 0.30f); k.drawOval(0.525f, -0.19f, 0.555f, 0.15f, f)
        k.restore()
        return bx - bw
    }
}

/** Yakından geçen martı; istenirse gagasında simit taşır. */
class BigGull {
    private val body = Path(); private val tail = Path(); private val beak = Path(); private val ring = Path(); private val wing = Path(); private val tip = Path()
    init {
        body.moveTo(0.50f, -0.06f); body.cubicTo(0.44f, -0.17f, 0.28f, -0.16f, 0.20f, -0.10f); body.quadTo(-0.10f, -0.14f, -0.42f, -0.02f); body.quadTo(-0.10f, 0.14f, 0.20f, 0.08f); body.quadTo(0.42f, 0.06f, 0.50f, -0.06f); body.close()
        tail.moveTo(-0.36f, -0.03f); tail.lineTo(-0.62f, -0.06f); tail.lineTo(-0.60f, 0.05f); tail.lineTo(-0.34f, 0.03f); tail.close()
        beak.moveTo(0.47f, -0.11f); beak.lineTo(0.63f, -0.055f); beak.lineTo(0.47f, -0.035f); beak.close()
        ring.addCircle(0.66f, 0.05f, 0.125f, Path.Direction.CW); ring.addCircle(0.66f, 0.05f, 0.058f, Path.Direction.CCW)
    }
    fun draw(c: SceneContext, x: Float, y: Float, s: Float, dir: Float, tilt: Float, flap: Float, simit: Boolean) {
        val k = c.canvas; val f = c.fill
        fun p(q: Path, col: Int) { f.color = c.pal.shade(col, 0f); k.drawPath(q, f) }
        fun wingAt(ox: Float, m: Float) {
            val h = -flap * 0.62f * m
            wing.reset(); wing.moveTo(ox + 0.16f, -0.06f); wing.quadTo(ox + 0.10f, h * 0.75f - 0.05f, ox - 0.16f, h - 0.03f); wing.quadTo(ox - 0.18f, h * 0.45f, ox - 0.20f, -0.01f); wing.close()
            tip.reset(); tip.moveTo(ox - 0.045f, h * 0.86f - 0.04f); tip.lineTo(ox - 0.16f, h - 0.03f); tip.quadTo(ox - 0.175f, h * 0.70f, ox - 0.178f, h * 0.60f); tip.close()
        }
        k.save(); k.translate(x, y); k.scale(s * dir, s); k.rotate(tilt)
        wingAt(0.10f, 0.92f); p(wing, 0xFF9DAAB6.toInt()); p(tip, 0xFF2F353C.toInt())
        if (simit) p(ring, 0xFFB9722F.toInt())
        p(tail, 0xFFE4E8EA.toInt()); p(body, 0xFFF8F8F5.toInt()); p(beak, 0xFFEBA13A.toInt())
        f.color = c.pal.shade(0xFF23262B.toInt(), 0f); k.drawCircle(0.415f, -0.095f, 0.020f, f)
        wingAt(0f, 1f); p(wing, 0xFFBCC7D0.toInt()); p(tip, 0xFF2F353C.toInt())
        k.restore()
    }
}

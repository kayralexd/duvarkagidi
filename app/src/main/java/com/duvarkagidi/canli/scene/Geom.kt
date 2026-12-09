package com.duvarkagidi.canli.scene

import android.graphics.Path
import kotlin.math.abs

/** Ardışık quad eğrilerinden oluşan bir çizgi; kurulumda belirli bir x'teki y'yi bulmak için. */
class QuadChain(maxSegments: Int) {
    private val p = FloatArray(2 + maxSegments * 4)
    private var segs = 0

    fun start(x: Float, y: Float) { p[0] = x; p[1] = y; segs = 0 }

    fun quad(cx: Float, cy: Float, x: Float, y: Float) {
        val k = 2 + segs * 4
        p[k] = cx; p[k + 1] = cy; p[k + 2] = x; p[k + 3] = y
        segs++
    }

    fun appendTo(path: Path, move: Boolean = true) {
        if (move) path.moveTo(p[0], p[1]) else path.lineTo(p[0], p[1])
        for (s in 0 until segs) {
            val k = 2 + s * 4
            path.quadTo(p[k], p[k + 1], p[k + 2], p[k + 3])
        }
    }

    /** x'e en yakın eğri noktasının y'si (yalnızca kurulumda). */
    fun yAt(x: Float): Float {
        var best = p[1]; var bestD = Float.MAX_VALUE
        for (s in 0 until segs) {
            val k = 2 + s * 4
            val x0 = p[k - 2]; val y0 = p[k - 1]
            for (i in 0..40) {
                val u = i / 40f; val m = 1 - u
                val bx = m * m * x0 + 2 * m * u * p[k] + u * u * p[k + 2]
                val d = abs(bx - x)
                if (d < bestD) { bestD = d; best = m * m * y0 + 2 * m * u * p[k + 1] + u * u * p[k + 3] }
            }
        }
        return best
    }
}

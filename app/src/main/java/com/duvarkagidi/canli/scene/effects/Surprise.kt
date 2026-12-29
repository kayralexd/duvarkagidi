package com.duvarkagidi.canli.scene.effects

import com.duvarkagidi.canli.scene.Rand
import com.duvarkagidi.canli.scene.SceneContext

/**
 * Bir sahnenin ara sıra çıkan sürprizlerini zamanlar. Aynı anda tek sürpriz olur,
 * üst üste aynısı gelmez; yağmur, fırtına ve siste başlamaz.
 * [durations] saniye; [whenMask] her sürpriz için DAY, NIGHT ya da ANY.
 */
class Surprise(private val durations: FloatArray, private val whenMask: IntArray, seed: Long,
               private val minGap: Float = 22f, private val maxGap: Float = 60f) {
    private val rand = Rand(seed)
    var id = NONE; private set
    /** 0..1 ilerleme */
    var p = 0f; private set
    /** Hareket yönü: 1 sağa, -1 sola */
    var dir = 1f; private set
    /** Bu tekrara özgü rastgele sayı 0..1 */
    var r = 0f; private set
    val time get() = if (id < 0) 0f else p * durations[id]
    private var last = NONE
    private var wait = rand.range(10f, minGap)

    val count get() = durations.size
    /** Bu ışıkta (gündüz/gece) çıkabilir mi */
    fun fits(i: Int, daylight: Float): Boolean {
        val now = if (daylight < 0.22f) NIGHT else if (daylight > 0.45f) DAY else 0
        return whenMask[i] and now != 0 || whenMask[i] == ANY
    }

    fun start(i: Int) { id = i; p = 0f; dir = if (rand.next() < 0.5f) 1f else -1f; r = rand.next() }

    fun update(c: SceneContext) {
        if (id >= 0) {
            p += c.dt / durations[id]
            if (p >= 1f) { last = id; id = NONE; p = 0f; wait = rand.range(minGap, maxGap) }
            return
        }
        wait -= c.dt
        if (wait > 0f) return
        val b = c.blend
        if (b.rain > 0.3f || b.storm > 0.2f || b.fog > 0.4f || b.snow > 0.5f) { wait = 15f; return }
        val light = c.pal.daylight
        for (k in 0 until 6) {
            val i = (rand.next() * durations.size).toInt().coerceAtMost(durations.size - 1)
            if (fits(i, light) && (i != last || durations.size == 1)) { start(i); return }
        }
        wait = 12f
    }

    /** Baştan ve sondan [f] kadarlık kısımda yumuşak belirme/kaybolma. */
    fun fade(f: Float = 0.08f) = (minOf(p, 1f - p) / f).coerceIn(0f, 1f)

    companion object {
        const val NONE = -1
        const val DAY = 1; const val NIGHT = 2; const val ANY = 3
    }
}

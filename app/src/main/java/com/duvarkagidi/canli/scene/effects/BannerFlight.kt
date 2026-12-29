package com.duvarkagidi.canli.scene.effects

import com.duvarkagidi.canli.scene.Rand
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.Scenery

/** Gündüzleri nadiren (12-35 dakikada bir) pankart çeken küçük bir uçak geçer. */
class BannerFlight {
    private val rand = Rand(2024L); private val plane = BannerPlane()
    private var next = 300f + rand.next() * 420f
    private var x = -1f; private var on = false; private var text = ""; private var last = -1

    fun trigger(c: SceneContext) {
        val hour = c.localMinutes / 60f
        var i = (rand.next() * TEXTS.size).toInt().coerceAtMost(TEXTS.size - 1); if (i == last) i = (i + 1) % TEXTS.size; last = i
        text = if (hour < 10.5f && rand.next() < 0.6f) "Günaydın hocam!" else TEXTS[i]
        x = 0f; on = true
    }

    fun update(c: SceneContext, enabled: Boolean, w: Float) {
        if (on) { x += c.dt * w / 26f; return }
        next -= c.dt
        if (next > 0f) return
        val b = c.blend
        if (!enabled || c.pal.daylight < 0.5f || b.rain > 0.2f || b.storm > 0.1f || b.fog > 0.3f || b.snow > 0.3f) { next = 60f; return }
        next = 720f + rand.next() * 1380f; trigger(c)
    }

    fun draw(c: SceneContext, sc: Scenery) {
        if (!on) return
        val y = sc.skyTopY + maxOf(sc.mountainTopY - sc.skyTopY, sc.height * 0.05f) * 0.30f + sc.minDim * 0.035f
        if (plane.draw(c, x, y, sc.minDim * 0.098f, text) > sc.width) on = false
    }

    private companion object { val TEXTS = arrayOf("Kolay gelsin hocam!", "İyi dersler hocam!", "Bugün harikasınız hocam!", "Bir çay molası hocam?", "İyi ki varsınız hocam!") }
}

package com.duvarkagidi.canli.scene

/** Seçilebilir sahneler. New York ve Londra onaydan sonra eklenecek. */
enum class SceneId(val label: String) {
    NATURE("Doğa manzarası"),
    ISTANBUL("İstanbul Boğazı");

    companion object {
        fun fromOrdinal(i: Int): SceneId = entries.getOrElse(i) { NATURE }
    }
}

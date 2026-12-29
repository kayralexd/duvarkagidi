package com.duvarkagidi.canli.scene

/** Seçilebilir sahneler. */
enum class SceneId(val label: String) {
    NATURE("Doğa manzarası"),
    ISTANBUL("İstanbul Boğazı"),
    NEW_YORK("New York"),
    LONDON("Londra"),
    PARIS("Paris"),
    CAPPADOCIA("Kapadokya"),
    TROPICAL("Tropik Ada");

    companion object {
        fun fromOrdinal(i: Int): SceneId = entries.getOrElse(i) { NATURE }
    }
}

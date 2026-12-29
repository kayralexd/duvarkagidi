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
        /** Kullanıcının seçebildikleri. Kapadokya gizli; kayıtlı sıra numaraları bozulmasın diye enum'dan silinmedi. */
        val selectable: List<SceneId> = entries.filter { it != CAPPADOCIA }

        /** Gizlenmiş bir sahne kayıtlıysa İstanbul'a geçer. */
        fun fromOrdinal(i: Int): SceneId {
            val id = entries.getOrElse(i) { NATURE }
            return if (id in selectable) id else ISTANBUL
        }
    }
}

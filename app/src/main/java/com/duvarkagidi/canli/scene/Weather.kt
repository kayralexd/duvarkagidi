package com.duvarkagidi.canli.scene

/** Sahnenin gösterebileceği hava durumları. Efektleri 4. aşamada çizilecek. */
enum class Weather(val label: String) {
    CLEAR("Açık"),
    PARTLY_CLOUDY("Parçalı bulutlu"),
    CLOUDY("Kapalı"),
    RAIN("Yağmur"),
    STORM("Fırtına"),
    SNOW("Kar"),
    FOG("Sis");

    companion object {
        fun fromOrdinal(i: Int): Weather = entries.getOrElse(i) { CLEAR }
    }
}

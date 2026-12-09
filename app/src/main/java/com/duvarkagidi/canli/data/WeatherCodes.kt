package com.duvarkagidi.canli.data

import com.duvarkagidi.canli.scene.Weather

/** WMO hava kodlarını sahnenin hava durumlarına çevirir. */
object WeatherCodes {
    fun toWeather(code: Int): Weather = when (code) {
        0, 1 -> Weather.CLEAR
        2 -> Weather.PARTLY_CLOUDY
        3 -> Weather.CLOUDY
        45, 48 -> Weather.FOG
        in 51..57, in 61..67, in 80..82 -> Weather.RAIN
        in 71..77, 85, 86 -> Weather.SNOW            // kar yalnızca gerçekten kar yağıyorsa
        95, 96, 99 -> Weather.STORM
        else -> Weather.CLEAR
    }
}

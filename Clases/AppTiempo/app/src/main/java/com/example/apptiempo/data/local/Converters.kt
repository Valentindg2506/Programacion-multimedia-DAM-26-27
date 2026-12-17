package com.example.apptiempo.data.local

import androidx.room.TypeConverter
import kotlinx.serialization.json.Json

/**
 * Room solo sabe guardar tipos simples (números, texto…). Estos conversores le enseñan
 * a guardar la lista de días como un texto JSON y a leerla de vuelta.
 */
class Converters {
    @TypeConverter
    fun daysToJson(days: List<CachedDay>): String = Json.encodeToString(days)

    @TypeConverter
    fun jsonToDays(json: String): List<CachedDay> = Json.decodeFromString(json)
}

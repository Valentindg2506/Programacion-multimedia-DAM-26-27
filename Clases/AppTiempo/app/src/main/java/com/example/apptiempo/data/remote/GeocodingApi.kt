package com.example.apptiempo.data.remote

import com.example.apptiempo.data.remote.dto.GeocodingResponse
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Buscador de ciudades de Open-Meteo (gratis y sin clave).
 * Documentación: https://open-meteo.com/en/docs/geocoding-api
 */
interface GeocodingApi {

    @GET("v1/search")
    suspend fun search(
        @Query("name") name: String,
        @Query("count") count: Int = MAX_RESULTS,
        /** Idioma de los nombres de región y país ("es", "en"…). */
        @Query("language") language: String,
        @Query("format") format: String = "json",
    ): GeocodingResponse

    companion object {
        const val BASE_URL = "https://geocoding-api.open-meteo.com/"
        const val MAX_RESULTS = 5
    }
}

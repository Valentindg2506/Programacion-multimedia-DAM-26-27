package com.example.apptiempo.data.remote.dto

import kotlinx.serialization.Serializable

/*
 * Respuesta del buscador de ciudades. Ejemplo (recortado):
 * { "results": [ { "name": "Valencia", "latitude": 39.47, "longitude": -0.38,
 *                  "admin1": "Comunidad Valenciana", "country": "España" } ] }
 * Si no encuentra nada, la clave "results" no aparece.
 */

@Serializable
data class GeocodingResponse(
    val results: List<GeocodingResultDto> = emptyList(),
)

@Serializable
data class GeocodingResultDto(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    /** Región (comunidad, estado…). No siempre viene. */
    val admin1: String? = null,
    val country: String? = null,
)

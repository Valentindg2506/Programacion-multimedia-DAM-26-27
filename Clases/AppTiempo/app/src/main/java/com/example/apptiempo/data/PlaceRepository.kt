package com.example.apptiempo.data

import com.example.apptiempo.data.model.Place
import com.example.apptiempo.data.remote.GeocodingApi
import com.example.apptiempo.data.remote.withNetworkErrors
import java.util.Locale

/** Busca ciudades por nombre. */
interface PlaceRepository {
    /**
     * @param query texto ya validado por el ViewModel.
     * @return las ciudades encontradas (lista vacía si no hay ninguna).
     * @throws WeatherException si falla la red.
     */
    suspend fun searchPlaces(query: String): List<Place>
}

class OpenMeteoPlaceRepository(
    private val api: GeocodingApi,
) : PlaceRepository {

    override suspend fun searchPlaces(query: String): List<Place> = withNetworkErrors {
        api.search(name = query, language = Locale.getDefault().language)
            .results
            .map { dto ->
                Place(
                    name = dto.name,
                    latitude = dto.latitude,
                    longitude = dto.longitude,
                    region = listOfNotNull(dto.admin1, dto.country).joinToString(", "),
                )
            }
    }
}

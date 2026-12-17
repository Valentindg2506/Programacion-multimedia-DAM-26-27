package com.example.apptiempo.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.apptiempo.data.model.Place
import com.example.apptiempo.data.model.TemperatureUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Preferencias del usuario. */
data class UserPreferences(
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    /** Último lugar elegido (ciudad buscada o «Mi ubicación»), o null si nunca ha elegido ninguno. */
    val lastPlace: Place? = null,
)

/**
 * Guarda las preferencias con DataStore (sustituto moderno de SharedPreferences):
 * - es asíncrono (no bloquea el hilo principal),
 * - avisa de los cambios con un Flow,
 * - escribe de forma atómica (no deja el archivo a medias si la app se cierra).
 */
class UserPreferencesRepository(
    private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val UNIT = stringPreferencesKey("temperature_unit")
        val PLACE_NAME = stringPreferencesKey("last_place_name")
        val PLACE_LATITUDE = doublePreferencesKey("last_place_latitude")
        val PLACE_LONGITUDE = doublePreferencesKey("last_place_longitude")
        val PLACE_REGION = stringPreferencesKey("last_place_region")
        val PLACE_IS_CURRENT_LOCATION = booleanPreferencesKey("last_place_is_current_location")
    }

    /** Las preferencias actuales; emite de nuevo cada vez que cambian. */
    val preferences: Flow<UserPreferences> = dataStore.data
        // Si el archivo no se puede leer, se usan los valores por defecto en vez de cerrar la app.
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs ->
            UserPreferences(
                temperatureUnit = TemperatureUnit.entries
                    .firstOrNull { it.name == prefs[Keys.UNIT] } ?: TemperatureUnit.CELSIUS,
                lastPlace = readPlace(prefs),
            )
        }

    suspend fun setTemperatureUnit(unit: TemperatureUnit) {
        dataStore.edit { it[Keys.UNIT] = unit.name }
    }

    suspend fun setLastPlace(place: Place) {
        dataStore.edit {
            it[Keys.PLACE_NAME] = place.name
            it[Keys.PLACE_LATITUDE] = place.latitude
            it[Keys.PLACE_LONGITUDE] = place.longitude
            it[Keys.PLACE_REGION] = place.region
            it[Keys.PLACE_IS_CURRENT_LOCATION] = place.isCurrentLocation
        }
    }

    private fun readPlace(prefs: Preferences): Place? {
        // Sin coordenadas no hay lugar guardado.
        val latitude = prefs[Keys.PLACE_LATITUDE] ?: return null
        val longitude = prefs[Keys.PLACE_LONGITUDE] ?: return null
        return Place(
            name = prefs[Keys.PLACE_NAME].orEmpty(),
            latitude = latitude,
            longitude = longitude,
            region = prefs[Keys.PLACE_REGION].orEmpty(),
            isCurrentLocation = prefs[Keys.PLACE_IS_CURRENT_LOCATION] ?: false,
        )
    }
}

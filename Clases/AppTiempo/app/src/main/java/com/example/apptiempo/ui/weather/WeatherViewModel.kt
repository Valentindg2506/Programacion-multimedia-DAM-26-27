package com.example.apptiempo.ui.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.apptiempo.WeatherApplication
import com.example.apptiempo.data.PlaceRepository
import com.example.apptiempo.data.WeatherException
import com.example.apptiempo.data.WeatherRepository
import com.example.apptiempo.data.location.LocationException
import com.example.apptiempo.data.location.LocationProvider
import com.example.apptiempo.data.model.Place
import com.example.apptiempo.data.model.TemperatureUnit
import com.example.apptiempo.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Guarda el estado de la pantalla del tiempo.
 * Sobrevive a los cambios de configuración (girar, cambiar idioma), así que el estado no se pierde.
 *
 * No sabe nada de permisos ni de Activities: la UI pide el permiso y avisa al ViewModel del resultado.
 */
class WeatherViewModel(
    private val weatherRepository: WeatherRepository,
    private val placeRepository: PlaceRepository,
    private val locationProvider: LocationProvider,
    private val userPreferences: UserPreferencesRepository,
) : ViewModel() {

    // Privado y mutable dentro; público y de solo lectura fuera.
    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _locationState = MutableStateFlow(LocationUiState())
    val locationState: StateFlow<LocationUiState> = _locationState.asStateFlow()

    /** Unidad elegida (°C/°F), leída de DataStore. Al cambiarla se actualiza la pantalla al momento. */
    val temperatureUnit: StateFlow<TemperatureUnit> = userPreferences.preferences
        .map { it.temperatureUnit }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TemperatureUnit.CELSIUS)

    private var loadJob: Job? = null
    private var searchJob: Job? = null
    private var locationJob: Job? = null

    /** Lugar de la previsión que se muestra. Al reintentar se vuelve a pedir el mismo. */
    private var place: Place = Place.DEFAULT

    init {
        viewModelScope.launch {
            // 1) El lugar: el último que eligió el usuario (DataStore) o, si no hay, Valencia.
            place = userPreferences.preferences.first().lastPlace ?: Place.DEFAULT
            // 2) La última previsión guardada en Room, si es de ese lugar: se ve al instante, sin esperar a la red.
            val cached = weatherRepository.getCachedForecast()
            if (cached != null && cached.place == place) {
                _uiState.value = WeatherUiState.Success(cached)
            }
            // 3) Después se pide la nueva. Si falla, se sigue viendo la guardada.
            loadForecast()
        }
    }

    /**
     * Pide la previsión del lugar actual. Se usa al arrancar, al pulsar «Reintentar» y al pulsar «Actualizar».
     * Siempre pasa primero por «cargando», también al reintentar tras un error.
     */
    fun loadForecast() {
        loadJob?.cancel() // si ya había una petición en curso, se descarta

        // Si ya se ve una previsión de este mismo lugar, se mantiene mientras se actualiza.
        // Si no (primera vez, otro lugar, o venimos de un error), se pasa por «cargando».
        val shown = (_uiState.value as? WeatherUiState.Success)?.forecast?.takeIf { it.place == place }
        _uiState.value = if (shown != null) {
            WeatherUiState.Success(shown, isRefreshing = true)
        } else {
            WeatherUiState.Loading
        }

        loadJob = viewModelScope.launch {
            _uiState.value = try {
                val forecast = weatherRepository.getForecast(place)
                if (forecast.days.isEmpty()) {
                    WeatherUiState.Empty
                } else {
                    WeatherUiState.Success(forecast)
                }
            } catch (e: WeatherException) {
                // Solo se capturan los errores que el repositorio sabe explicar, cada uno con su tipo.
                val error = e.toUiError()
                if (shown != null) {
                    // Sin red pero con previsión guardada: se sigue mostrando, con un aviso.
                    WeatherUiState.Success(shown, refreshError = error.type)
                } else {
                    error
                }
            }
        }
    }

    /** El usuario ha agitado el móvil: se recarga, salvo que ya se esté cargando o actualizando. */
    fun onShake() {
        val state = _uiState.value
        val busy = state == WeatherUiState.Loading || (state is WeatherUiState.Success && state.isRefreshing)
        if (!busy) loadForecast()
    }

    // ---------- Búsqueda de ciudad ----------

    fun onQueryChange(query: String) {
        // Al escribir se borra el error anterior para no mostrar un aviso que ya no aplica.
        _searchState.update { it.copy(query = query, error = null) }
    }

    fun searchCity() {
        val query = _searchState.value.query.trim()
        // Se valida ANTES de llamar a la API.
        val validationError = validateCityQuery(query)
        if (validationError != null) {
            _searchState.update { it.copy(error = validationError, results = emptyList()) }
            return
        }

        searchJob?.cancel()
        _searchState.update { it.copy(isSearching = true, error = null, results = emptyList()) }
        searchJob = viewModelScope.launch {
            try {
                val results = placeRepository.searchPlaces(query)
                _searchState.update {
                    it.copy(
                        isSearching = false,
                        results = results,
                        error = if (results.isEmpty()) SearchError.NO_RESULTS else null,
                    )
                }
            } catch (e: WeatherException) {
                _searchState.update { it.copy(isSearching = false, error = SearchError.NETWORK) }
            }
        }
    }

    /** El usuario ha elegido una ciudad de la lista de resultados. */
    fun onPlaceSelected(selected: Place) {
        _searchState.value = SearchUiState() // limpia el buscador
        _locationState.value = LocationUiState()
        changePlace(selected)
    }

    // ---------- Ubicación ----------

    /** Hay permiso de ubicación (ya estaba concedido o el usuario acaba de aceptarlo). */
    fun onLocationPermissionGranted() {
        locationJob?.cancel()
        _locationState.value = LocationUiState(isLocating = true)
        locationJob = viewModelScope.launch {
            try {
                val current = locationProvider.getCurrentPlace()
                _locationState.value = LocationUiState()
                _searchState.value = SearchUiState()
                changePlace(current)
            } catch (e: LocationException) {
                // Sin posición: se queda la previsión que había y se explica por qué.
                _locationState.value = LocationUiState(message = LocationMessage.UNAVAILABLE)
            }
        }
    }

    /**
     * El usuario ha denegado el permiso. La app sigue funcionando: se mantiene la previsión que había
     * y se le invita a buscar una ciudad.
     * @param permanently true si Android ya no volverá a mostrar el diálogo (denegado dos veces).
     */
    fun onLocationPermissionDenied(permanently: Boolean) {
        _locationState.value = LocationUiState(
            message = if (permanently) {
                LocationMessage.PERMISSION_PERMANENTLY_DENIED
            } else {
                LocationMessage.PERMISSION_DENIED
            },
        )
    }

    /** Cambia el lugar, lo guarda como «última ciudad» en DataStore y pide su previsión. */
    private fun changePlace(newPlace: Place) {
        place = newPlace
        viewModelScope.launch { userPreferences.setLastPlace(newPlace) }
        loadForecast()
    }

    fun onTemperatureUnitChange(unit: TemperatureUnit) {
        viewModelScope.launch { userPreferences.setTemperatureUnit(unit) }
    }

    /** Traduce el error de datos a un error de pantalla. El `when` es exhaustivo: si se añade un caso, no compila. */
    private fun WeatherException.toUiError(): WeatherUiState.Error = when (this) {
        is WeatherException.NoConnection -> WeatherUiState.Error(ErrorType.NO_CONNECTION)
        is WeatherException.Timeout -> WeatherUiState.Error(ErrorType.TIMEOUT)
        is WeatherException.Server -> WeatherUiState.Error(ErrorType.SERVER, httpCode = code)
        is WeatherException.MalformedResponse -> WeatherUiState.Error(ErrorType.MALFORMED_RESPONSE)
        is WeatherException.Network -> WeatherUiState.Error(ErrorType.NETWORK)
    }

    companion object {
        /** Crea el ViewModel con las dependencias del AppContainer. */
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as WeatherApplication).container
                WeatherViewModel(
                    weatherRepository = container.weatherRepository,
                    placeRepository = container.placeRepository,
                    locationProvider = container.locationProvider,
                    userPreferences = container.userPreferencesRepository,
                )
            }
        }
    }
}

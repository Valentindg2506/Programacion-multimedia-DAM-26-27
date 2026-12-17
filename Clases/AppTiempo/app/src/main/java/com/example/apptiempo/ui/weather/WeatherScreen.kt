package com.example.apptiempo.ui.weather

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.apptiempo.R
import com.example.apptiempo.data.fake.FakeData
import com.example.apptiempo.data.model.DailyForecast
import com.example.apptiempo.data.model.Forecast
import com.example.apptiempo.data.model.Place
import com.example.apptiempo.data.model.TemperatureUnit
import com.example.apptiempo.data.model.toUnit
import com.example.apptiempo.ui.sensors.ShakeEffect
import com.example.apptiempo.ui.sensors.hasAccelerometer
import com.example.apptiempo.ui.sensors.rememberPressureHpa
import com.example.apptiempo.ui.theme.AppTiempoTheme
import com.example.apptiempo.work.RainNotifier
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import kotlin.math.roundToInt

/**
 * Pantalla con estado: obtiene el ViewModel, gestiona el permiso de ubicación
 * y le pasa el estado a [WeatherContent].
 */
@Composable
fun WeatherScreen(
    viewModel: WeatherViewModel = viewModel(factory = WeatherViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val locationState by viewModel.locationState.collectAsStateWithLifecycle()
    val temperatureUnit by viewModel.temperatureUnit.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = LocalActivity.current

    // rememberSaveable: si se gira el móvil con el diálogo abierto, sigue abierto.
    var showRationale by rememberSaveable { mutableStateOf(false) }

    // Lanza el diálogo del sistema para pedir el permiso y recibe la respuesta del usuario.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.onLocationPermissionGranted()
        } else {
            // Si tras denegar Android ya no recomienda explicar el permiso, es que no volverá a preguntar:
            // el usuario lo ha denegado dos veces (o marcó «No volver a preguntar»).
            val permanently = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, LOCATION_PERMISSION)
            viewModel.onLocationPermissionDenied(permanently)
        }
    }

    val onUseMyLocation = {
        val alreadyGranted = ContextCompat.checkSelfPermission(context, LOCATION_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED
        when {
            alreadyGranted -> viewModel.onLocationPermissionGranted()
            // Ya sabemos que Android no mostrará el diálogo: no tiene sentido volver a explicarlo.
            locationState.message == LocationMessage.PERMISSION_PERMANENTLY_DENIED ->
                viewModel.onLocationPermissionDenied(permanently = true)
            // Primero se explica para qué lo queremos; el permiso se pide al pulsar «Continuar».
            else -> showRationale = true
        }
    }

    // Al volver a la app (p. ej. desde Ajustes): si el usuario ha activado el permiso allí,
    // se usa su ubicación directamente, que es lo que quería hacer.
    LifecycleResumeEffect(locationState.message) {
        val deniedBefore = locationState.message == LocationMessage.PERMISSION_DENIED ||
            locationState.message == LocationMessage.PERMISSION_PERMANENTLY_DENIED
        val grantedNow = ContextCompat.checkSelfPermission(context, LOCATION_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED
        if (deniedBefore && grantedNow) viewModel.onLocationPermissionGranted()
        onPauseOrDispose { }
    }

    // Mensajes breves abajo de la pantalla (p. ej. «no hay app de mapas»).
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val noMapsMessage = stringResource(R.string.no_maps_app)
    val noShareMessage = stringResource(R.string.no_share_app)
    val noSettingsMessage = stringResource(R.string.no_settings_app)
    val showMessage: (String) -> Unit = { message ->
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    // ---------- Agitar para actualizar (acelerómetro) ----------
    val haptics = LocalHapticFeedback.current
    // Desplazamiento horizontal del contenido para la animación de «temblor».
    val shakeOffset = remember { Animatable(0f) }
    ShakeEffect {
        // Feedback inmediato: una vibración corta (háptica del sistema, no necesita el permiso VIBRATE)…
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        // …y el contenido «tiembla» un momento.
        scope.launch {
            shakeOffset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = SHAKE_ANIMATION_MS
                    -SHAKE_ANIMATION_PX at 60
                    SHAKE_ANIMATION_PX at 160
                    -SHAKE_ANIMATION_PX / 2 at 260
                    SHAKE_ANIMATION_PX / 2 at 340
                },
            )
        }
        viewModel.onShake()
    }
    // ---------- Aviso de lluvia: permiso de notificaciones (Android 13+) ----------
    var notificationsEnabled by remember { mutableStateOf(RainNotifier.canNotify(context)) }
    // Al volver a la app (p. ej. desde Ajustes) se comprueba de nuevo.
    LifecycleResumeEffect(Unit) {
        notificationsEnabled = RainNotifier.canNotify(context)
        onPauseOrDispose { }
    }
    val rainAlertsDeniedMessage = stringResource(R.string.rain_alerts_denied)
    val settingsLabel = stringResource(R.string.settings_action)
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationsEnabled = RainNotifier.canNotify(context)
        if (!granted) {
            // Igual que con la ubicación: si Android ya no volverá a preguntar, se ofrece ir a Ajustes.
            val permanently = activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS,
                )
            scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = rainAlertsDeniedMessage,
                    actionLabel = if (permanently) settingsLabel else null,
                )
                if (result == SnackbarResult.ActionPerformed) openAppSettings(context)
            }
        }
    }
    val onEnableRainAlerts = {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            // Hay permiso (o es Android < 13) pero el usuario apagó las notificaciones: solo se activan en Ajustes.
            if (!openAppSettings(context)) showMessage(noSettingsMessage)
        }
    }

    // Opcional: presión del barómetro, si el móvil tiene.
    val pressureHpa = rememberPressureHpa()
    val canShake = hasAccelerometer()

    if (showRationale) {
        LocationRationaleDialog(
            onConfirm = {
                showRationale = false
                permissionLauncher.launch(LOCATION_PERMISSION)
            },
            onDismiss = { showRationale = false },
        )
    }

    WeatherContent(
        uiState = uiState,
        searchState = searchState,
        locationState = locationState,
        onRetry = viewModel::loadForecast,
        onQueryChange = viewModel::onQueryChange,
        onSearch = viewModel::searchCity,
        onPlaceSelected = viewModel::onPlaceSelected,
        onUseMyLocation = onUseMyLocation,
        onOpenSettings = { if (!openAppSettings(context)) showMessage(noSettingsMessage) },
        onShare = { forecast ->
            if (!shareText(context, buildShareText(context, forecast, temperatureUnit))) showMessage(noShareMessage)
        },
        // Si no hay ninguna app de mapas, la app no se cierra: se avisa con un Snackbar.
        onOpenMap = { place -> if (!openInMap(context, place)) showMessage(noMapsMessage) },
        snackbarHostState = snackbarHostState,
        pressureHpa = pressureHpa,
        showShakeHint = canShake,
        contentOffsetX = { shakeOffset.value },
        showRainAlertButton = !notificationsEnabled,
        onEnableRainAlerts = onEnableRainAlerts,
        temperatureUnit = temperatureUnit,
        onTemperatureUnitChange = viewModel::onTemperatureUnitChange,
    )
}

private const val SHAKE_ANIMATION_MS = 400
private const val SHAKE_ANIMATION_PX = 24f

/** Ubicación aproximada: para el tiempo no hace falta la exacta. */
private const val LOCATION_PERMISSION = Manifest.permission.ACCESS_COARSE_LOCATION

/**
 * Pantalla sin estado: solo dibuja lo que recibe. Así se puede previsualizar cada estado.
 */
@Composable
fun WeatherContent(
    uiState: WeatherUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    searchState: SearchUiState = SearchUiState(),
    locationState: LocationUiState = LocationUiState(),
    onQueryChange: (String) -> Unit = {},
    onSearch: () -> Unit = {},
    onPlaceSelected: (Place) -> Unit = {},
    onUseMyLocation: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onShare: (Forecast) -> Unit = {},
    onOpenMap: (Place) -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    pressureHpa: Int? = null,
    showShakeHint: Boolean = false,
    /** Se pasa como función para leer la animación solo al dibujar, sin recomponer toda la pantalla. */
    contentOffsetX: () -> Float = { 0f },
    showRainAlertButton: Boolean = false,
    onEnableRainAlerts: () -> Unit = {},
    temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    onTemperatureUnitChange: (TemperatureUnit) -> Unit = {},
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            PlaceSection(
                searchState = searchState,
                locationState = locationState,
                onQueryChange = onQueryChange,
                onSearch = onSearch,
                onPlaceSelected = onPlaceSelected,
                onUseMyLocation = onUseMyLocation,
                onOpenSettings = onOpenSettings,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer { translationX = contentOffsetX() },
            ) {
                when (uiState) {
                    WeatherUiState.Loading -> LoadingState()
                    is WeatherUiState.Success -> ForecastContent(
                        forecast = uiState.forecast,
                        isRefreshing = uiState.isRefreshing,
                        refreshError = uiState.refreshError,
                        onRefresh = onRetry,
                        onShare = { onShare(uiState.forecast) },
                        onOpenMap = { onOpenMap(uiState.forecast.place) },
                        pressureHpa = pressureHpa,
                        showShakeHint = showShakeHint,
                        showRainAlertButton = showRainAlertButton,
                        onEnableRainAlerts = onEnableRainAlerts,
                        unit = temperatureUnit,
                        onUnitChange = onTemperatureUnitChange,
                    )
                    is WeatherUiState.Error -> MessageState(
                        message = errorMessage(uiState),
                        onRetry = onRetry,
                    )
                    WeatherUiState.Empty -> MessageState(
                        message = stringResource(R.string.empty_forecast),
                        onRetry = onRetry,
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingState() {
    val description = stringResource(R.string.loading_forecast)
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.semantics { contentDescription = description },
        )
        Spacer(Modifier.height(16.dp))
        Text(text = description, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Sirve para el estado de error y para el vacío: un mensaje y el botón «Reintentar». */
@Composable
private fun MessageState(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text(stringResource(R.string.retry))
        }
    }
}

@Composable
private fun ForecastContent(
    forecast: Forecast,
    onRefresh: () -> Unit,
    onShare: () -> Unit,
    onOpenMap: () -> Unit,
    isRefreshing: Boolean = false,
    refreshError: ErrorType? = null,
    pressureHpa: Int? = null,
    showShakeHint: Boolean = false,
    showRainAlertButton: Boolean = false,
    onEnableRainAlerts: () -> Unit = {},
    unit: TemperatureUnit = TemperatureUnit.CELSIUS,
    onUnitChange: (TemperatureUnit) -> Unit = {},
) {
    // Barra fina arriba mientras se pide una previsión más nueva (se sigue viendo la actual).
    if (isRefreshing) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    // LazyColumn: si el móvil está en horizontal y no cabe, se puede desplazar.
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Sin red: se ve la previsión guardada en Room, con un aviso y la opción de reintentar.
        if (refreshError != null) {
            item { OfflineBanner(updatedAt = forecast.updatedAt, onRetry = onRefresh) }
        }
        item { CurrentWeatherHeader(forecast, pressureHpa, unit, onUnitChange) }
        item {
            Text(
                text = stringResource(R.string.next_days),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        itemsIndexed(forecast.days) { index, day ->
            DayRow(day = day, isToday = index == 0, unit = unit)
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(onClick = onShare, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.share))
                }
                OutlinedButton(onClick = onOpenMap, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.open_in_map))
                }
            }
        }
        // Solo si aún no puede avisar: el permiso se pide al pulsar, cuando el usuario quiere el aviso.
        if (showRainAlertButton) {
            item {
                TextButton(onClick = onEnableRainAlerts, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.enable_rain_alerts))
                }
            }
        }
        item {
            TextButton(
                onClick = onRefresh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.refresh))
            }
        }
        if (showShakeHint) {
            item {
                Text(
                    text = stringResource(R.string.shake_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item {
            // Open-Meteo pide citar la fuente (licencia CC BY 4.0).
            Text(
                text = stringResource(R.string.data_source),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun CurrentWeatherHeader(
    forecast: Forecast,
    pressureHpa: Int?,
    unit: TemperatureUnit,
    onUnitChange: (TemperatureUnit) -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                // La ubicación del usuario no tiene nombre (Open-Meteo no hace geocodificación inversa).
                text = if (forecast.place.isCurrentLocation) {
                    stringResource(R.string.my_location)
                } else {
                    forecast.place.name
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            UnitSelector(unit = unit, onUnitChange = onUnitChange)
        }
        if (forecast.place.region.isNotEmpty()) {
            Text(
                text = forecast.place.region,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.temperature_degrees, forecast.current.temperature.toUnit(unit)),
                fontSize = 72.sp,
                fontWeight = FontWeight.Bold,
            )
            WeatherIcon(
                condition = forecast.current.condition,
                modifier = Modifier.size(96.dp),
            )
        }
        Text(
            text = stringResource(forecast.current.condition.labelRes()),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.updated_at, formatUpdatedAt(forecast.updatedAt)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Presión medida por el barómetro del propio móvil (no viene de la API).
        if (pressureHpa != null) {
            Text(
                text = stringResource(R.string.pressure_hpa, pressureHpa),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DayRow(day: DailyForecast, isToday: Boolean, unit: TemperatureUnit) {
    // Se lee el idioma de la configuración actual: si el usuario lo cambia, el nombre del día se traduce.
    val locale = LocalConfiguration.current.locales[0]
    val dayName = if (isToday) {
        stringResource(R.string.today)
    } else {
        day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
            .removeSuffix(".")
            .replaceFirstChar { it.titlecase(locale) }
    }
    val rain = day.rainProbability
    val isRainy = rain != null && rain >= RAIN_HIGHLIGHT_THRESHOLD

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = dayName,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(64.dp),
            )
            WeatherIcon(
                condition = day.condition,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.width(16.dp))
            Text(
                text = if (rain != null) {
                    stringResource(R.string.rain_probability, rain)
                } else {
                    stringResource(R.string.rain_probability_unknown)
                },
                color = if (isRainy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (isRainy) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.temperature_degrees, day.minTemperature.toUnit(unit)),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.temperature_degrees, day.maxTemperature.toUnit(unit)),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** Selector °C / °F. La elección se guarda en DataStore y se recuerda al volver a abrir la app. */
@Composable
private fun UnitSelector(unit: TemperatureUnit, onUnitChange: (TemperatureUnit) -> Unit) {
    val options = listOf(
        TemperatureUnit.CELSIUS to R.string.unit_celsius,
        TemperatureUnit.FAHRENHEIT to R.string.unit_fahrenheit,
    )
    SingleChoiceSegmentedButtonRow {
        options.forEachIndexed { index, (option, label) ->
            SegmentedButton(
                selected = unit == option,
                onClick = { onUnitChange(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                Text(stringResource(label))
            }
        }
    }
}

/** Aviso de que se está viendo la última previsión guardada porque no se ha podido actualizar. */
@Composable
private fun OfflineBanner(updatedAt: Instant, onRetry: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.offline_showing_saved, formatUpdatedAt(updatedAt)),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }
    }
}

/** «18:45» si es de hoy; si no, fecha y hora cortas («17/12/26, 18:45»), en el idioma del usuario. */
@Composable
private fun formatUpdatedAt(updatedAt: Instant): String {
    val locale = LocalConfiguration.current.locales[0]
    val dateTime = updatedAt.atZone(ZoneId.systemDefault())
    val formatter = if (dateTime.toLocalDate() == LocalDate.now()) {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    } else {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
    }
    return dateTime.format(formatter.withLocale(locale))
}

/** A partir de este porcentaje la probabilidad de lluvia se resalta. */
private const val RAIN_HIGHLIGHT_THRESHOLD = 50

/** Mensaje de cada tipo de error, sacado de strings.xml. */
@Composable
private fun errorMessage(error: WeatherUiState.Error): String = when (error.type) {
    ErrorType.NO_CONNECTION -> stringResource(R.string.error_no_connection)
    ErrorType.TIMEOUT -> stringResource(R.string.error_timeout)
    ErrorType.SERVER -> if (error.httpCode != null) {
        stringResource(R.string.error_server_code, error.httpCode)
    } else {
        stringResource(R.string.error_server)
    }
    ErrorType.MALFORMED_RESPONSE -> stringResource(R.string.error_malformed_response)
    ErrorType.NETWORK -> stringResource(R.string.error_network)
}

// ---------- Previews: los cuatro estados en Android Studio, sin ejecutar la app ----------

@Preview(showBackground = true, name = "Cargando")
@Composable
private fun LoadingPreview() {
    AppTiempoTheme { WeatherContent(WeatherUiState.Loading, onRetry = {}) }
}

@Preview(showBackground = true, name = "Éxito")
@Composable
private fun SuccessPreview() {
    AppTiempoTheme { WeatherContent(
            WeatherUiState.Success(FakeData.forecast()),
            onRetry = {},
            pressureHpa = 1013,
            showShakeHint = true,
        ) }
}

@Preview(showBackground = true, name = "Error: sin conexión")
@Composable
private fun ErrorPreview() {
    AppTiempoTheme { WeatherContent(WeatherUiState.Error(ErrorType.NO_CONNECTION), onRetry = {}) }
}

@Preview(showBackground = true, name = "Error: servidor")
@Composable
private fun ServerErrorPreview() {
    AppTiempoTheme { WeatherContent(WeatherUiState.Error(ErrorType.SERVER, httpCode = 503), onRetry = {}) }
}

@Preview(showBackground = true, name = "Vacío", locale = "en")
@Composable
private fun EmptyPreview() {
    AppTiempoTheme { WeatherContent(WeatherUiState.Empty, onRetry = {}) }
}

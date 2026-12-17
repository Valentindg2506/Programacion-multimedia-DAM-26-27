package com.example.apptiempo.ui.weather

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.net.toUri
import com.example.apptiempo.R
import com.example.apptiempo.data.model.Forecast
import com.example.apptiempo.data.model.Place
import com.example.apptiempo.data.model.TemperatureUnit
import com.example.apptiempo.data.model.toUnit
import java.util.Locale

/*
 * Intents para conectar la app con otras apps del móvil.
 * Todos son IMPLÍCITOS: decimos QUÉ queremos hacer (enviar texto, ver un lugar, ver ajustes)
 * y Android busca qué app puede hacerlo. Uno explícito nombra la clase exacta que debe abrirse
 * (lo usaremos en el paso 7 para que la notificación abra nuestra MainActivity).
 */

/**
 * Texto que se comparte: el resumen de hoy. Sale de strings.xml con argumentos, así se traduce.
 * Solo lleva lo necesario (lugar y tiempo), nunca las coordenadas.
 */
fun buildShareText(context: Context, forecast: Forecast, unit: TemperatureUnit): String {
    val res = context.resources
    val placeName = placeDisplayName(context, forecast.place)
    val today = forecast.days.firstOrNull()
    val condition = res.getString(forecast.current.condition.labelRes())
    // En el texto compartido se escribe la unidad («18 °C»): quien lo lee no ve el selector de la app.
    fun temp(celsius: Double): String = formatTemperatureWithUnit(context, celsius, unit)
    val now = temp(forecast.current.temperature)

    if (today == null) return res.getString(R.string.share_text_now_only, placeName, condition, now)

    val max = temp(today.maxTemperature)
    val min = temp(today.minTemperature)
    return if (today.rainProbability != null) {
        res.getString(R.string.share_text, placeName, condition, now, max, min, today.rainProbability)
    } else {
        res.getString(R.string.share_text_no_rain, placeName, condition, now, max, min)
    }
}

/**
 * Abre el selector de apps del sistema (WhatsApp, Gmail, Telegram…) para enviar [text].
 * ACTION_SEND siempre tiene al menos una app que lo atiende, pero se protege igual.
 */
fun shareText(context: Context, text: String): Boolean {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    // createChooser: muestra siempre el selector, aunque el usuario tenga una app «por defecto».
    val chooser = Intent.createChooser(send, context.getString(R.string.share_chooser_title))
    return context.startSafely(chooser)
}

/**
 * Abre el lugar en la app de mapas que tenga el usuario (Google Maps, OsmAnd, Waze…), con un URI `geo:`.
 * @return false si no hay ninguna app que sepa abrir mapas.
 */
fun openInMap(context: Context, place: Place): Boolean {
    // Locale.ROOT: los decimales con punto. Con el idioma español saldría "39,47" y el URI no valdría.
    val lat = String.format(Locale.ROOT, "%.4f", place.latitude)
    val lon = String.format(Locale.ROOT, "%.4f", place.longitude)
    val label = Uri.encode(placeDisplayName(context, place))
    // geo:0,0?q=lat,lon(etiqueta): pone una chincheta con nombre en esas coordenadas.
    val uri = "geo:0,0?q=$lat,$lon($label)".toUri()
    return context.startSafely(Intent(Intent.ACTION_VIEW, uri))
}

/** Abre la pantalla de ajustes de ESTA app, donde el usuario puede activar el permiso de ubicación. */
fun openAppSettings(context: Context): Boolean {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    )
    return context.startSafely(intent)
}

/** «18 °C» o «64 °F». */
fun formatTemperatureWithUnit(context: Context, celsius: Double, unit: TemperatureUnit): String =
    context.getString(
        when (unit) {
            TemperatureUnit.CELSIUS -> R.string.temperature_celsius
            TemperatureUnit.FAHRENHEIT -> R.string.temperature_fahrenheit
        },
        celsius.toUnit(unit),
    )

/** Nombre visible del lugar: «Mi ubicación» (traducido) o el nombre de la ciudad. */
fun placeDisplayName(context: Context, place: Place): String =
    if (place.isCurrentLocation) context.getString(R.string.my_location) else place.name

/**
 * startActivity lanza ActivityNotFoundException si ninguna app puede atender el intent
 * (p. ej. no hay app de mapas). Se captura para que la app no se cierre.
 */
private fun Context.startSafely(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (e: ActivityNotFoundException) {
    false
}

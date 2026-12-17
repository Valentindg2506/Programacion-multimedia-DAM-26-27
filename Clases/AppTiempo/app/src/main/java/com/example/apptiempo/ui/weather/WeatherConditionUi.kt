package com.example.apptiempo.ui.weather

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.apptiempo.R
import com.example.apptiempo.data.model.WeatherCondition
import com.example.apptiempo.ui.theme.AppTiempoTheme
import com.example.apptiempo.ui.theme.CloudDark
import com.example.apptiempo.ui.theme.CloudLight
import com.example.apptiempo.ui.theme.FogGrey
import com.example.apptiempo.ui.theme.SunYellow

/** Texto de cada estado del cielo (en strings.xml, traducido). */
@StringRes
fun WeatherCondition.labelRes(): Int = when (this) {
    WeatherCondition.CLEAR -> R.string.condition_clear
    WeatherCondition.PARTLY_CLOUDY -> R.string.condition_partly_cloudy
    WeatherCondition.CLOUDY -> R.string.condition_cloudy
    WeatherCondition.FOG -> R.string.condition_fog
    WeatherCondition.DRIZZLE -> R.string.condition_drizzle
    WeatherCondition.RAIN -> R.string.condition_rain
    WeatherCondition.SNOW -> R.string.condition_snow
    WeatherCondition.STORM -> R.string.condition_storm
}

/**
 * Icono propio de cada estado del cielo, dibujado con Canvas (sin imágenes ni librerías de iconos).
 * Se dibuja en un cuadrado: todas las medidas son fracciones del lado.
 */
@Composable
fun WeatherIcon(
    condition: WeatherCondition,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(condition.labelRes())
    val cloud = if (isSystemInDarkTheme()) CloudDark else CloudLight
    val rain = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier.semantics { contentDescription = description }) {
        val s = size.minDimension
        when (condition) {
            WeatherCondition.CLEAR -> drawSun(Offset(s * 0.5f, s * 0.5f), s * 0.40f)
            WeatherCondition.PARTLY_CLOUDY -> {
                drawSun(Offset(s * 0.62f, s * 0.38f), s * 0.30f)
                drawCloud(cloud, left = s * 0.04f, top = s * 0.40f, width = s * 0.78f)
            }
            WeatherCondition.CLOUDY -> drawCloud(cloud, left = s * 0.08f, top = s * 0.25f, width = s * 0.84f)
            WeatherCondition.FOG -> drawFog(s)
            WeatherCondition.DRIZZLE -> {
                drawCloud(cloud, left = s * 0.08f, top = s * 0.12f, width = s * 0.84f)
                drawDrops(rain, s, length = 0.06f)
            }
            WeatherCondition.RAIN -> {
                drawCloud(cloud, left = s * 0.08f, top = s * 0.12f, width = s * 0.84f)
                drawDrops(rain, s, length = 0.16f)
            }
            WeatherCondition.SNOW -> {
                drawCloud(cloud, left = s * 0.08f, top = s * 0.12f, width = s * 0.84f)
                drawFlakes(rain, s)
            }
            WeatherCondition.STORM -> {
                drawCloud(cloud, left = s * 0.08f, top = s * 0.12f, width = s * 0.84f)
                drawBolt(s)
            }
        }
    }
}

private fun DrawScope.drawSun(center: Offset, radius: Float) {
    drawCircle(color = SunYellow, radius = radius, center = center)
}

/** Nube: una base redondeada y dos círculos encima. Ocupa `width` de ancho y ~0.6·width de alto. */
private fun DrawScope.drawCloud(color: Color, left: Float, top: Float, width: Float) {
    val w = width
    drawRoundRect(
        color = color,
        topLeft = Offset(left, top + w * 0.30f),
        size = Size(w, w * 0.30f),
        cornerRadius = CornerRadius(w * 0.15f),
    )
    drawCircle(color, radius = w * 0.20f, center = Offset(left + w * 0.32f, top + w * 0.32f))
    drawCircle(color, radius = w * 0.25f, center = Offset(left + w * 0.62f, top + w * 0.26f))
}

/** Gotas: tres trazos inclinados bajo la nube. Más largos = más lluvia. */
private fun DrawScope.drawDrops(color: Color, s: Float, length: Float) {
    listOf(0.30f, 0.50f, 0.70f).forEach { x ->
        val start = Offset(s * x, s * 0.70f)
        drawLine(
            color = color,
            start = start,
            end = Offset(start.x - s * length * 0.4f, start.y + s * length),
            strokeWidth = s * 0.05f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawFlakes(color: Color, s: Float) {
    listOf(0.28f to 0.76f, 0.50f to 0.86f, 0.72f to 0.76f).forEach { (x, y) ->
        drawCircle(color, radius = s * 0.05f, center = Offset(s * x, s * y))
    }
}

private fun DrawScope.drawBolt(s: Float) {
    val bolt = Path().apply {
        moveTo(s * 0.55f, s * 0.62f)
        lineTo(s * 0.40f, s * 0.82f)
        lineTo(s * 0.52f, s * 0.82f)
        lineTo(s * 0.45f, s * 0.98f)
        lineTo(s * 0.64f, s * 0.74f)
        lineTo(s * 0.52f, s * 0.74f)
        close()
    }
    drawPath(bolt, color = SunYellow)
}

/** Niebla: tres franjas horizontales. */
private fun DrawScope.drawFog(s: Float) {
    listOf(0.32f to 0.80f, 0.50f to 0.64f, 0.68f to 0.80f).forEachIndexed { i, (y, w) ->
        val x = if (i == 1) s * 0.26f else s * 0.10f
        drawLine(
            color = FogGrey,
            start = Offset(x, s * y),
            end = Offset(x + s * w, s * y),
            strokeWidth = s * 0.08f,
            cap = StrokeCap.Round,
        )
    }
}

@Preview(showBackground = true, name = "Iconos")
@Composable
private fun WeatherIconsPreview() {
    AppTiempoTheme {
        Row {
            WeatherCondition.entries.forEach { WeatherIcon(it, Modifier.size(48.dp)) }
        }
    }
}

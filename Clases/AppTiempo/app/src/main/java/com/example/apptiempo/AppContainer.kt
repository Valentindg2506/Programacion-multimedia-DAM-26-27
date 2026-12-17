package com.example.apptiempo

import com.example.apptiempo.data.WeatherRepository
import com.example.apptiempo.data.fake.FakeWeatherRepository

/**
 * Inyección de dependencias manual: aquí se crean las piezas compartidas de la app
 * (una sola instancia de cada una) y los ViewModels las piden desde aquí.
 */
class AppContainer {
    val weatherRepository: WeatherRepository = FakeWeatherRepository()
}

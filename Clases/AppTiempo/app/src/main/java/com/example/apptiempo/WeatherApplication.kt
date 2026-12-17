package com.example.apptiempo

import android.app.Application

/** Se crea una vez al arrancar el proceso; guarda el contenedor de dependencias. */
class WeatherApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

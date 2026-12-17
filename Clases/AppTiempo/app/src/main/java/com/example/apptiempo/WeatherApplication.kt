package com.example.apptiempo

import android.app.Application
import com.example.apptiempo.work.RainCheckWorker
import com.example.apptiempo.work.RainNotifier

/** Se crea una vez al arrancar el proceso; guarda el contenedor de dependencias. */
class WeatherApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        RainNotifier.createChannel(this)
        // Se llama en cada arranque, pero con KEEP solo se programa la primera vez.
        RainCheckWorker.schedule(this)
    }
}

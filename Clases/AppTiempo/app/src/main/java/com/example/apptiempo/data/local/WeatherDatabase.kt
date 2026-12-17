package com.example.apptiempo.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Base de datos SQLite de la app, gestionada por Room.
 *
 * version: si mañana cambian las tablas, hay que subirla y escribir una migración.
 * exportSchema = false: no guardamos el esquema en un JSON (solo hace falta al tener migraciones).
 */
@Database(
    entities = [CachedForecastEntity::class, RainAlertEntity::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class WeatherDatabase : RoomDatabase() {

    abstract fun weatherDao(): WeatherDao

    companion object {
        fun create(context: Context): WeatherDatabase =
            Room.databaseBuilder(context, WeatherDatabase::class.java, "weather.db").build()
    }
}

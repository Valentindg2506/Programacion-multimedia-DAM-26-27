package com.example.apptiempo.work

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.apptiempo.MainActivity
import com.example.apptiempo.R
import com.example.apptiempo.data.model.Place
import com.example.apptiempo.ui.weather.placeDisplayName

/** Crea el canal y muestra la notificación de lluvia. */
object RainNotifier {

    private const val CHANNEL_ID = "rain_alerts"
    private const val NOTIFICATION_ID = 1

    /**
     * Canal de notificaciones (obligatorio desde Android 8). El usuario puede silenciarlo
     * o desactivarlo por separado en los ajustes de la app. Crearlo varias veces no hace nada.
     */
    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.rain_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.rain_channel_description)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /**
     * Muestra «Mañana lloverá (80 %)». Al tocarla se abre la app.
     * @return false si no se ha podido mostrar (sin permiso o notificaciones desactivadas).
     */
    // El permiso POST_NOTIFICATIONS se comprueba en canNotify(); lint no lo ve por estar en otra función.
    @SuppressLint("MissingPermission")
    fun show(context: Context, place: Place, rainProbability: Int): Boolean {
        if (!canNotify(context)) return false

        // Intent EXPLÍCITO: nombra la clase exacta (MainActivity), así solo puede abrir nuestra app.
        val openApp = Intent(context, MainActivity::class.java).apply {
            // Si la app ya estaba abierta, se reutiliza esa pantalla en vez de abrir otra encima.
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        // PendingIntent: permiso para que el sistema lance ese intent «en nombre de» la app más tarde.
        // FLAG_IMMUTABLE: nadie más puede cambiar el intent (obligatorio desde Android 12).
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openApp,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_rain)
            .setContentTitle(context.getString(R.string.rain_notification_title, rainProbability))
            .setContentText(
                context.getString(R.string.rain_notification_text, placeDisplayName(context, place)),
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true) // desaparece al tocarla
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        return true
    }

    /**
     * Desde Android 13 hay que tener el permiso POST_NOTIFICATIONS. En versiones anteriores basta
     * con que el usuario no haya desactivado las notificaciones de la app.
     */
    fun canNotify(context: Context): Boolean {
        val permissionOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permissionOk && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
}

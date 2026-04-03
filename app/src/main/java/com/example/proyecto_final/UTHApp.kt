package com.example.proyecto_final

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.example.proyecto_final.utils.ThemeManager
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

class UTHApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        
        // Aplicar el tema (Modo Oscuro/Claro) al iniciar la app
        ThemeManager.applyTheme(this)
        
        // Creamos el canal de notificaciones inmediatamente al arrancar la app
        // Esto es vital para que Android sepa cómo mostrar la alerta push incluso con la pantalla bloqueada.
        createNotificationChannel()

        try {
            val firebaseAppCheck = FirebaseAppCheck.getInstance()
            firebaseAppCheck.installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance()
            )
        } catch (e: Exception) {
            // Logged error
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelId = "uth_share_channel_high"
            val name = "Notificaciones UTH"
            val descriptionText = "Canal para avisos importantes de la institución"
            val importance = NotificationManager.IMPORTANCE_HIGH
            
            val channel = NotificationChannel(channelId, name, importance).apply {
                description = descriptionText
                enableLights(true)
                enableVibration(true)
                // Esto permite que se muestre en la pantalla de bloqueo si el usuario lo tiene permitido en ajustes
                setLockscreenVisibility(android.app.Notification.VISIBILITY_PUBLIC)
            }
            
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}

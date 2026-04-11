package com.example.proyecto_final

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.example.proyecto_final.utils.ThemeManager
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

class UTHApp : Application() {

    companion object {
        const val CHANNEL_ID = "uth_share_channel_high"
        const val CHANNEL_NAME = "Notificaciones UTH"
    }

    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        
        // Aplicar tema (Sistema)
        ThemeManager.applyTheme(this)
        
        // Inicializar servicios
        createNotificationChannel()
        setupFirebaseAppCheck()
    }

    // Configurar canal de notificaciones
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = "Avisos institucionales importantes"
                enableLights(true)
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    // Seguridad de Firebase
    private fun setupFirebaseAppCheck() {
        try {
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance()
            )
        } catch (e: Exception) {
            // Error controlado
        }
    }
}

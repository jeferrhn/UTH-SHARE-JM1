package com.example.proyecto_final.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.example.proyecto_final.R
import com.example.proyecto_final.data.model.NotificationModel
import com.example.proyecto_final.ui.auth.LoginActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MyFirebaseMessagingService : FirebaseMessagingService() {

    private val db = FirebaseFirestore.getInstance()

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        val title = remoteMessage.data["title"] ?: remoteMessage.notification?.title ?: "UTH Share"
        val body = remoteMessage.data["message"] ?: remoteMessage.data["body"] ?: remoteMessage.notification?.body ?: ""
        val imageUrl = remoteMessage.data["image"] ?: remoteMessage.notification?.imageUrl?.toString()

        if (body.isNotEmpty()) {
            showNotification(title, body, imageUrl)
            saveNotificationToFirestore(title, body, imageUrl)
        }
    }

    private fun saveNotificationToFirestore(title: String, message: String, imageUrl: String?) {
        val id = UUID.randomUUID().toString()
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val notification = NotificationModel(id = id, title = title, message = message, imageUrl = imageUrl, timestamp = timestamp)
        db.collection("notifications").document(id).set(notification)
    }

    private fun showNotification(title: String, message: String, imageUrl: String?) {
        val intent = Intent(this, LoginActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE)
        val channelId = "uth_share_channel_high"
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Notificaciones UTH", NotificationManager.IMPORTANCE_HIGH).apply {
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Cargamos el logo local como Bitmap
        val largeIcon = BitmapFactory.decodeResource(resources, R.drawable.uth)

        val notificationBuilder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.uth) // Este saldrá blanco/gris por regla de Android
            .setLargeIcon(largeIcon)    // ESTO hará que se vea el logo a color a la derecha
            .setColor(ContextCompat.getColor(this, R.color.uth_green)) // Tinte verde para el icono pequeño
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)

        if (!imageUrl.isNullOrEmpty()) {
            val bigPicture = getBitmapFromUrl(imageUrl)
            if (bigPicture != null) {
                notificationBuilder.setStyle(NotificationCompat.BigPictureStyle().bigPicture(bigPicture))
            }
        }

        notificationManager.notify(System.currentTimeMillis().toInt(), notificationBuilder.build())
    }

    private fun getBitmapFromUrl(imageUrl: String): Bitmap? {
        return try {
            Glide.with(applicationContext).asBitmap().load(imageUrl).submit().get()
        } catch (e: Exception) { null }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId != null) db.collection("users").document(userId).update("fcmToken", token)
    }
}

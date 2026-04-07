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
import java.util.*
import java.util.concurrent.TimeUnit

class MyFirebaseMessagingService : FirebaseMessagingService() {

    private val db by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }

    companion object {
        private const val TAG = "FCM_SERVICE"
        private const val CHANNEL_ID = "uth_share_channel_high"
        private const val CHANNEL_NAME = "Notificaciones UTH"
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        val data = remoteMessage.data
        val notification = remoteMessage.notification

        val title = data["title"] ?: notification?.title ?: "UTH Share"
        val body = data["message"] ?: data["body"] ?: notification?.body ?: ""
        val imageUrl = data["image"] ?: notification?.imageUrl?.toString()

        if (body.isNotBlank()) {
            showNotification(title, body, imageUrl)
            saveNotificationToFirestore(title, body, imageUrl)
        }
    }

    private fun saveNotificationToFirestore(title: String, message: String, imageUrl: String?) {
        val userId = auth.currentUser?.uid ?: "anonymous"
        val id = UUID.randomUUID().toString()
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        val notification = NotificationModel(
            id = id,
            title = title,
            message = message,
            imageUrl = imageUrl,
            timestamp = timestamp
        )


        db.collection("users").document(userId)
            .collection("notifications")
            .document(id)
            .set(notification)
            .addOnFailureListener { e -> Log.e(TAG, "Error guardando notificación", e) }
    }

    private fun showNotification(title: String, message: String, imageUrl: String?) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel(notificationManager)

        val intent = Intent(this, LoginActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val largeIcon = BitmapFactory.decodeResource(resources, R.drawable.uth)
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.uth)
            .setLargeIcon(largeIcon)
            .setColor(ContextCompat.getColor(this, R.color.uth_green))
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)

        imageUrl?.let { url ->
            getBitmapFromUrl(url)?.let { bitmap ->
                builder.setStyle(NotificationCompat.BigPictureStyle().bigPicture(bitmap))
            }
        }

        notificationManager.notify(System.currentTimeMillis().toInt(), builder.build())
    }

    private fun createNotificationChannel(manager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH).apply {
                    enableLights(true)
                    enableVibration(true)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun getBitmapFromUrl(url: String): Bitmap? = try {
        Glide.with(this)
            .asBitmap()
            .load(url)
            .submit()
            .get(5, TimeUnit.SECONDS)
    } catch (e: Exception) {
        Log.e(TAG, "Error cargando imagen: ${e.message}")
        null
    }

    override fun onNewToken(token: String) {
        auth.currentUser?.uid?.let { userId ->
            db.collection("users").document(userId).update("fcmToken", token)
        }
    }
}

package com.example.proyecto_final.data.model

import com.google.gson.annotations.SerializedName

data class NotificationModel(
    @SerializedName("id") val id: String = "",
    @SerializedName("title") val title: String = "",
    @SerializedName("message") val message: String = "",
    @SerializedName("imageUrl") val imageUrl: String? = null,
    @SerializedName("timestamp") val timestamp: String = ""
)

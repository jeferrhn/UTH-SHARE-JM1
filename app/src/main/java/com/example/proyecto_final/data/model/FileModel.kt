package com.example.proyecto_final.data.model

import com.google.gson.annotations.SerializedName

data class FileModel(
    @SerializedName("id") val id: String = "",
    @SerializedName("fileName") val fileName: String = "",
    @SerializedName("fileUrl") val fileUrl: String = "",
    @SerializedName("type") val type: String = "",
    @SerializedName("userId") val userId: String = "",
    @SerializedName("uploadedBy") val uploadedBy: String = "",
    @SerializedName("groupId") val groupId: String = "",
    @SerializedName("timestamp") val timestamp: String = ""
)

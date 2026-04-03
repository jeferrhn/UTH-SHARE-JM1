package com.example.proyecto_final.data.model

import com.google.gson.annotations.SerializedName

data class BasicResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String
)
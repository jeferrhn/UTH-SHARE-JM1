package com.example.proyecto_final.data.model

import com.google.gson.annotations.SerializedName

data class LoginResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("user") val user: UserModel? = null,
    @SerializedName("message") val message: String? = null
)
package com.example.proyecto_final.data.model

import com.google.gson.annotations.SerializedName

data class UserModel(
    @SerializedName("id") val id: String = "",
    @SerializedName("name") val name: String = "",
    @SerializedName("email") val email: String = "",
    @SerializedName("password") val password: String = "",
    @SerializedName("profileImageUrl") val profileImageUrl: String = "default",
    @SerializedName("role") val role: String = "STUDENT",
    @SerializedName("groupId") val groupId: String? = null,
    @SerializedName("career") val career: String = "",
    @SerializedName("birthDate") val birthDate: String = "",
    @SerializedName("phone") val phone: String = ""
) {
    fun isComplete(): Boolean {
        return career.isNotEmpty() && phone.isNotEmpty() && birthDate.isNotEmpty()
    }
}

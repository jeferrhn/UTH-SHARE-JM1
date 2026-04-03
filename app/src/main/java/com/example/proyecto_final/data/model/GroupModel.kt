package com.example.proyecto_final.data.model

import com.google.gson.annotations.SerializedName

data class GroupModel(
    @SerializedName("id") val id: String = "",
    @SerializedName("name") val name: String = "",
    @SerializedName("description") val description: String = "",
    @SerializedName("membersCount") val membersCount: Int = 0
)
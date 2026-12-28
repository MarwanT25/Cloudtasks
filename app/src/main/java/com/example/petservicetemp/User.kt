package com.example.petservicetemp

import android.net.Uri

data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val pets: List<PetInfo> = emptyList(),
    val favoriteClinics: List<String> = emptyList()
)

data class PetInfo(
    val petType: String = "",
    val imageUrl: String = ""
)

/** UI-only form model for pet entry; never serialized to Firebase directly. */
data class PetFormItem(
    val petType: String = "",
    val imageUri: Uri? = null
)

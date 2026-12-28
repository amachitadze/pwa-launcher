package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AuthRequest(
    val email: String,
    val password: String,
    val returnSecureToken: Boolean = true
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    val idToken: String,
    val email: String,
    val localId: String,
    val refreshToken: String? = null,
    val expiresIn: String? = null
)

@JsonClass(generateAdapter = true)
data class AccountUpdateRequest(
    val idToken: String,
    val email: String? = null,
    val password: String? = null,
    val returnSecureToken: Boolean = true
)

@JsonClass(generateAdapter = true)
data class PasswordResetRequest(
    val requestType: String = "PASSWORD_RESET",
    val email: String
)

@JsonClass(generateAdapter = true)
data class UserDbAccount(
    val email: String,
    val password: String,
    val localId: String
)

@JsonClass(generateAdapter = true)
data class FirebaseErrorDetails(
    val message: String
)

@JsonClass(generateAdapter = true)
data class FirebaseErrorResponse(
    val error: FirebaseErrorDetails
)

@JsonClass(generateAdapter = true)
data class FirebasePwaApp(
    val title: String,
    val url: String,
    val iconBase64: String?,
    val addedAt: Long,
    val position: Int,
    val isFavorite: Boolean = false,
    val cardSize: String = "1x1",
    val category: String = "ზოგადი"
)

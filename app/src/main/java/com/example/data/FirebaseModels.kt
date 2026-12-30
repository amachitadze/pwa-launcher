package com.example.data

import com.squareup.moshi.Json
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
    val expiresIn: String? = null,
    val displayName: String? = null
)

@JsonClass(generateAdapter = true)
data class IdpRequest(
    val postBody: String,
    val requestUri: String = "http://localhost",
    val returnSecureToken: Boolean = true
)

@JsonClass(generateAdapter = true)
data class AccountUpdateRequest(
    val idToken: String,
    val email: String? = null,
    val password: String? = null,
    val displayName: String? = null,
    val returnSecureToken: Boolean = true
)

@JsonClass(generateAdapter = true)
data class PasswordResetRequest(
    val requestType: String = "PASSWORD_RESET",
    val email: String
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

@JsonClass(generateAdapter = true)
data class AccountUpdateResponse(
    val idToken: String? = null,
    val refreshToken: String? = null,
    val expiresIn: String? = null
)

/** securetoken.googleapis.com answers in snake_case. */
@JsonClass(generateAdapter = true)
data class TokenRefreshResponse(
    @Json(name = "id_token") val idToken: String,
    @Json(name = "refresh_token") val refreshToken: String,
    @Json(name = "expires_in") val expiresIn: String? = null
)

/** Everything stored under users/{uid}. */
@JsonClass(generateAdapter = true)
data class CloudData(
    val apps: List<FirebasePwaApp> = emptyList(),
    val categories: List<String> = emptyList()
)

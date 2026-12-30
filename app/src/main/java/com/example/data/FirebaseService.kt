package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Accounts live only in Firebase Authentication; passwords are never stored by the app.
 * Every database request carries the user's ID token (see database.rules.json).
 */
class FirebaseService(context: Context) {

    companion object {
        private const val IDENTITY_BASE_URL = "https://identitytoolkit.googleapis.com/v1/"
        private const val TOKEN_URL = "https://securetoken.googleapis.com/v1/token"
        private const val PREFS_NAME = "firebase_auth_prefs"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_PROVIDER = "provider"
        private const val GOOGLE = "google.com"
        private const val KEY_ID_TOKEN = "id_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_TOKEN_EXPIRES_AT = "token_expires_at"
        private const val KEY_AUTO_SYNC = "auto_sync"

        const val NOT_CONFIGURED_MESSAGE = "ღრუბლოვანი სინქრონიზაცია ამ ვერსიაში ჯერ არ არის ჩართული"
        private const val OFFLINE_MESSAGE = "ინტერნეტთან კავშირი არ არის"
        private const val RELOGIN_MESSAGE = "უსაფრთხოებისთვის გთხოვთ გამოხვიდეთ და თავიდან შეხვიდეთ სისტემაში"

        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        private val JSON = "application/json; charset=utf-8".toMediaType()
    }

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val apiKey: String = BuildConfig.FIREBASE_WEB_API_KEY.trim()
    private val databaseUrl: String = BuildConfig.FIREBASE_DB_URL.trim().trimEnd('/')

    val isConfigured: Boolean
        get() = apiKey.isNotBlank() && !apiKey.startsWith("MY_") && databaseUrl.startsWith("https://")

    var userEmail: String?
        get() = prefs.getString(KEY_USER_EMAIL, null)
        private set(value) = prefs.edit().putString(KEY_USER_EMAIL, value).apply()

    var userName: String?
        get() = prefs.getString(KEY_USER_NAME, null)
        private set(value) = prefs.edit().putString(KEY_USER_NAME, value).apply()

    /** A Google account has no password of ours to change. */
    val signedInWithPassword: Boolean
        get() = prefs.getString(KEY_PROVIDER, null) != GOOGLE

    private val userId: String?
        get() = prefs.getString(KEY_USER_ID, null)

    val isLoggedIn: Boolean
        get() = isConfigured && !userId.isNullOrBlank() &&
            !prefs.getString(KEY_REFRESH_TOKEN, null).isNullOrBlank()

    /** False until this device and the cloud copy have been reconciled once. */
    var autoSyncEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_SYNC, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_SYNC, value).apply()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    fun logout() {
        prefs.edit().clear().apply()
    }

    fun signUp(email: String, password: String, name: String = "") {
        requireConfigured()
        val trimmedEmail = requireEmail(email)
        val trimmedPass = password.trim()
        if (trimmedPass.length < 6) throw Exception("პაროლი უნდა შეიცავდეს მინიმუმ 6 სიმბოლოს")
        saveSession(authCall("accounts:signUp", trimmedEmail, trimmedPass, "რეგისტრაცია ვერ მოხერხდა"))
        // The account exists by now, so a name that fails to save must not fail the registration
        if (name.isNotBlank()) runCatching { changeName(name) }
    }

    fun changeName(name: String) {
        requireConfigured()
        val trimmed = name.trim()
        updateAccount(
            AccountUpdateRequest(idToken = validIdToken(), displayName = trimmed),
            "სახელის შენახვა ვერ მოხერხდა"
        )
        userName = trimmed
    }

    /** Exchanges the token Google gave the phone for a Firebase session. */
    fun signInWithGoogle(googleIdToken: String) {
        requireConfigured()
        val payload = moshi.adapter(IdpRequest::class.java)
            .toJson(IdpRequest(postBody = "id_token=$googleIdToken&providerId=$GOOGLE"))
        val request = Request.Builder()
            .url("${IDENTITY_BASE_URL}accounts:signInWithIdp?key=$apiKey")
            .post(payload.toRequestBody(JSON))
            .build()
        val fallback = "Google-ით შესვლა ვერ მოხერხდა"
        val auth = execute(request) { code, body ->
            if (code !in 200..299) throw Exception(parseFirebaseAuthError(body, fallback))
            moshi.adapter(AuthResponse::class.java).fromJson(body) ?: throw Exception(fallback)
        }
        saveSession(auth)
        prefs.edit().putString(KEY_PROVIDER, GOOGLE).apply()
    }

    fun signIn(email: String, password: String) {
        requireConfigured()
        saveSession(
            authCall("accounts:signInWithPassword", requireEmail(email), password.trim(), "ავტორიზაცია ვერ მოხერხდა")
        )
    }

    fun changeEmail(newEmail: String, currentPassword: String): String {
        requireConfigured()
        val currentEmail = userEmail ?: throw Exception("ავტორიზაცია აუცილებელია")
        val trimmedNewEmail = newEmail.trim()
        val trimmedPass = currentPassword.trim()

        if (!EMAIL_REGEX.matches(trimmedNewEmail)) throw Exception("არასწორი ახალი ელ-ფოსტის ფორმატი")
        if (trimmedPass.isBlank()) throw Exception("შეიყვანეთ მიმდინარე პაროლი დასადასტურებლად")
        if (trimmedNewEmail.equals(currentEmail, ignoreCase = true)) {
            throw Exception("ახალი ელ-ფოსტა ემთხვევა მიმდინარეს")
        }

        val fresh = authCall("accounts:signInWithPassword", currentEmail, trimmedPass, "ელ-ფოსტის შეცვლა ვერ მოხერხდა")
        updateAccount(
            AccountUpdateRequest(idToken = fresh.idToken, email = trimmedNewEmail),
            "ელ-ფოსტის შეცვლა ვერ მოხერხდა"
        )
        userEmail = trimmedNewEmail
        return trimmedNewEmail
    }

    fun changePassword(currentPassword: String, newPassword: String) {
        requireConfigured()
        val currentEmail = userEmail ?: throw Exception("ავტორიზაცია აუცილებელია")
        val trimmedCurrent = currentPassword.trim()
        val trimmedNew = newPassword.trim()

        if (trimmedCurrent.isBlank()) throw Exception("შეიყვანეთ მიმდინარე პაროლი")
        if (trimmedNew.length < 6) throw Exception("ახალი პაროლი უნდა შეიცავდეს მინიმუმ 6 სიმბოლოს")
        if (trimmedNew == trimmedCurrent) throw Exception("ახალი პაროლი არ უნდა ემთხვეოდეს ძველს")

        val fresh = authCall("accounts:signInWithPassword", currentEmail, trimmedCurrent, "პაროლის შეცვლა ვერ მოხერხდა")
        updateAccount(
            AccountUpdateRequest(idToken = fresh.idToken, password = trimmedNew),
            "პაროლის შეცვლა ვერ მოხერხდა"
        )
    }

    fun sendPasswordResetEmail(email: String) {
        requireConfigured()
        val payload = moshi.adapter(PasswordResetRequest::class.java)
            .toJson(PasswordResetRequest(email = requireEmail(email)))
        val request = Request.Builder()
            .url("${IDENTITY_BASE_URL}accounts:sendOobCode?key=$apiKey")
            .post(payload.toRequestBody(JSON))
            .build()
        execute(request) { code, body ->
            if (code !in 200..299) {
                throw Exception(parseFirebaseAuthError(body, "აღდგენის წერილის გაგზავნა ვერ მოხერხდა"))
            }
        }
    }

    /** Replaces the cloud copy. PATCH writes apps and categories in one atomic request. */
    fun uploadToCloud(data: CloudData) {
        val json = moshi.adapter(CloudData::class.java).toJson(data)
        val request = Request.Builder().url(userDataUrl()).patch(json.toRequestBody(JSON)).build()
        execute(request) { code, _ -> requireDatabaseSuccess(code, "სინქრონიზაცია ვერ მოხერხდა") }
    }

    /** Throws when the answer cannot be read, so a broken response is never mistaken for an empty cloud. */
    fun downloadFromCloud(): CloudData {
        val request = Request.Builder().url(userDataUrl()).get().build()
        return execute(request) { code, body ->
            requireDatabaseSuccess(code, "ღრუბლიდან მონაცემების მიღება ვერ მოხერხდა")
            if (body.isBlank() || body == "null") {
                CloudData()
            } else {
                try {
                    moshi.adapter(CloudData::class.java).fromJson(body)!!
                } catch (e: Exception) {
                    throw Exception("ღრუბელში შენახული მონაცემები ვერ წაიკითხა")
                }
            }
        }
    }

    /** The sealed password vault, exactly as the phone stores it; null when there is none yet. */
    fun downloadVault(): String? {
        val request = Request.Builder().url(userDataUrl("/vault")).get().build()
        return execute(request) { code, body ->
            requireDatabaseSuccess(code, "ღრუბლიდან საცავის მიღება ვერ მოხერხდა")
            body.takeIf { it.isNotBlank() && it != "null" }
        }
    }

    fun uploadVault(json: String) {
        val request = Request.Builder().url(userDataUrl("/vault")).put(json.toRequestBody(JSON)).build()
        execute(request) { code, _ -> requireDatabaseSuccess(code, "საცავის ატვირთვა ვერ მოხერხდა") }
    }

    private fun requireConfigured() {
        if (!isConfigured) throw Exception(NOT_CONFIGURED_MESSAGE)
    }

    private fun requireEmail(email: String): String {
        val trimmed = email.trim()
        if (!EMAIL_REGEX.matches(trimmed)) throw Exception("არასწორი ელ-ფოსტის ფორმატი")
        return trimmed
    }

    private fun <T> execute(request: Request, handle: (Int, String) -> T): T {
        try {
            client.newCall(request).execute().use { response ->
                return handle(response.code, response.body?.string() ?: "")
            }
        } catch (e: IOException) {
            throw Exception(OFFLINE_MESSAGE)
        }
    }

    private fun authCall(endpoint: String, email: String, password: String, fallback: String): AuthResponse {
        val payload = moshi.adapter(AuthRequest::class.java).toJson(AuthRequest(email, password))
        val request = Request.Builder()
            .url("$IDENTITY_BASE_URL$endpoint?key=$apiKey")
            .post(payload.toRequestBody(JSON))
            .build()
        return execute(request) { code, body ->
            if (code !in 200..299) throw Exception(parseFirebaseAuthError(body, fallback))
            moshi.adapter(AuthResponse::class.java).fromJson(body) ?: throw Exception(fallback)
        }
    }

    private fun updateAccount(update: AccountUpdateRequest, fallback: String) {
        val payload = moshi.adapter(AccountUpdateRequest::class.java).toJson(update)
        val request = Request.Builder()
            .url("${IDENTITY_BASE_URL}accounts:update?key=$apiKey")
            .post(payload.toRequestBody(JSON))
            .build()
        execute(request) { code, body ->
            if (code !in 200..299) throw Exception(parseFirebaseAuthError(body, fallback))
            val updated = moshi.adapter(AccountUpdateResponse::class.java).fromJson(body)
            if (updated?.idToken != null && updated.refreshToken != null) {
                saveTokens(updated.idToken, updated.refreshToken, updated.expiresIn)
            }
        }
    }

    private fun saveSession(auth: AuthResponse) {
        val refreshToken = auth.refreshToken ?: throw Exception("ავტორიზაცია ვერ მოხერხდა")
        prefs.edit()
            .clear()
            .putString(KEY_USER_EMAIL, auth.email)
            .putString(KEY_USER_ID, auth.localId)
            .putString(KEY_USER_NAME, auth.displayName?.takeIf { it.isNotBlank() })
            .apply()
        saveTokens(auth.idToken, refreshToken, auth.expiresIn)
    }

    private fun saveTokens(idToken: String, refreshToken: String, expiresIn: String?) {
        val lifetimeSeconds = expiresIn?.toLongOrNull() ?: 3600L
        prefs.edit()
            .putString(KEY_ID_TOKEN, idToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .putLong(KEY_TOKEN_EXPIRES_AT, System.currentTimeMillis() + lifetimeSeconds * 1000)
            .apply()
    }

    /** ID tokens last an hour; refresh one minute early. */
    @Synchronized
    private fun validIdToken(): String {
        val current = prefs.getString(KEY_ID_TOKEN, null)
        if (current != null && System.currentTimeMillis() < prefs.getLong(KEY_TOKEN_EXPIRES_AT, 0) - 60_000) {
            return current
        }
        val refreshToken = prefs.getString(KEY_REFRESH_TOKEN, null) ?: throw Exception(RELOGIN_MESSAGE)
        val request = Request.Builder()
            .url("$TOKEN_URL?key=$apiKey")
            .post(
                FormBody.Builder()
                    .add("grant_type", "refresh_token")
                    .add("refresh_token", refreshToken)
                    .build()
            )
            .build()
        return execute(request) { code, body ->
            if (code !in 200..299) throw Exception(RELOGIN_MESSAGE)
            val refreshed = moshi.adapter(TokenRefreshResponse::class.java).fromJson(body)
                ?: throw Exception(RELOGIN_MESSAGE)
            saveTokens(refreshed.idToken, refreshed.refreshToken, refreshed.expiresIn)
            refreshed.idToken
        }
    }

    private fun userDataUrl(child: String = ""): okhttp3.HttpUrl {
        requireConfigured()
        val uid = userId ?: throw Exception("ავტორიზაცია აუცილებელია სინქრონიზაციისთვის")
        val token = validIdToken()
        return "$databaseUrl/users/$uid$child.json".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("auth", token)
            ?.build()
            ?: throw Exception(NOT_CONFIGURED_MESSAGE)
    }

    private fun requireDatabaseSuccess(code: Int, fallback: String) {
        if (code == 401 || code == 403) throw Exception(RELOGIN_MESSAGE)
        if (code !in 200..299) throw Exception("$fallback (სტატუსი: $code)")
    }

    private fun parseFirebaseAuthError(body: String, fallback: String): String {
        val code = try {
            moshi.adapter(FirebaseErrorResponse::class.java).fromJson(body)?.error?.message
        } catch (e: Exception) {
            null
        } ?: return fallback

        val normalized = code.substringBefore(" :").trim()
        return when {
            normalized == "EMAIL_EXISTS" -> "ეს ელ-ფოსტა უკვე რეგისტრირებულია"
            normalized == "EMAIL_NOT_FOUND" -> "მომხმარებელი ამ ელ-ფოსტით ვერ მოიძებნა"
            normalized == "INVALID_PASSWORD" || normalized == "INVALID_LOGIN_CREDENTIALS" ->
                "ელ-ფოსტა ან პაროლი არასწორია"
            normalized.startsWith("WEAK_PASSWORD") -> "პაროლი უნდა შეიცავდეს მინიმუმ 6 სიმბოლოს"
            normalized == "INVALID_EMAIL" || normalized == "INVALID_NEW_EMAIL" -> "არასწორი ელ-ფოსტის ფორმატი"
            normalized == "OPERATION_NOT_ALLOWED" -> "შესვლა დროებით მიუწვდომელია. სცადეთ მოგვიანებით"
            normalized == "CREDENTIAL_TOO_OLD_LOGIN_AGAIN" ||
                normalized == "TOKEN_EXPIRED" ||
                normalized == "INVALID_ID_TOKEN" -> RELOGIN_MESSAGE
            normalized == "USER_DISABLED" -> "მომხმარებლის ანგარიში დაბლოკილია"
            normalized == "TOO_MANY_ATTEMPTS_TRY_LATER" -> "ძალიან ბევრი მცდელობაა, სცადეთ მოგვიანებით"
            else -> fallback
        }
    }
}

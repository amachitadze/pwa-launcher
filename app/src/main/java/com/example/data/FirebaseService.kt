package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class FirebaseService(context: Context) {

    companion object {
        const val PLACEHOLDER_API_KEY = "MY_FIREBASE_WEB_API_KEY"
        const val DEFAULT_API_KEY = "AIzaSyDummyKeyForPwaHub"
        const val DEFAULT_DB_URL = "https://my-pwa-hub-default-rtdb.europe-west1.firebasedatabase.app/"
        private const val IDENTITY_BASE_URL = "https://identitytoolkit.googleapis.com/v1/"
        private const val PREFS_NAME = "firebase_auth_prefs"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_ID_TOKEN = "id_token"

        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val apiKey: String
        get() = BuildConfig.FIREBASE_WEB_API_KEY.trim()

    var userEmail: String?
        get() = prefs.getString(KEY_USER_EMAIL, null)
        private set(value) = prefs.edit().putString(KEY_USER_EMAIL, value).apply()

    var userId: String?
        get() = prefs.getString(KEY_USER_ID, null)
        private set(value) = prefs.edit().putString(KEY_USER_ID, value).apply()

    var idToken: String?
        get() = prefs.getString(KEY_ID_TOKEN, null)
        private set(value) = prefs.edit().putString(KEY_ID_TOKEN, value).apply()

    val isLoggedIn: Boolean
        get() = !userEmail.isNullOrBlank() && !userId.isNullOrBlank()

    fun hasConfiguredApiKey(): Boolean {
        return apiKey.isNotBlank() &&
            apiKey != DEFAULT_API_KEY &&
            apiKey != PLACEHOLDER_API_KEY
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    fun logout() {
        prefs.edit()
            .remove(KEY_USER_EMAIL)
            .remove(KEY_USER_ID)
            .remove(KEY_ID_TOKEN)
            .apply()
    }

    private fun isValidEmail(email: String): Boolean {
        return EMAIL_REGEX.matches(email.trim())
    }

    private fun sanitizeEmailForDbPath(email: String): String {
        return email.lowercase().trim()
            .replace(".", "_dot_")
            .replace("#", "_hash_")
            .replace("$", "_dollar_")
            .replace("[", "_ob_")
            .replace("]", "_cb_")
            .replace("/", "_slash_")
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
            normalized == "INVALID_EMAIL" || normalized == "INVALID_NEW_EMAIL" ->
                "არასწორი ელ-ფოსტის ფორმატი"
            normalized == "OPERATION_NOT_ALLOWED" ->
                "Firebase Console-ში Email/Password ავტორიზაცია ჩართული არ არის"
            normalized == "EMAIL_CHANGE_NEEDS_VERIFICATION" ->
                "Firebase Console-ში გათიშეთ Email Enumeration Protection ან დაადასტურეთ ახალი ელ-ფოსტა"
            normalized == "CREDENTIAL_TOO_OLD_LOGIN_AGAIN" ||
                normalized == "TOKEN_EXPIRED" ||
                normalized == "INVALID_ID_TOKEN" ->
                "უსაფრთხოებისთვის გთხოვთ გამოხვიდეთ და თავიდან შეხვიდეთ სისტემაში"
            normalized == "USER_DISABLED" -> "მომხმარებლის ანგარიში დაბლოკილია"
            normalized == "TOO_MANY_ATTEMPTS_TRY_LATER" -> "ძალიან ბევრი მცდელობაა, სცადეთ მოგვიანებით"
            normalized.contains("API_KEY_INVALID") -> "Firebase Web API Key არასწორია"
            else -> "$fallback ($normalized)"
        }
    }

    @Throws(Exception::class)
    fun signUp(email: String, password: String): AuthResponse {
        val trimmedEmail = email.trim()
        val trimmedPass = password.trim()
        if (!isValidEmail(trimmedEmail)) {
            throw Exception("არასწორი ელ-ფოსტის ფორმატი")
        }
        if (trimmedPass.length < 6) {
            throw Exception("პაროლი უნდა შეიცავდეს მინიმუმ 6 სიმბოლოს")
        }

        if (hasConfiguredApiKey()) {
            return signUpWithIdentityToolkit(trimmedEmail, trimmedPass)
        }

        val sanitized = sanitizeEmailForDbPath(trimmedEmail)
        val baseUrl = if (DEFAULT_DB_URL.endsWith("/")) DEFAULT_DB_URL else "$DEFAULT_DB_URL/"
        val checkUrl = "${baseUrl}accounts_v2/$sanitized.json"

        val checkRequest = Request.Builder().url(checkUrl).get().build()
        try {
            client.newCall(checkRequest).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (response.isSuccessful && body.isNotBlank() && body != "null") {
                    throw Exception("ეს ელ-ფოსტა უკვე რეგისტრირებულია")
                }
            }
        } catch (e: Exception) {
            if (e.message == "ეს ელ-ფოსტა უკვე რეგისტრირებულია") {
                throw e
            }
            if (e is IOException) {
                throw Exception("ინტერნეტთან კავშირი არ არის")
            }
        }

        val localId = "user_" + java.util.UUID.randomUUID().toString().replace("-", "").take(12)
        val account = UserDbAccount(
            email = trimmedEmail,
            password = trimmedPass,
            localId = localId
        )

        val accountAdapter = moshi.adapter(UserDbAccount::class.java)
        val jsonBody = accountAdapter.toJson(account)
        val mediaType = "application/json; charset=utf-8".toMediaType()

        val registerRequest = Request.Builder()
            .url(checkUrl)
            .put(jsonBody.toRequestBody(mediaType))
            .build()

        try {
            client.newCall(registerRequest).execute().use { response ->
                if (!response.isSuccessful) {
                    throw Exception("რეგისტრაცია ვერ მოხერხდა (სტატუსი: ${response.code})")
                }
            }
        } catch (e: Exception) {
            if (e is IOException) {
                throw Exception("ინტერნეტთან კავშირი არ არის")
            }
            throw e
        }

        userEmail = trimmedEmail
        userId = localId
        idToken = "token_$localId"

        return AuthResponse(
            idToken = idToken!!,
            email = trimmedEmail,
            localId = localId
        )
    }

    @Throws(Exception::class)
    fun signIn(email: String, password: String): AuthResponse {
        val trimmedEmail = email.trim()
        val trimmedPass = password.trim()
        if (!isValidEmail(trimmedEmail)) {
            throw Exception("არასწორი ელ-ფოსტის ფორმატი")
        }

        if (hasConfiguredApiKey()) {
            return signInWithIdentityToolkit(trimmedEmail, trimmedPass)
        }

        val sanitized = sanitizeEmailForDbPath(trimmedEmail)
        val baseUrl = if (DEFAULT_DB_URL.endsWith("/")) DEFAULT_DB_URL else "$DEFAULT_DB_URL/"
        val checkUrl = "${baseUrl}accounts_v2/$sanitized.json"

        val request = Request.Builder().url(checkUrl).get().build()
        var retrievedAccount: UserDbAccount? = null
        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (!response.isSuccessful || body.isBlank() || body == "null") {
                    throw Exception("მომხმარებელი ამ ელ-ფოსტით ვერ მოიძებნა")
                }
                retrievedAccount = moshi.adapter(UserDbAccount::class.java).fromJson(body)
            }
        } catch (e: Exception) {
            if (e.message == "მომხმარებელი ამ ელ-ფოსტით ვერ მოიძებნა") {
                throw e
            }
            if (e is IOException) {
                throw Exception("ინტერნეტთან კავშირი არ არის")
            }
            throw Exception("ავტორიზაცია ვერ მოხერხდა: ${e.localizedMessage}")
        }

        val account = retrievedAccount ?: throw Exception("მომხმარებელი ამ ელ-ფოსტით ვერ მოიძებნა")
        if (account.password != trimmedPass) {
            throw Exception("არასწორი პაროლი")
        }

        userEmail = account.email
        userId = account.localId
        idToken = "token_${account.localId}"

        return AuthResponse(
            idToken = idToken!!,
            email = account.email,
            localId = account.localId
        )
    }

    @Throws(Exception::class)
    fun changeEmail(newEmail: String, currentPassword: String): String {
        val currentEmail = userEmail ?: throw Exception("ავტორიზაცია აუცილებელია")
        val trimmedNewEmail = newEmail.trim()
        val trimmedPass = currentPassword.trim()

        if (!isValidEmail(trimmedNewEmail)) {
            throw Exception("არასწორი ახალი ელ-ფოსტის ფორმატი")
        }
        if (trimmedPass.isBlank()) {
            throw Exception("შეიყვანეთ მიმდინარე პაროლი დასადასტურებლად")
        }
        if (trimmedNewEmail.equals(currentEmail, ignoreCase = true)) {
            throw Exception("ახალი ელ-ფოსტა ემთხვევა მიმდინარეს")
        }

        val currentToken = idToken
        if (hasConfiguredApiKey() && currentToken != null && !currentToken.startsWith("token_")) {
            val freshAuth = signInWithIdentityToolkit(currentEmail, trimmedPass)
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val payload = moshi.adapter(AccountUpdateRequest::class.java).toJson(
                AccountUpdateRequest(
                    idToken = freshAuth.idToken,
                    email = trimmedNewEmail,
                    returnSecureToken = true
                )
            )
            val request = Request.Builder()
                .url("${IDENTITY_BASE_URL}accounts:update?key=$apiKey")
                .post(payload.toRequestBody(mediaType))
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string() ?: ""
                    if (!response.isSuccessful) {
                        throw Exception(parseFirebaseAuthError(body, "ელ-ფოსტის შეცვლა ვერ მოხერხდა"))
                    }
                    val updated = moshi.adapter(AuthResponse::class.java).fromJson(body)
                    userEmail = updated?.email ?: trimmedNewEmail
                    if (updated?.idToken != null) {
                        idToken = updated.idToken
                    }
                    return userEmail!!
                }
            } catch (e: IOException) {
                throw Exception("ინტერნეტთან კავშირი არ არის")
            }
        }

        // RTDB accounts_v2 mode
        val baseUrl = if (DEFAULT_DB_URL.endsWith("/")) DEFAULT_DB_URL else "$DEFAULT_DB_URL/"
        val oldSanitized = sanitizeEmailForDbPath(currentEmail)
        val newSanitized = sanitizeEmailForDbPath(trimmedNewEmail)
        val oldUrl = "${baseUrl}accounts_v2/$oldSanitized.json"
        val newUrl = "${baseUrl}accounts_v2/$newSanitized.json"

        val existingAccount = fetchRtdbAccount(oldUrl)
            ?: throw Exception("მიმდინარე ანგარიში ბაზაში ვერ მოიძებნა")
        if (existingAccount.password != trimmedPass) {
            throw Exception("მიმდინარე პაროლი არასწორია")
        }

        val checkTargetReq = Request.Builder().url(newUrl).get().build()
        try {
            client.newCall(checkTargetReq).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (response.isSuccessful && body.isNotBlank() && body != "null") {
                    throw Exception("ეს ელ-ფოსტა უკვე რეგისტრირებულია")
                }
            }
        } catch (e: IOException) {
            throw Exception("ინტერნეტთან კავშირი არ არის")
        }

        val updatedAccount = existingAccount.copy(email = trimmedNewEmail)
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val jsonBody = moshi.adapter(UserDbAccount::class.java).toJson(updatedAccount)
        val putNewReq = Request.Builder()
            .url(newUrl)
            .put(jsonBody.toRequestBody(mediaType))
            .build()

        try {
            client.newCall(putNewReq).execute().use { response ->
                if (!response.isSuccessful) {
                    throw Exception("ელ-ფოსტის განახლება ვერ მოხერხდა (სტატუსი: ${response.code})")
                }
            }
            val deleteOldReq = Request.Builder().url(oldUrl).delete().build()
            client.newCall(deleteOldReq).execute().close()
        } catch (e: IOException) {
            throw Exception("ინტერნეტთან კავშირი არ არის")
        }

        userEmail = trimmedNewEmail
        return trimmedNewEmail
    }

    @Throws(Exception::class)
    fun changePassword(currentPassword: String, newPassword: String) {
        val currentEmail = userEmail ?: throw Exception("ავტორიზაცია აუცილებელია")
        val trimmedCurrent = currentPassword.trim()
        val trimmedNew = newPassword.trim()

        if (trimmedCurrent.isBlank()) {
            throw Exception("შეიყვანეთ მიმდინარე პაროლი")
        }
        if (trimmedNew.length < 6) {
            throw Exception("ახალი პაროლი უნდა შეიცავდეს მინიმუმ 6 სიმბოლოს")
        }
        if (trimmedNew == trimmedCurrent) {
            throw Exception("ახალი პაროლი არ უნდა ემთხვეოდეს ძველს")
        }

        val currentToken = idToken
        if (hasConfiguredApiKey() && currentToken != null && !currentToken.startsWith("token_")) {
            val freshAuth = signInWithIdentityToolkit(currentEmail, trimmedCurrent)
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val payload = moshi.adapter(AccountUpdateRequest::class.java).toJson(
                AccountUpdateRequest(
                    idToken = freshAuth.idToken,
                    password = trimmedNew,
                    returnSecureToken = true
                )
            )
            val request = Request.Builder()
                .url("${IDENTITY_BASE_URL}accounts:update?key=$apiKey")
                .post(payload.toRequestBody(mediaType))
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string() ?: ""
                    if (!response.isSuccessful) {
                        throw Exception(parseFirebaseAuthError(body, "პაროლის შეცვლა ვერ მოხერხდა"))
                    }
                    val updated = moshi.adapter(AuthResponse::class.java).fromJson(body)
                    if (updated?.idToken != null) {
                        idToken = updated.idToken
                    }
                    return
                }
            } catch (e: IOException) {
                throw Exception("ინტერნეტთან კავშირი არ არის")
            }
        }

        // RTDB accounts_v2 mode
        val baseUrl = if (DEFAULT_DB_URL.endsWith("/")) DEFAULT_DB_URL else "$DEFAULT_DB_URL/"
        val sanitized = sanitizeEmailForDbPath(currentEmail)
        val accountUrl = "${baseUrl}accounts_v2/$sanitized.json"

        val existingAccount = fetchRtdbAccount(accountUrl)
            ?: throw Exception("ანგარიში ბაზაში ვერ მოიძებნა")
        if (existingAccount.password != trimmedCurrent) {
            throw Exception("მიმდინარე პაროლი არასწორია")
        }

        val updatedAccount = existingAccount.copy(password = trimmedNew)
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val jsonBody = moshi.adapter(UserDbAccount::class.java).toJson(updatedAccount)
        val putReq = Request.Builder()
            .url(accountUrl)
            .put(jsonBody.toRequestBody(mediaType))
            .build()

        try {
            client.newCall(putReq).execute().use { response ->
                if (!response.isSuccessful) {
                    throw Exception("პაროლის შეცვლა ვერ მოხერხდა (სტატუსი: ${response.code})")
                }
            }
        } catch (e: IOException) {
            throw Exception("ინტერნეტთან კავშირი არ არის")
        }
    }

    @Throws(Exception::class)
    fun sendPasswordResetEmail(email: String) {
        val trimmedEmail = email.trim()
        if (!isValidEmail(trimmedEmail)) {
            throw Exception("არასწორი ელ-ფოსტის ფორმატი")
        }
        if (!hasConfiguredApiKey()) {
            throw Exception(
                "პაროლის აღდგენის მეილის გასაგზავნად Secrets პანელში დაამატეთ FIREBASE_WEB_API_KEY"
            )
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val payload = moshi.adapter(PasswordResetRequest::class.java).toJson(
            PasswordResetRequest(email = trimmedEmail)
        )
        val request = Request.Builder()
            .url("${IDENTITY_BASE_URL}accounts:sendOobCode?key=$apiKey")
            .post(payload.toRequestBody(mediaType))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    throw Exception(parseFirebaseAuthError(body, "აღდგენის წერილის გაგზავნა ვერ მოხერხდა"))
                }
            }
        } catch (e: IOException) {
            throw Exception("ინტერნეტთან კავშირი არ არის")
        }
    }

    private fun signUpWithIdentityToolkit(email: String, password: String): AuthResponse {
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val payload = moshi.adapter(AuthRequest::class.java).toJson(AuthRequest(email, password))
        val request = Request.Builder()
            .url("${IDENTITY_BASE_URL}accounts:signUp?key=$apiKey")
            .post(payload.toRequestBody(mediaType))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    throw Exception(parseFirebaseAuthError(body, "რეგისტრაცია ვერ მოხერხდა"))
                }
                val auth = moshi.adapter(AuthResponse::class.java).fromJson(body)
                    ?: throw Exception("რეგისტრაციის პასუხი ცარიელია")
                userEmail = auth.email
                userId = auth.localId
                idToken = auth.idToken
                return auth
            }
        } catch (e: IOException) {
            throw Exception("ინტერნეტთან კავშირი არ არის")
        }
    }

    private fun signInWithIdentityToolkit(email: String, password: String): AuthResponse {
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val payload = moshi.adapter(AuthRequest::class.java).toJson(AuthRequest(email, password))
        val request = Request.Builder()
            .url("${IDENTITY_BASE_URL}accounts:signInWithPassword?key=$apiKey")
            .post(payload.toRequestBody(mediaType))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    throw Exception(parseFirebaseAuthError(body, "ავტორიზაცია ვერ მოხერხდა"))
                }
                val auth = moshi.adapter(AuthResponse::class.java).fromJson(body)
                    ?: throw Exception("ავტორიზაციის პასუხი ცარიელია")
                userEmail = auth.email
                userId = auth.localId
                idToken = auth.idToken
                return auth
            }
        } catch (e: IOException) {
            throw Exception("ინტერნეტთან კავშირი არ არის")
        }
    }

    private fun fetchRtdbAccount(url: String): UserDbAccount? {
        val request = Request.Builder().url(url).get().build()
        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (!response.isSuccessful || body.isBlank() || body == "null") {
                    return null
                }
                return moshi.adapter(UserDbAccount::class.java).fromJson(body)
            }
        } catch (e: IOException) {
            throw Exception("ინტერნეტთან კავშირი არ არის")
        }
    }

    @Throws(Exception::class)
    fun syncToCloud(apps: List<PwaApp>) {
        val currentUserId = userId ?: return
        val firebaseApps = apps.map {
            FirebasePwaApp(
                title = it.title,
                url = it.url,
                iconBase64 = it.iconBase64,
                addedAt = it.addedAt,
                position = it.position,
                isFavorite = it.isFavorite,
                cardSize = it.cardSize,
                category = it.category
            )
        }

        val type = Types.newParameterizedType(List::class.java, FirebasePwaApp::class.java)
        val adapter = moshi.adapter<List<FirebasePwaApp>>(type)
        val json = adapter.toJson(firebaseApps)

        val baseUrl = if (DEFAULT_DB_URL.endsWith("/")) DEFAULT_DB_URL else "$DEFAULT_DB_URL/"
        val url = "${baseUrl}users/$currentUserId/apps.json"
        val mediaType = "application/json; charset=utf-8".toMediaType()

        val request = Request.Builder()
            .url(url)
            .put(json.toRequestBody(mediaType))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw Exception("სინქრონიზაცია ვერ მოხერხდა (სტატუსი: ${response.code})")
                }
            }
        } catch (e: java.net.UnknownHostException) {
            throw Exception("ინტერნეტთან კავშირი არ არის")
        } catch (e: Exception) {
            throw Exception("ღრუბელში სინქრონიზაცია ვერ მოხერხდა: ${e.localizedMessage}")
        }
    }

    @Throws(Exception::class)
    fun fetchFromCloud(): List<FirebasePwaApp> {
        val currentUserId = userId ?: return emptyList()
        val baseUrl = if (DEFAULT_DB_URL.endsWith("/")) DEFAULT_DB_URL else "$DEFAULT_DB_URL/"
        val url = "${baseUrl}users/$currentUserId/apps.json"

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw Exception("ვერ მოხერხდა მონაცემების მიღება (სტატუსი: ${response.code})")
                }
                val body = response.body?.string() ?: ""
                if (body.isBlank() || body == "null" || body == "[]" || body == "{}") {
                    return emptyList()
                }

                return try {
                    val type = Types.newParameterizedType(List::class.java, FirebasePwaApp::class.java)
                    val adapter = moshi.adapter<List<FirebasePwaApp>>(type)
                    adapter.fromJson(body) ?: emptyList()
                } catch (e: Exception) {
                    try {
                        val mapType = Types.newParameterizedType(Map::class.java, String::class.java, FirebasePwaApp::class.java)
                        val mapAdapter = moshi.adapter<Map<String, FirebasePwaApp>>(mapType)
                        val map = mapAdapter.fromJson(body)
                        map?.values?.toList() ?: emptyList()
                    } catch (e2: Exception) {
                        emptyList()
                    }
                }
            }
        } catch (e: java.net.UnknownHostException) {
            throw Exception("ინტერნეტთან კავშირი არ არის")
        } catch (e: Exception) {
            throw Exception("ღრუბლიდან მონაცემების მიღება ვერ მოხერხდა: ${e.localizedMessage}")
        }
    }
}

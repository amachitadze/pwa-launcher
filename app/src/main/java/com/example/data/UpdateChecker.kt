package com.example.data

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** A release newer than the installed app. */
data class AppUpdate(
    val versionName: String,
    val notes: String,
    val downloadUrl: String,
    /** The installed version is below the oldest one still supported. */
    val required: Boolean
)

/**
 * Asks GitHub for the newest release. The APK is downloaded by the browser, so the app needs no
 * install permission. Releases are tagged v1.0.N, where N is the versionCode.
 */
class UpdateChecker {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    /** null when the app is current. Throws when GitHub cannot be asked. */
    fun check(installedVersionCode: Long): AppUpdate? {
        val release = JSONObject(get(LATEST_RELEASE))
        val tag = release.getString("tag_name")
        val latest = tag.substringAfterLast('.').toLong()
        if (latest <= installedVersionCode) return null

        val assets = release.getJSONArray("assets")
        val apk = (0 until assets.length())
            .map { assets.getJSONObject(it) }
            .firstOrNull { it.getString("name").endsWith(".apk") }
            ?: return null

        // A missing or broken policy file must never lock anyone out
        val minimum = runCatching { JSONObject(get(POLICY)).getLong("minVersionCode") }.getOrDefault(0L)

        return AppUpdate(
            versionName = tag.removePrefix("v"),
            notes = release.optString("body").trim(),
            downloadUrl = apk.getString("browser_download_url"),
            required = installedVersionCode < minimum && minimum <= latest
        )
    }

    private fun get(url: String): String {
        val request = Request.Builder().url(url).header("User-Agent", "pwa-launcher").build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "HTTP ${response.code}" }
            return response.body!!.string()
        }
    }

    private companion object {
        const val REPO = "amachitadze/pwa-launcher"
        const val LATEST_RELEASE = "https://api.github.com/repos/$REPO/releases/latest"
        const val POLICY = "https://raw.githubusercontent.com/$REPO/main/update.json"
    }
}

package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.net.URL
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

object PwaMetadataFetcher {

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    data class Metadata(
        val title: String,
        val iconBase64: String?
    )

    suspend fun fetchMetadata(urlStr: String): Metadata = withContext(Dispatchers.IO) {
        var cleanUrl = urlStr.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            cleanUrl = "http://$cleanUrl"
        }

        val request = Request.Builder()
            .url(cleanUrl)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/100.0.0.0 Mobile Safari/537.36")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext fallbackMetadata(cleanUrl)
                }

                val html = response.body?.string() ?: ""
                val title = extractTitle(html) ?: getFallbackTitle(cleanUrl)
                val iconUrl = extractIconUrl(html, cleanUrl)

                val iconBase64 = if (iconUrl != null) {
                    fetchIconAsBase64(iconUrl)
                } else {
                    // Try to fetch default favicon
                    val baseUrl = URL(cleanUrl)
                    val defaultFavicon = "${baseUrl.protocol}://${baseUrl.authority}/favicon.ico"
                    fetchIconAsBase64(defaultFavicon)
                }

                Metadata(title, iconBase64)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            fallbackMetadata(cleanUrl)
        }
    }

    private fun extractTitle(html: String): String? {
        val titlePattern = Pattern.compile("<title>(.*?)</title>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL)
        val matcher = titlePattern.matcher(html)
        if (matcher.find()) {
            val titleText = matcher.group(1)?.trim()
            if (!titleText.isNullOrBlank()) {
                // Decode simple HTML entities if any
                return titleText
                    .replace("&amp;", "&")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace("&quot;", "\"")
                    .replace("&apos;", "'")
                    .replace("&#39;", "'")
                    .replace("&nbsp;", " ")
            }
        }
        return null
    }

    private fun extractIconUrl(html: String, baseUrl: String): String? {
        // Find <link rel="icon" ...> or similar
        val linkPattern = Pattern.compile("<link\\s+[^>]*rel=[\"'](apple-touch-icon|shortcut icon|icon)[\"'][^>]*>", Pattern.CASE_INSENSITIVE)
        val matcher = linkPattern.matcher(html)
        var bestHref: String? = null

        while (matcher.find()) {
            val linkTag = matcher.group(0) ?: continue
            val hrefPattern = Pattern.compile("href=[\"'](.*?)[\"\']", Pattern.CASE_INSENSITIVE)
            val hrefMatcher = hrefPattern.matcher(linkTag)
            if (hrefMatcher.find()) {
                val href = hrefMatcher.group(1) ?: continue
                // Standardize URL
                bestHref = resolveAbsoluteUrl(baseUrl, href)
                // Stop if we find apple-touch-icon as it's typically high res
                if (linkTag.lowercase().contains("apple-touch-icon")) {
                    break
                }
            }
        }
        return bestHref
    }

    private fun resolveAbsoluteUrl(baseUrlStr: String, relativeUrlStr: String): String {
        return try {
            val base = URL(baseUrlStr)
            val absolute = URL(base, relativeUrlStr)
            absolute.toString()
        } catch (e: Exception) {
            relativeUrlStr
        }
    }

    private fun fetchIconAsBase64(iconUrl: String): String? {
        val request = Request.Builder().url(iconUrl).build()
        try {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bytes = response.body?.bytes()
                    if (bytes != null && bytes.isNotEmpty()) {
                        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        if (bitmap != null) {
                            val outputStream = ByteArrayOutputStream()
                            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                            val pngBytes = outputStream.toByteArray()
                            return Base64.encodeToString(pngBytes, Base64.DEFAULT)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    private fun getFallbackTitle(urlStr: String): String {
        return try {
            val url = URL(urlStr)
            var host = url.host
            if (host.startsWith("www.")) {
                host = host.substring(4)
            }
            if (url.port != -1) {
                "$host:${url.port}"
            } else {
                host
            }
        } catch (e: Exception) {
            urlStr.removePrefix("http://").removePrefix("https://").substringBefore("/")
        }
    }

    private fun fallbackMetadata(urlStr: String): Metadata {
        return Metadata(
            title = getFallbackTitle(urlStr),
            iconBase64 = null
        )
    }
}

package com.example.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.hostOf
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val SIDE = 600

/**
 * Pictures of the sites for the large cards, taken on this phone by the app itself, so no address
 * is sent to a screenshot service. They stay out of Android's backup.
 */
object SitePreviews {
    /** Raised after every new picture, so cards on screen reload theirs. */
    var version by mutableIntStateOf(0)
        private set

    fun file(context: Context, url: String): File {
        val name = MessageDigest.getInstance("SHA-1").digest(url.toByteArray())
            .joinToString("") { "%02x".format(it) }
        return File(File(context.noBackupFilesDir, "previews"), "$name.jpg")
    }

    /**
     * Takes the top square of what [view] shows, as the picture of the app at [url]. A page that
     * moved to another site or asks for a password is left out, and so is a blank one.
     */
    fun capture(context: Context, view: WebView, url: String) {
        if (hostOf(view.url.orEmpty()) != hostOf(url) || view.width <= 0 || view.height <= 0) return
        view.evaluateJavascript("!!document.querySelector('input[type=password]')") { asksPassword ->
            if (asksPassword == "true") return@evaluateJavascript
            runCatching {
                val side = minOf(view.width, view.height)
                val scale = SIDE.toFloat() / side
                val bitmap = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.RGB_565)
                Canvas(bitmap).apply {
                    drawColor(android.graphics.Color.WHITE)
                    scale(scale, scale)
                    translate(-view.scrollX.toFloat(), -view.scrollY.toFloat())
                    view.draw(this)
                }
                if (!isBlank(bitmap)) {
                    val target = file(context, url)
                    target.parentFile?.mkdirs()
                    target.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 82, it) }
                    version++
                }
            }
        }
    }

    private fun isBlank(bitmap: Bitmap): Boolean {
        val first = bitmap.getPixel(0, 0)
        for (x in 0 until SIDE step 37) {
            for (y in 0 until SIDE step 37) if (bitmap.getPixel(x, y) != first) return false
        }
        return true
    }
}

/** The stored picture of a site, or null while there is none. */
@Composable
fun rememberSitePreview(url: String): ImageBitmap? {
    val context = LocalContext.current
    val version = SitePreviews.version
    val picture by produceState<ImageBitmap?>(null, url, version) {
        value = withContext(Dispatchers.IO) {
            val file = SitePreviews.file(context, url)
            if (file.exists()) BitmapFactory.decodeFile(file.path)?.asImageBitmap() else null
        }
    }
    return picture
}

/**
 * Loads the sites that have no picture yet, one at a time, and photographs them. Place it beneath
 * opaque content: the page has to be laid out to be drawn, but must not be seen.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PreviewMaker(urls: List<String>) {
    val context = LocalContext.current
    // Each address is tried once while this screen lives, so a failing site is not reloaded for ever
    val tried = remember { mutableStateListOf<String>() }
    val url = urls.firstOrNull { it !in tried && !SitePreviews.file(context, it).exists() } ?: return

    key(url) {
        var view by remember { mutableStateOf<WebView?>(null) }
        var loaded by remember { mutableStateOf(false) }

        LaunchedEffect(loaded) {
            // Time for the page to draw itself; give up on one that never finishes
            delay(if (loaded) 2500 else 15000)
            view?.let { SitePreviews.capture(context, it, url) }
            delay(500)
            tried.add(url)
        }

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.allowFileAccess = false
                    isFocusable = false
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(page: WebView?, address: String?) {
                            loaded = true
                        }

                        override fun shouldOverrideUrlLoading(page: WebView?, request: WebResourceRequest?): Boolean =
                            request?.url?.scheme !in listOf("http", "https")
                    }
                    loadUrl(url)
                    view = this
                }
            },
            onRelease = { it.destroy() },
            modifier = Modifier.requiredSize(360.dp)
        )
    }
}

package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.util.Patterns
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.PwaHubMainScreen
import com.example.ui.PwaViewModel
import com.example.ui.theme.MyApplicationTheme

data class SharedLinkPayload(
    val url: String,
    val title: String?,
    val id: Long = System.nanoTime()
)

class MainActivity : ComponentActivity() {
    private var pendingSharedLink by mutableStateOf<SharedLinkPayload?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = AndroidColor.TRANSPARENT
        window.navigationBarColor = AndroidColor.TRANSPARENT

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )

        if (savedInstanceState == null) {
            pendingSharedLink = extractSharedLink(intent)
        }

        setContent {
            MyApplicationTheme {
                val pwaViewModel: PwaViewModel = viewModel()
                PwaHubMainScreen(
                    viewModel = pwaViewModel,
                    pendingSharedLink = pendingSharedLink,
                    onSharedLinkConsumed = { pendingSharedLink = null },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedLink(intent)?.let { payload ->
            pendingSharedLink = payload
        }
    }

    private fun extractSharedLink(intent: Intent?): SharedLinkPayload? {
        if (intent?.action != Intent.ACTION_SEND) return null
        if (intent.type?.startsWith("text/") != true) return null

        val rawText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        val rawSubject = (intent.getStringExtra(Intent.EXTRA_SUBJECT)
            ?: intent.getStringExtra(Intent.EXTRA_TITLE))?.trim()

        val extractedUrl = extractUrlFromText(rawText) ?: rawSubject?.let { extractUrlFromText(it) }
        val finalUrl = extractedUrl ?: rawText.takeIf { it.isNotBlank() && !it.contains(' ') } ?: return null

        val cleanTitle = rawSubject
            ?.takeIf { it.isNotBlank() && !it.equals(finalUrl, ignoreCase = true) && !it.equals(rawText, ignoreCase = true) }
            ?.take(80)

        return SharedLinkPayload(url = finalUrl, title = cleanTitle)
    }

    private fun extractUrlFromText(text: String): String? {
        if (text.isBlank()) return null

        val httpMatch = Regex("""https?://[^\s"'<>]+""", RegexOption.IGNORE_CASE).find(text)
        if (httpMatch != null) {
            return httpMatch.value.trimEnd('.', ',', ';', ')', ']', '!')
        }

        val webMatcher = Patterns.WEB_URL.matcher(text)
        if (webMatcher.find()) {
            return webMatcher.group()?.trimEnd('.', ',', ';', ')', ']', '!')
        }

        return null
    }
}


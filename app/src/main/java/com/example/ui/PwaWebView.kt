package com.example.ui

import com.example.data.VaultEntry
import com.example.data.mayFill
import org.json.JSONObject
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material.icons.filled.Key
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.hypot
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun PwaWebView(
    url: String,
    onClose: () -> Unit,
    startInDesktopMode: Boolean,
    onDesktopModeChange: (Boolean) -> Unit,
    colors: LauncherColors,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    var webView: WebView? by remember { mutableStateOf(null) }
    var isLoading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var currentPageUrl by remember(url) { mutableStateOf(url) }
    var isControlsDimmed by remember(url) { mutableStateOf(false) }

    var failed by remember(url) { mutableStateOf(false) }
    var isMenuOpen by remember { mutableStateOf(false) }
    var isVaultOpen by remember { mutableStateOf(false) }
    val vaultViewModel: VaultViewModel = viewModel()
    var desktopMode by remember(url) { mutableStateOf(startInDesktopMode) }

    // A page's file input opens the system picker; the page must always get an answer
    var fileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        fileCallback?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data))
        fileCallback = null
    }

    val dockAlpha by animateFloatAsState(
        targetValue = if (isControlsDimmed) 0.25f else 1f,
        animationSpec = tween(durationMillis = 220),
        label = "webview_controls_alpha"
    )

    fun syncNavigationState(view: WebView?) {
        canGoBack = view?.canGoBack() == true
        canGoForward = view?.canGoForward() == true
        view?.url?.takeIf { it.isNotBlank() }?.let { currentPageUrl = it }
    }

    // System Back Press handling
    BackHandler {
        if (webView?.canGoBack() == true) {
            webView?.goBack()
        } else {
            onClose()
        }
    }

    if (isVaultOpen) {
        VaultScreen(
            viewModel = vaultViewModel,
            colors = colors,
            onClose = { isVaultOpen = false },
            pageUrl = webView?.url ?: currentPageUrl,
            onFill = { entry -> webView?.let { fillLogin(it, entry) } }
        )
    }

    if (isMenuOpen) {
        ModalBottomSheet(onDismissRequest = { isMenuOpen = false }, containerColor = colors.card) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp)
            ) {
                val address = webView?.url?.takeIf { it.isNotBlank() } ?: currentPageUrl
                ActionRow(
                    if (desktopMode) Icons.Default.PhoneAndroid else Icons.Default.DesktopWindows,
                    if (desktopMode) "ტელეფონის ვერსია" else "კომპიუტერის ვერსია",
                    colors.text
                ) {
                    desktopMode = !desktopMode
                    onDesktopModeChange(desktopMode)
                    webView?.settings?.userAgentString = if (desktopMode) DESKTOP_USER_AGENT else null
                    webView?.reload()
                    isMenuOpen = false
                }
                ActionRow(Icons.Default.Key, "პაროლის შევსება", colors.text) {
                    isMenuOpen = false
                    isVaultOpen = true
                }
                ActionRow(Icons.Default.Share, "გაზიარება", colors.text) {
                    isMenuOpen = false
                    shareLink(context, address, webView?.title)
                }
                ActionRow(Icons.Default.ContentCopy, "ლინკის კოპირება", colors.text) {
                    isMenuOpen = false
                    copyLink(context, address)
                }
                ActionRow(Icons.Default.OpenInBrowser, "ბრაუზერში გახსნა", colors.text) {
                    isMenuOpen = false
                    openInBrowser(context, address)
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Status bar area covered with simple solid white block to prevent web text overlap and allow tap gestures at the top of webview
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(Color.White)
        )

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val maxWidthPx = constraints.maxWidth.toFloat()
            val maxHeightPx = constraints.maxHeight.toFloat()
            val navBarBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()
            val bottomMarginPx = with(density) { 16.dp.toPx() } + navBarBottomPx
            val edgePaddingPx = with(density) { 8.dp.toPx() }

            var dockWidthPx by remember { mutableFloatStateOf(with(density) { 254.dp.toPx() }) }
            var dockHeightPx by remember { mutableFloatStateOf(with(density) { 48.dp.toPx() }) }
            var hasUserDragged by remember { mutableStateOf(false) }

            val limitX = (maxWidthPx - dockWidthPx - edgePaddingPx).coerceAtLeast(edgePaddingPx)
            val limitY = (maxHeightPx - dockHeightPx - edgePaddingPx).coerceAtLeast(edgePaddingPx)

            var offsetX by remember {
                mutableFloatStateOf(((maxWidthPx - dockWidthPx) / 2f).coerceIn(edgePaddingPx, limitX))
            }
            var offsetY by remember {
                mutableFloatStateOf((maxHeightPx - dockHeightPx - bottomMarginPx).coerceIn(edgePaddingPx, limitY))
            }

            LaunchedEffect(maxWidthPx, maxHeightPx, dockWidthPx, dockHeightPx, bottomMarginPx) {
                if (!hasUserDragged) {
                    offsetX = ((maxWidthPx - dockWidthPx) / 2f).coerceIn(edgePaddingPx, limitX)
                    offsetY = (maxHeightPx - dockHeightPx - bottomMarginPx).coerceIn(edgePaddingPx, limitY)
                } else {
                    offsetX = offsetX.coerceIn(edgePaddingPx, limitX)
                    offsetY = offsetY.coerceIn(edgePaddingPx, limitY)
                }
            }

            AndroidView(
                factory = { ctx ->
                    val touchSlop = ViewConfiguration.get(ctx).scaledTouchSlop.toFloat()
                    var downX = 0f
                    var downY = 0f

                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )

                        // Detect both native WebView scrolling and touch-drag scrolling in SPAs
                        setOnScrollChangeListener { _, scrollX, scrollY, oldScrollX, oldScrollY ->
                            if (kotlin.math.abs(scrollY - oldScrollY) > 2 || kotlin.math.abs(scrollX - oldScrollX) > 2) {
                                isControlsDimmed = true
                            }
                        }

                        setOnTouchListener { _, event ->
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN -> {
                                    downX = event.x
                                    downY = event.y
                                }
                                MotionEvent.ACTION_MOVE -> {
                                    val moved = hypot(event.x - downX, event.y - downY)
                                    if (moved > touchSlop * 1.5f) {
                                        isControlsDimmed = true
                                    }
                                }
                            }
                            false
                        }

                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                isLoading = true
                                failed = false
                                syncNavigationState(view)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                isLoading = false
                                syncNavigationState(view)
                            }

                            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                super.doUpdateVisitedHistory(view, url, isReload)
                                syncNavigationState(view)
                            }

                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val target = request?.url ?: return false
                                if (target.scheme in listOf("http", "https", "about", "data", "blob")) return false
                                openExternalLink(ctx, view, target)
                                return true
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) failed = true
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onShowFileChooser(
                                view: WebView?,
                                callback: ValueCallback<Array<Uri>>?,
                                params: FileChooserParams?
                            ): Boolean {
                                fileCallback?.onReceiveValue(null)
                                fileCallback = callback
                                return try {
                                    filePicker.launch(params!!.createIntent())
                                    true
                                } catch (e: Exception) {
                                    fileCallback = null
                                    false
                                }
                            }
                        }

                        setDownloadListener { link, userAgent, disposition, mimeType, _ ->
                            downloadFile(ctx, link, userAgent, disposition, mimeType)
                        }

                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            cacheMode = WebSettings.LOAD_DEFAULT
                            allowFileAccess = false
                            loadWithOverviewMode = true
                            useWideViewPort = true
                            mediaPlaybackRequiresUserGesture = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        }
                        if (desktopMode) settings.userAgentString = DESKTOP_USER_AGENT

                        loadUrl(url)
                        webView = this
                    }
                },
                update = { view ->
                    if (view.url != url && currentPageUrl == url) {
                        view.loadUrl(url)
                    }
                    webView = view
                    syncNavigationState(view)
                },
                onRelease = { view ->
                    try {
                        view.stopLoading()
                        view.clearHistory()
                        view.removeAllViews()
                    } catch (e: Exception) {
                        // Safe cleanup fallback
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                )
            }

            if (failed) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.canvas)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.WifiOff, contentDescription = null, tint = colors.muted, modifier = Modifier.size(56.dp))
                    Text("გვერდი ვერ გაიხსნა", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.text)
                    Text("შეამოწმეთ ინტერნეტი და სცადეთ თავიდან.", fontSize = 14.sp, color = colors.muted)
                    Button(
                        onClick = { webView?.reload() },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) { Text("თავიდან ცდა") }
                    TextButton(onClick = onClose) { Text("აპების სიაში დაბრუნება", color = colors.accent) }
                }
            }

            // Floating Dock: [ < | > | Share ] Oval Pill on the Left + [ X ] Close Circle on the Right
            val containerColor = colors.card
            val contentColor = colors.text
            val borderStroke = BorderStroke(1.dp, contentColor.copy(alpha = 0.14f))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                    .onSizeChanged { size ->
                        dockWidthPx = size.width.toFloat()
                        dockHeightPx = size.height.toFloat()
                    }
                    .graphicsLayer {
                        alpha = dockAlpha
                    }
                    .pointerInput(isControlsDimmed) {
                        detectTapGestures {
                            if (isControlsDimmed) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isControlsDimmed = false
                            }
                        }
                    }
                    .pointerInput(limitX, limitY, edgePaddingPx) {
                        detectDragGestures(
                            onDragStart = {
                                hasUserDragged = true
                                isControlsDimmed = false
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            offsetX = (offsetX + dragAmount.x).coerceIn(edgePaddingPx, limitX)
                            offsetY = (offsetY + dragAmount.y).coerceIn(edgePaddingPx, limitY)
                        }
                    }
            ) {
                // Left 3-Button Browser Controls Oval (48.dp height matching Close button)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = containerColor,
                    contentColor = contentColor,
                    border = borderStroke,
                    shadowElevation = if (isControlsDimmed) 1.dp else 6.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("webview_nav_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        // Back Button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    if (isControlsDimmed) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isControlsDimmed = false
                                    } else if (webView?.canGoBack() == true) {
                                        webView?.goBack()
                                    }
                                }
                                .testTag("webview_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "უკან",
                                tint = if (canGoBack) contentColor else contentColor.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Forward Button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    if (isControlsDimmed) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isControlsDimmed = false
                                    } else if (webView?.canGoForward() == true) {
                                        webView?.goForward()
                                    }
                                }
                                .testTag("webview_forward_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "წინ",
                                tint = if (canGoForward) contentColor else contentColor.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        VerticalDivider(
                            thickness = 1.dp,
                            color = contentColor.copy(alpha = 0.16f),
                            modifier = Modifier.height(20.dp)
                        )

                        DockButton(Icons.Default.Refresh, "თავიდან ჩატვირთვა", contentColor) {
                            if (isControlsDimmed) isControlsDimmed = false else webView?.reload()
                        }
                        DockButton(Icons.Default.MoreVert, "მეტი", contentColor) {
                            if (isControlsDimmed) isControlsDimmed = false else isMenuOpen = true
                        }
                    }
                }

                // Right Close Button (same 48.dp height/size)
                Surface(
                    shape = CircleShape,
                    color = containerColor,
                    contentColor = contentColor,
                    border = borderStroke,
                    shadowElevation = if (isControlsDimmed) 1.dp else 6.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("webview_close_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable {
                                if (isControlsDimmed) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isControlsDimmed = false
                                } else {
                                    onClose()
                                }
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "PWA დახურვა"
                        )
                    }
                }
            }
        }
    }
}


private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"

@Composable
private fun DockButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clickable(onClick = onClick)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
    }
}

/** tel:, mailto:, intent: and the like belong to other apps. */
/**
 * Types a saved login into the page's sign-in form. The address is checked here and again inside
 * the page, so a navigation in between cannot receive the password.
 */
private fun fillLogin(view: WebView, entry: VaultEntry) {
    val pageUrl = view.url ?: return
    if (!mayFill(entry.site, pageUrl)) return
    val host = Uri.parse(pageUrl).host ?: return
    val script = """
        (function (host, login, password) {
          if (location.protocol !== 'https:' || location.hostname !== host) return false;
          var inputs = Array.prototype.filter.call(document.querySelectorAll('input'), function (i) {
            return !i.disabled && i.offsetParent !== null;
          });
          function set(input, value) {
            Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set.call(input, value);
            input.dispatchEvent(new Event('input', { bubbles: true }));
            input.dispatchEvent(new Event('change', { bubbles: true }));
          }
          var secret = inputs.filter(function (i) { return i.type === 'password'; })[0];
          var before = secret ? inputs.slice(0, inputs.indexOf(secret)) : inputs;
          var name = before.filter(function (i) { return /^(text|email|tel)$/.test(i.type); }).pop();
          if (name && login) set(name, login);
          if (secret) set(secret, password);
          return !!(secret || name);
        })(${JSONObject.quote(host.lowercase())}, ${JSONObject.quote(entry.login)}, ${JSONObject.quote(entry.password)})
    """.trimIndent()
    view.evaluateJavascript(script) { result ->
        if (result != "true") {
            Toast.makeText(view.context, "შესასვლელი ველები ვერ მოიძებნა", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun openExternalLink(context: Context, view: WebView?, uri: Uri) {
    try {
        val intent = if (uri.scheme == "intent") {
            Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME).apply {
                // A web page may only reach what a browser link could reach
                addCategory(Intent.CATEGORY_BROWSABLE)
                component = null
                selector = null
            }
        } else {
            Intent(Intent.ACTION_VIEW, uri)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            val fallback = intent.getStringExtra("browser_fallback_url")
            if (fallback != null && fallback.startsWith("https://")) view?.loadUrl(fallback) else throw e
        }
    } catch (e: Exception) {
        Toast.makeText(context, "ამ ბმულის გასახსნელი აპი ვერ მოიძებნა", Toast.LENGTH_SHORT).show()
    }
}

/** Saves into Downloads. Before Android 10 that needs a storage permission, so the browser does it there. */
private fun downloadFile(context: Context, link: String, userAgent: String, disposition: String, mimeType: String) {
    if (!link.startsWith("http://") && !link.startsWith("https://")) {
        Toast.makeText(context, "ამ ფაილის ჩამოტვირთვა ბრაუზერში სცადეთ", Toast.LENGTH_LONG).show()
        return
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        openInBrowser(context, link)
        return
    }
    try {
        val name = URLUtil.guessFileName(link, disposition, mimeType)
        val request = DownloadManager.Request(Uri.parse(link))
            .setMimeType(mimeType)
            .addRequestHeader("User-Agent", userAgent)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
        CookieManager.getInstance().getCookie(link)?.let { request.addRequestHeader("Cookie", it) }
        (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
        Toast.makeText(context, "იტვირთება: $name", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "ჩამოტვირთვა ვერ მოხერხდა", Toast.LENGTH_SHORT).show()
    }
}

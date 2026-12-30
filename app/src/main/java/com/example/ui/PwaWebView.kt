package com.example.ui

import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import com.example.data.hostOf
import com.example.data.VaultEntry
import com.example.data.mayFill
import org.json.JSONObject
import org.json.JSONArray
import androidx.compose.material.icons.filled.Save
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
    var savingLogin by remember { mutableStateOf(false) }
    val vaultViewModel: VaultViewModel = viewModel()
    var hasPasswordField by remember { mutableStateOf(false) }
    var offer by remember { mutableStateOf<VaultEntry?>(null) }
    var findQuery by remember { mutableStateOf<String?>(null) }
    var findResult by remember { mutableStateOf("") }
    val neverSave = remember { NeverSaveSites(context) }
    // In memory only: what was just filled or already asked about is not offered again
    val seen = remember { mutableSetOf<Triple<String, String, String>>() }
    val typedLogins = remember { mutableMapOf<String, String>() }
    // Typed but not seen being submitted: offered once the page moves on
    var candidate by remember { mutableStateOf<VaultEntry?>(null) }
    fun propose(entry: VaultEntry) {
        candidate = null
        if (!neverSave.contains(entry.site) && seen.add(Triple(hostOf(entry.site), entry.login, entry.password))) {
            offer = entry
        }
    }
    val onPageEvent: (PageEvent) -> Unit = { event ->
        when (event) {
            is PageEvent.Form -> hasPasswordField = event.present
            is PageEvent.Login -> typedLogins[event.host] = event.login
            is PageEvent.Credentials -> {
                val login = event.login.ifBlank { typedLogins[event.host].orEmpty() }
                val entry = VaultEntry(site = event.host, login = login, password = event.password)
                if (event.submitted) propose(entry) else candidate = entry
            }
        }
    }
    var desktopMode by remember(url) { mutableStateOf(startInDesktopMode) }

    fun syncNavigationState(view: WebView?) {
        canGoBack = view?.canGoBack() == true
        canGoForward = view?.canGoForward() == true
        view?.url?.takeIf { it.isNotBlank() }?.let {
            if (it != currentPageUrl) candidate?.let(::propose)
            currentPageUrl = it
        }
    }

    /** The fallback when the page gave no sign of signing in: take what the fields hold now. */
    fun saveByHand(view: WebView) {
        val pageUrl = view.url ?: return
        val host = Uri.parse(pageUrl).host
        if (!pageUrl.startsWith("https://") || host == null) {
            Toast.makeText(context, "პაროლი მხოლოდ HTTPS საიტიდან ინახება", Toast.LENGTH_SHORT).show()
            return
        }
        view.evaluateJavascript(READ_FIELDS_SCRIPT) { result ->
            val fields = runCatching { JSONArray("[$result]").getString(0) }.getOrDefault("")
            if (!fields.contains('\u0000')) {
                Toast.makeText(context, "ჯერ შეიყვანეთ პაროლი გვერდზე", Toast.LENGTH_SHORT).show()
                return@evaluateJavascript
            }
            val login = fields.substringBefore('\u0000').ifBlank { typedLogins[host].orEmpty() }
            // Asked for by hand, so earlier answers do not silence it
            offer = VaultEntry(site = host, login = login, password = fields.substringAfter('\u0000'))
        }
    }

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
            onClose = {
                isVaultOpen = false
                savingLogin = false
            },
            pageUrl = if (savingLogin) null else webView?.url ?: currentPageUrl,
            onFill = { entry ->
                seen.add(Triple(hostOf(webView?.url.orEmpty()), entry.login, entry.password))
                webView?.let { fillLogin(it, entry) }
            }
        )
    }

    if (isMenuOpen) {
        ModalBottomSheet(
            onDismissRequest = { isMenuOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.card
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp)
            ) {
                val address = webView?.url?.takeIf { it.isNotBlank() } ?: currentPageUrl
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        webView?.title?.takeIf { it.isNotBlank() } ?: hostOf(address),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.text,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { isMenuOpen = false }) {
                        Icon(Icons.Default.Close, contentDescription = "დახურვა", tint = colors.text)
                    }
                }
                fun choose(action: () -> Unit): () -> Unit = {
                    isMenuOpen = false
                    action()
                }
                MenuRow(Icons.Default.Refresh, "თავიდან ჩატვირთვა", colors, choose { webView?.reload() })
                MenuRow(Icons.Default.Search, "გვერდზე ძიება", colors, choose { findQuery = "" })
                MenuRow(
                    if (desktopMode) Icons.Default.PhoneAndroid else Icons.Default.DesktopWindows,
                    if (desktopMode) "ტელეფონის ვერსია" else "კომპიუტერის ვერსია",
                    colors,
                    choose {
                        desktopMode = !desktopMode
                        onDesktopModeChange(desktopMode)
                        webView?.settings?.userAgentString = if (desktopMode) DESKTOP_USER_AGENT else null
                        webView?.reload()
                    }
                )
                MenuRow(Icons.Default.Key, "პაროლის შევსება", colors, choose { isVaultOpen = true })
                MenuRow(Icons.Default.Save, "შევსებული პაროლის შენახვა", colors, choose { webView?.let(::saveByHand) })
                MenuRow(Icons.Default.Download, "ჩამოტვირთული ფაილები", colors, choose { openDownloads(context) })
                MenuRow(Icons.Default.Share, "გაზიარება", colors, choose { shareLink(context, address, webView?.title) })
                MenuRow(Icons.Default.ContentCopy, "ლინკის კოპირება", colors, choose { copyLink(context, address) })
                MenuRow(Icons.Default.OpenInBrowser, "ბრაუზერში გახსნა", colors, choose { openInBrowser(context, address) })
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

                    val url0 = url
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
                                hasPasswordField = false
                                failed = false
                                syncNavigationState(view)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                isLoading = false
                                syncNavigationState(view)
                                if (view != null && !view.canGoBack()) {
                                    view.postDelayed({ SitePreviews.capture(ctx, view, url0) }, 2500)
                                }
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
                        watchSignInForms(onPageEvent)
                        setFindListener { active, total, done ->
                            if (done) findResult = if (total == 0) "0" else "${active + 1}/$total"
                        }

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
                        .navigationBarsPadding()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.WifiOff, contentDescription = null, tint = colors.muted, modifier = Modifier.size(56.dp))
                        Text("გვერდი ვერ გაიხსნა", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.text)
                        Text("შეამოწმეთ კავშირი და სცადეთ თავიდან.", fontSize = 14.sp, color = colors.muted)
                    }
                    FilledChoice("თავიდან ცდა", colors) { webView?.reload() }
                    OutlinedChoice("აპების სიაში დაბრუნება", colors, onClick = onClose)
                }
            }

            findQuery?.let { query ->
                Surface(color = colors.card, shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = {
                                findQuery = it
                                findResult = ""
                                webView?.findAllAsync(it)
                            },
                            placeholder = { Text("გვერდზე ძიება") },
                            suffix = { Text(findResult, color = colors.muted) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).padding(vertical = 6.dp)
                        )
                        IconButton(onClick = { webView?.findNext(false) }) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "წინა", tint = colors.text)
                        }
                        IconButton(onClick = { webView?.findNext(true) }) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "შემდეგი", tint = colors.text)
                        }
                        IconButton(onClick = {
                            findQuery = null
                            findResult = ""
                            webView?.clearMatches()
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "ძიების დახურვა", tint = colors.text)
                        }
                    }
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
                        if (hasPasswordField) {
                            DockButton(Icons.Default.Key, "პაროლის შევსება", colors.accent) {
                                if (isControlsDimmed) isControlsDimmed = false else isVaultOpen = true
                            }
                        }
                        Surface(shape = CircleShape, color = colors.canvas, modifier = Modifier.size(42.dp).testTag("webview_close_button")) {
                            DockButton(Icons.Default.Close, "PWA დახურვა", contentColor) {
                                if (isControlsDimmed) isControlsDimmed = false else onClose()
                            }
                        }
                    }
                }

            }
        }
    }

    // Below the page, not a dialog, so signing in carries on while the question waits
    offer?.let { entry ->
        Box(modifier = Modifier.fillMaxSize().navigationBarsPadding().imePadding(), contentAlignment = Alignment.BottomCenter) {
            Surface(
                color = colors.card,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("შევინახო პაროლი?", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.text)
                    Text(listOf(entry.site, entry.login).filter { it.isNotBlank() }.joinToString(" · "), fontSize = 13.sp, color = colors.muted)
                    FilledChoice("შენახვა", colors) {
                        vaultViewModel.saveAfterUnlock(entry)
                        offer = null
                        savingLogin = true
                        isVaultOpen = true
                    }
                    OutlinedChoice("ახლა არა", colors) { offer = null }
                    TextButton(
                        onClick = {
                            neverSave.add(entry.site)
                            offer = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("ამ საიტზე აღარ შემომთავაზო", color = colors.muted) }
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

private fun openDownloads(context: Context) {
    runCatching { context.startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)) }
        .onFailure { Toast.makeText(context, "ჩამოტვირთვები ვერ გაიხსნა", Toast.LENGTH_SHORT).show() }
}

@Composable
private fun MenuRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, colors: LauncherColors, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.Transparent, modifier = Modifier.fillMaxWidth().testTag("action_$label")) {
        Row(modifier = Modifier.heightIn(min = 50.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = colors.text)
            Spacer(Modifier.width(14.dp))
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.text, modifier = Modifier.weight(1f))
            Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = colors.muted)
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

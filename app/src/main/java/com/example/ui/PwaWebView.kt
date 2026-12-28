package com.example.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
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

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun PwaWebView(
    url: String,
    onClose: () -> Unit,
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

            var dockWidthPx by remember { mutableFloatStateOf(with(density) { 206.dp.toPx() }) }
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

                            @Deprecated("Deprecated in Java", ReplaceWith("false"))
                            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                                if (url != null) {
                                    view?.loadUrl(url)
                                }
                                return true
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            // For console log forwarding context
                        }

                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            cacheMode = WebSettings.LOAD_DEFAULT
                            allowFileAccess = true
                            loadWithOverviewMode = true
                            useWideViewPort = true
                            mediaPlaybackRequiresUserGesture = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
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

            // Floating Dock: [ < | > | Share ] Oval Pill on the Left + [ X ] Close Circle on the Right
            val containerColor = MaterialTheme.colorScheme.primaryContainer
            val contentColor = MaterialTheme.colorScheme.onPrimaryContainer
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

                        // Share Current Link Button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    if (isControlsDimmed) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isControlsDimmed = false
                                    } else {
                                        val shareUrl = webView?.url?.takeIf { it.isNotBlank() }
                                            ?: currentPageUrl.ifBlank { url }
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareUrl)
                                            webView?.title?.takeIf { it.isNotBlank() }?.let { pageTitle ->
                                                putExtra(Intent.EXTRA_SUBJECT, pageTitle)
                                            }
                                        }
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, "ლინკის გაზიარება")
                                        )
                                    }
                                }
                                .testTag("webview_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "გაზიარება",
                                tint = contentColor,
                                modifier = Modifier.size(19.dp)
                            )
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


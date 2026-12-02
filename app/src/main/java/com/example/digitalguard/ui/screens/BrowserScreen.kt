package com.example.digitalguard.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Build
import android.view.ViewGroup
import android.webkit.SafeBrowsingResponse
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.digitalguard.domain.model.RiskLevel
import com.example.digitalguard.ui.components.ShieldIcons
import com.example.digitalguard.ui.components.riskVisualStyle
import com.example.digitalguard.ui.theme.CautionAmber
import com.example.digitalguard.ui.theme.NavyBorder
import com.example.digitalguard.ui.theme.NavySurface
import com.example.digitalguard.ui.theme.NavySurfaceVariant
import com.example.digitalguard.ui.theme.SafeGreen
import com.example.digitalguard.ui.theme.ShieldBlue
import com.example.digitalguard.ui.theme.TextSecondary

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    activeUrl: String,
    currentRiskLevel: RiskLevel,
    adGuardEnabled: Boolean,
    adGuardBlockedCount: Int,
    browserError: String?,
    isUrlApproved: (String) -> Boolean,
    shouldBlockSubresource: (String) -> Boolean,
    onAddressSubmitted: (String) -> Unit,
    onNavigationIntercepted: (targetUrl: String, isRedirect: Boolean) -> Unit,
    onBlockedScheme: (String) -> Unit,
    onSafeBrowsingThreat: (url: String, description: String) -> Unit,
    onSslError: (url: String, reasonSummary: String) -> Unit,
    onLoadError: (String) -> Unit,
    onClearError: () -> Unit,
    onOpenSecurityReport: () -> Unit,
    onNavigateHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var editableUrl by remember(activeUrl) { mutableStateOf(activeUrl) }
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var jsEnabled by remember { mutableStateOf(true) }
    var lastLoadedUrl by remember { mutableStateOf("") }

    val latestIsUrlApproved by rememberUpdatedState(isUrlApproved)
    val latestShouldBlockSubresource by rememberUpdatedState(shouldBlockSubresource)
    val latestOnNavigationIntercepted by rememberUpdatedState(onNavigationIntercepted)
    val latestOnBlockedScheme by rememberUpdatedState(onBlockedScheme)
    val latestOnSafeBrowsingThreat by rememberUpdatedState(onSafeBrowsingThreat)
    val latestOnSslError by rememberUpdatedState(onSslError)
    val latestOnLoadError by rememberUpdatedState(onLoadError)
    val latestOnClearError by rememberUpdatedState(onClearError)

    val webView = remember {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )

            settings.apply {
                javaScriptEnabled = jsEnabled
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                @Suppress("DEPRECATION")
                allowFileAccessFromFileURLs = false
                @Suppress("DEPRECATION")
                allowUniversalAccessFromFileURLs = false
                setSupportMultipleWindows(false)
                javaScriptCanOpenWindowsAutomatically = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                safeBrowsingEnabled = true
                builtInZoomControls = true
                displayZoomControls = false
                loadWithOverviewMode = true
                useWideViewPort = true
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progress = newProgress
                    isLoading = newProgress in 1..99
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    if (request == null || request.isForMainFrame) {
                        return super.shouldInterceptRequest(view, request)
                    }
                    val reqUrl = request.url?.toString().orEmpty()
                    val lower = reqUrl.lowercase()
                    if ((lower.startsWith("http://") || lower.startsWith("https://")) &&
                        latestShouldBlockSubresource(reqUrl)
                    ) {
                        return WebResourceResponse(
                            "text/plain",
                            "utf-8",
                            ByteArrayInputStream(ByteArray(0))
                        )
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    // Only scan top-level page navigations; embedded iframes are filtered by shouldInterceptRequest
                    if (request?.isForMainFrame == false) {
                        return false
                    }
                    val targetUrl = request?.url?.toString().orEmpty()
                    if (targetUrl.isBlank()) return true

                    val lower = targetUrl.lowercase()
                    if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
                        latestOnBlockedScheme(targetUrl)
                        return true
                    }

                    if (!latestIsUrlApproved(targetUrl)) {
                        latestOnNavigationIntercepted(targetUrl, request?.isRedirect == true)
                        return true
                    }
                    return false
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    val safeUrl = url.orEmpty()
                    if (safeUrl.isBlank()) return

                    val lower = safeUrl.lowercase()
                    if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
                        view?.stopLoading()
                        latestOnBlockedScheme(safeUrl)
                        return
                    }

                    if (!latestIsUrlApproved(safeUrl)) {
                        view?.stopLoading()
                        latestOnNavigationIntercepted(safeUrl, true)
                        return
                    }

                    editableUrl = safeUrl
                    latestOnClearError()
                    canGoBack = view?.canGoBack() == true
                    canGoForward = view?.canGoForward() == true
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    isLoading = false
                    progress = 100
                    canGoBack = view?.canGoBack() == true
                    canGoForward = view?.canGoForward() == true
                    if (!url.isNullOrBlank()) {
                        editableUrl = url
                    }
                }

                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?
                ) {
                    // Never bypass SSL errors!
                    handler?.cancel()
                    view?.stopLoading()
                    isLoading = false
                    val failingUrl = error?.url ?: editableUrl
                    val detail = when (error?.primaryError) {
                        SslError.SSL_EXPIRED -> "Certificate expired"
                        SslError.SSL_IDMISMATCH -> "Website name does not match certificate"
                        SslError.SSL_UNTRUSTED -> "Certificate authority is not trusted"
                        SslError.SSL_NOTYETVALID -> "Certificate is not yet valid"
                        else -> "Invalid security certificate"
                    }
                    latestOnSslError(failingUrl, detail)
                }

                @RequiresApi(Build.VERSION_CODES.O_MR1)
                override fun onSafeBrowsingHit(
                    view: WebView?,
                    request: WebResourceRequest?,
                    threatType: Int,
                    callback: SafeBrowsingResponse?
                ) {
                    callback?.backToSafety(true)
                    view?.stopLoading()
                    isLoading = false
                    val url = request?.url?.toString() ?: editableUrl
                    val threatName = when (threatType) {
                        SAFE_BROWSING_THREAT_PHISHING -> "Phishing / Deceptive Site"
                        SAFE_BROWSING_THREAT_MALWARE -> "Malware"
                        SAFE_BROWSING_THREAT_UNWANTED_SOFTWARE -> "Unwanted Software"
                        SAFE_BROWSING_THREAT_BILLING -> "Suspicious Billing"
                        else -> "Unsafe Website"
                    }
                    latestOnSafeBrowsingThreat(
                        url,
                        "Android WebView Safe Browsing detected: $threatName."
                    )
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) {
                        val code = error?.errorCode ?: 0
                        // Ignore intentional aborts when Digital Guard stops a navigation to scan
                        if (code != ERROR_UNKNOWN) {
                            isLoading = false
                            val desc = error?.description?.toString().orEmpty()
                            val friendly = when (code) {
                                ERROR_HOST_LOOKUP, ERROR_CONNECT, ERROR_TIMEOUT ->
                                    "Could not reach this website. Check your internet connection or try again."
                                else ->
                                    "This website could not be loaded ($desc)."
                            }
                            latestOnLoadError(friendly)
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(jsEnabled) {
        webView.settings.javaScriptEnabled = jsEnabled
    }

    LaunchedEffect(activeUrl) {
        if (activeUrl.isNotBlank() && activeUrl != lastLoadedUrl && isUrlApproved(activeUrl)) {
            lastLoadedUrl = activeUrl
            webView.loadUrl(activeUrl)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    BackHandler {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            onNavigateHome()
        }
    }

    val isHttps = editableUrl.lowercase().startsWith("https://")
    val riskStyle = riskVisualStyle(currentRiskLevel)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Browser Top Controls
        Surface(
            color = NavySurface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Navigation buttons + Security status badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (webView.canGoBack()) webView.goBack() else onNavigateHome()
                            },
                            modifier = Modifier.size(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        IconButton(
                            onClick = { if (webView.canGoForward()) webView.goForward() },
                            enabled = canGoForward,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Forward",
                                tint = if (canGoForward) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    TextSecondary.copy(alpha = 0.4f)
                                }
                            )
                        }

                        IconButton(
                            onClick = {
                                if (isLoading) webView.stopLoading() else webView.reload()
                            },
                            modifier = Modifier.size(46.dp)
                        ) {
                            Icon(
                                imageVector = if (isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                contentDescription = if (isLoading) "Stop" else "Refresh",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        IconButton(
                            onClick = onNavigateHome,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = "Home",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // AdGuard DNS chip
                        Surface(
                            onClick = onOpenSecurityReport,
                            shape = RoundedCornerShape(50),
                            color = NavySurfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (adGuardEnabled) SafeGreen.copy(alpha = 0.6f) else NavyBorder
                            )
                        ) {
                            Text(
                                text = if (adGuardEnabled) {
                                    if (adGuardBlockedCount > 0) "AdGuard ($adGuardBlockedCount)" else "AdGuard"
                                } else {
                                    "AdGuard Off"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (adGuardEnabled) SafeGreen else TextSecondary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                            )
                        }

                        // JavaScript toggle chip
                        Surface(
                            onClick = {
                                jsEnabled = !jsEnabled
                                webView.reload()
                            },
                            shape = RoundedCornerShape(50),
                            color = NavySurfaceVariant,
                            border = BorderStroke(1.dp, NavyBorder)
                        ) {
                            Text(
                                text = if (jsEnabled) "JS On" else "JS Off",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        // Security Status Chip
                        Surface(
                            onClick = onOpenSecurityReport,
                            shape = RoundedCornerShape(50),
                            color = riskStyle.container,
                            border = BorderStroke(1.dp, riskStyle.accent.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isHttps) Icons.Rounded.Lock else Icons.Rounded.Warning,
                                    contentDescription = "Website security status",
                                    tint = if (isHttps) SafeGreen else CautionAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isHttps) "HTTPS" else "HTTP",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = riskStyle.textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Address Bar (rescan on submit!)
                OutlinedTextField(
                    value = editableUrl,
                    onValueChange = { editableUrl = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    leadingIcon = {
                        Icon(
                            imageVector = ShieldIcons.Shield,
                            contentDescription = null,
                            tint = ShieldBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go,
                        autoCorrectEnabled = false
                    ),
                    keyboardActions = KeyboardActions(
                        onGo = { onAddressSubmitted(editableUrl) }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NavySurfaceVariant,
                        unfocusedContainerColor = NavySurfaceVariant,
                        focusedBorderColor = ShieldBlue,
                        unfocusedBorderColor = NavyBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (isLoading) {
            LinearProgressIndicator(
                progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                modifier = Modifier.fillMaxWidth(),
                color = ShieldBlue,
                trackColor = NavySurfaceVariant
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                factory = { webView },
                modifier = Modifier.fillMaxSize()
            )

            if (!browserError.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = NavySurface),
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = CautionAmber,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Unable to Open Page",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = browserError,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    onClearError()
                                    webView.reload()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ShieldBlue,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Try Again", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = onNavigateHome,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Go Back Home", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

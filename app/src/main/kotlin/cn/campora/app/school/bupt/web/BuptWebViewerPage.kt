package cn.campora.app.school.bupt.web

import android.app.Activity
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.MimeTypeMap
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceResponse
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.net.http.SslError
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import cn.campora.app.*
import cn.campora.app.design.*
import cn.campora.app.school.*

internal fun isPortalLogin(url: String?): Boolean = runCatching {
    val uri = java.net.URI(url ?: return false)
    uri.scheme == "https" && uri.host == "auth.bupt.edu.cn" &&
        uri.path == "/authserver/login" && uri.port in listOf(-1, 443)
}.getOrDefault(false)

/** Official campus notices viewer.
 *  Injects persisted encrypted auth.bupt.edu.cn CAS cookies before load so BUPT SSO opens
 *  without re-entering passwords. Strictly restricted to *.bupt.edu.cn; external URLs hand off
 *  to system Custom Tabs. Never replaces Campora's native Compose screens. */
@OptIn(ExperimentalLayoutApi::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable internal fun BuptWebViewerPage(
    title: String,
    initialUrl: String,
    ssoCookies: List<PersistedSsoCookie>,
    onOpenExternal: (String) -> Unit,
    onDownload: ((url: String, userAgent: String, contentDisposition: String, mimeType: String, contentLength: Long, cookieHeader: String, referer: String) -> Unit)? = null,
    onRenewPortal: (suspend () -> Boolean)? = null,
    allowUcloudInApp: Boolean = false,
    onClose: () -> Unit
) {
    var renewRequested by remember(initialUrl) { mutableStateOf(false) }
    val dark = LocalCampusDark.current
    val bg = CampusPalette.background(dark)
    val card = CampusPalette.card(dark)
    val border = CampusPalette.cardBorder(dark)
    val ink = CampusPalette.ink(dark)
    val muted = CampusPalette.muted(dark)
    val accent = CampusPalette.accent(dark)

    var webMounted by remember(initialUrl) { mutableStateOf(false) }
    var renderer by remember(initialUrl) { mutableIntStateOf(0) }
    var activeRenderer by remember(initialUrl) { mutableIntStateOf(0) }
    var webViewRef by remember(initialUrl) { mutableStateOf<WebView?>(null) }
    var loadFailed by remember(initialUrl) { mutableStateOf(false) }
    var pageReady by remember(initialUrl) { mutableStateOf(false) }
    var progress by remember(initialUrl) { mutableIntStateOf(0) }
    var loading by remember(initialUrl) { mutableStateOf(true) }
    var currentUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
    var canGoBack by remember(initialUrl) { mutableStateOf(false) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    LaunchedEffect(initialUrl) {
        withFrameNanos { webMounted = true }
    }

    fun retryPage() {
        BuptWebSessionBridge.syncCookies(ssoCookies)
        if (loadFailed) {
            if (loading) return
            loading = true
            progress = 0
            pageReady = false
            activeRenderer = renderer + 1
            renderer = activeRenderer
        } else {
            val view = webViewRef
            if (view == null) {
                loading = true
                progress = 0
                pageReady = false
                activeRenderer = renderer + 1
                renderer = activeRenderer
            } else {
                loading = true
                progress = 0
                view.reload()
            }
        }
    }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val cb = pendingFileCallback
        pendingFileCallback = null
        if (cb == null) return@rememberLauncherForActivityResult
        if (result.resultCode != Activity.RESULT_OK) {
            cb.onReceiveValue(null)
            return@rememberLauncherForActivityResult
        }
        val uris = extractChooserUris(result.data)
        cb.onReceiveValue(if (uris.isNotEmpty()) uris.toTypedArray() else null)
    }

    BackHandler(enabled = canGoBack) {
        webViewRef?.goBack()
    }

    LaunchedEffect(ssoCookies) {
        BuptWebSessionBridge.syncCookies(ssoCookies)

    }

    LaunchedEffect(renewRequested) {
        if (!renewRequested || onRenewPortal == null) return@LaunchedEffect
        val view = webViewRef ?: return@LaunchedEffect
        val renewed = try { onRenewPortal() }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { false }
        if (renewed && view === webViewRef && (isPortalLogin(view.url) || allowUcloudInApp)) view.loadUrl(initialUrl)
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
        }
    }

    Column(
        Modifier.fillMaxSize()
            .background(bg)
            .navigationBarsPadding()
    ) {
        // Slim top status & quick action bar (leaves room for CampusFixedHeader back disc on left)
        Row(
            Modifier.fillMaxWidth()
                .background(bg)
                .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
                .height(62.dp)
                .padding(start = 74.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "北邮官方门户",
                    fontSize = 11.sp,
                    color = muted,
                    maxLines = 1
                )
            }
            if (canGoBack) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(50)).background(card)
                        .then(if (border.alpha > 0f) Modifier.border(.5.dp, border, RoundedCornerShape(50)) else Modifier)
                        .campusClickable(role = Role.Button) { webViewRef?.goBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "网页后退", tint = ink, modifier = Modifier.size(18.dp))
                }
            }
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(50)).background(card)
                    .then(if (border.alpha > 0f) Modifier.border(.5.dp, border, RoundedCornerShape(50)) else Modifier)
                    .campusClickable(role = Role.Button) {
                        retryPage()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Refresh, "刷新网页", tint = ink, modifier = Modifier.size(18.dp))
            }
            Box(
                Modifier.height(38.dp).clip(RoundedCornerShape(50)).background(card)
                    .then(if (border.alpha > 0f) Modifier.border(.5.dp, border, RoundedCornerShape(50)) else Modifier)
                    .campusClickable(role = Role.Button) {
                        onOpenExternal(currentUrl.ifBlank { initialUrl })
                    }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("浏览器 ↗", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = ink)
            }
        }

        Box(Modifier.fillMaxWidth().height(.5.dp).background(CampusPalette.divider(dark)))

        Box(Modifier.fillMaxWidth().weight(1f).background(bg)) {
        if (webMounted) {
        key(initialUrl, renderer) {
        val myRenderer = renderer
        AndroidView(
            modifier = Modifier.fillMaxSize().background(bg),
            factory = { ctx ->
                BuptWebSessionBridge.syncCookies(ssoCookies)
                var hadError = false

                WebView(ctx).apply {
                    visibility = android.view.View.INVISIBLE
                    setBackgroundColor(bg.toArgb())
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    settings.allowFileAccess = false
                    settings.allowContentAccess = true
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    if (onDownload != null) {
                        setDownloadListener { url, userAgent, contentDisposition, mimetype, contentLength ->
                            val cookieHeader = runCatching { CookieManager.getInstance().getCookie(url).orEmpty() }.getOrDefault("")
                            val referer = currentUrl.ifBlank { initialUrl }
                            onDownload(url, userAgent.orEmpty(), contentDisposition.orEmpty(), mimetype.orEmpty(), contentLength, cookieHeader, referer)
                        }
                    }
                    fun fail(view: WebView?) {
                        hadError = true
                        loading = false
                        loadFailed = true
                        pageReady = false
                        view?.stopLoading()
                        view?.loadUrl("about:blank")
                    }
                    fun isStale(view: WebView?): Boolean =
                        myRenderer != activeRenderer || view !== webViewRef
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            if (isStale(view) || hadError) return
                            progress = newProgress
                            if (newProgress < 100 && !loadFailed) loading = true
                        }

                        override fun onShowFileChooser(
                            webView: WebView?,
                            filePathCallback: ValueCallback<Array<Uri>>?,
                            fileChooserParams: FileChooserParams?
                        ): Boolean {
                            if (webView?.url?.startsWith("http://") == true) return false
                            pendingFileCallback?.onReceiveValue(null)
                            pendingFileCallback = filePathCallback
                            val allowMultiple = fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE
                            val mimeTypes = resolveChooserMimeTypes(fileChooserParams?.acceptTypes)
                            val baseIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                                addCategory(Intent.CATEGORY_OPENABLE)
                                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, allowMultiple)
                                when (mimeTypes.size) {
                                    0 -> type = "*/*"
                                    1 -> type = mimeTypes.first()
                                    else -> {
                                        type = "*/*"
                                        putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes.toTypedArray())
                                    }
                                }
                            }
                            val chooser = Intent.createChooser(baseIntent, "选择要上传的文件")
                            return runCatching {
                                fileChooserLauncher.launch(chooser)
                                true
                            }.getOrElse {
                                pendingFileCallback?.onReceiveValue(null)
                                pendingFileCallback = null
                                false
                            }
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest): WebResourceResponse? {
                            if (request.url.scheme == "http" && (
                                    request.url.host != "my.bupt.edu.cn" || request.url.port !in listOf(-1, 80) ||
                                    request.method !in listOf("GET", "HEAD"))) {
                                return WebResourceResponse("text/plain", "UTF-8", 403, "HTTPS Required", emptyMap(), null)
                            }
                            return null
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            if (isStale(view) || url == "about:blank") return
                            hadError = false
                            loading = true
                            if (!url.isNullOrBlank()) currentUrl = url
                            canGoBack = view?.canGoBack() == true
                        }

                        override fun onPageCommitVisible(view: WebView?, url: String?) {
                            if (isStale(view) || hadError || url.isNullOrBlank() || url == "about:blank") return
                            pageReady = true
                            loadFailed = false
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (isStale(view) || url == "about:blank") return
                            if (onRenewPortal != null && !renewRequested && isPortalLogin(url) && view?.url == url) {
                                view?.evaluateJavascript("!!document.querySelector('input[type=password],iframe#loginIframe')") { visible ->
                                    if (visible == "true" && view.url == url && !isStale(view)) renewRequested = true
                                }
                            }
                            if (!hadError && !url.isNullOrBlank()) {
                                pageReady = true
                                loadFailed = false
                                loading = false
                                currentUrl = url
                                canGoBack = view?.canGoBack() == true

                                fitDesktopViewportIfNeeded(view, url)
                                view?.postDelayed({
                                    if (view.isAttachedToWindow && !isStale(view)) {
                                        fitDesktopViewportIfNeeded(view, view.url ?: url)
                                    }
                                }, 650L)
                            }
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            if (!isStale(view) && request?.isForMainFrame == true) fail(view)
                        }

                        override fun onReceivedHttpError(
                            view: WebView, request: WebResourceRequest, response: WebResourceResponse
                        ) {
                            if (!isStale(view) && request.isForMainFrame && response.statusCode >= 400) fail(view)
                        }

                        override fun onReceivedSslError(
                            view: WebView?,
                            handler: SslErrorHandler?,
                            error: SslError?
                        ) {
                            handler?.cancel()
                            if (!isStale(view)) fail(view)
                        }

                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?
                        ): Boolean {
                            if (view === webViewRef) webViewRef = null
                            if (myRenderer == activeRenderer) {
                                loading = false
                                loadFailed = true
                                pageReady = false
                            }
                            return true
                        }

                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            if (isStale(view)) return true
                            val target = request?.url?.toString().orEmpty()
                            if (target.isBlank()) return false
                            if (!allowUcloudInApp && BuptWebSessionBridge.isUcloudUrl(target)) {
                                view?.context?.let { cn.campora.app.navigation.openInBrowser(it, BuptWebSessionBridge.UCLOUD_HOME_URL) }
                                return true
                            }
                            if (BuptWebSessionBridge.isAllowedUrl(target)) return false
                            return true
                        }
                    }
                    webViewRef = this
                    loadUrl(initialUrl)
                }
            },
            update = { view ->
                view.visibility = if (pageReady && !loadFailed) android.view.View.VISIBLE else android.view.View.INVISIBLE
            },
            onRelease = { view ->
                if (webViewRef === view) {
                    webViewRef = null
                    view.setDownloadListener(null)
                    view.stopLoading()
                }
                view.destroy()
            }
        )
        }
        }
        if (loadFailed) WebFailurePage(onRetry = ::retryPage)
        if (loading) {
            LinearProgressIndicator(
                progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(2.dp),
                color = accent,
                trackColor = Color.Transparent
            )
        }
        }
    }
}

/** Resolves HTML input accept tokens into clean Android MIME types (returns empty for wildcard all). */
internal fun resolveChooserMimeTypes(acceptTypes: Array<out String>?): List<String> {
    if (acceptTypes.isNullOrEmpty()) return emptyList()
    val tokens = acceptTypes
        .flatMap { it.split(',') }
        .map { it.trim().lowercase() }
        .filter { it.isNotBlank() }
    if (tokens.isEmpty() || tokens.any { it == "*/*" }) return emptyList()
    return tokens.mapNotNull { token ->
        when {
            token.contains('/') -> token
            token.startsWith('.') -> {
                val ext = token.removePrefix(".")
                runCatching { MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) }.getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: when (ext) {
                        "pdf" -> "application/pdf"
                        "doc" -> "application/msword"
                        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                        "xls" -> "application/vnd.ms-excel"
                        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        "ppt" -> "application/vnd.ms-powerpoint"
                        "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                        "zip" -> "application/zip"
                        "txt" -> "text/plain"
                        "csv" -> "text/csv"
                        "png" -> "image/png"
                        "jpg", "jpeg" -> "image/jpeg"
                        else -> null
                    }
            }
            else -> null
        }
    }.distinct()
}

private fun extractChooserUris(data: Intent?): List<Uri> {
    if (data == null) return emptyList()
    val clip = data.clipData
    if (clip != null && clip.itemCount > 0) {
        return (0 until clip.itemCount).mapNotNull { clip.getItemAt(it)?.uri }
    }
    return data.data?.let(::listOf).orEmpty()
}

/** Scales desktop-only wide pages cleanly to fit screen width while leaving mobile pages and CAS logins untouched. */
private fun fitDesktopViewportIfNeeded(view: WebView?, url: String?) {
    if (view == null || url.isNullOrBlank()) return
    if (url.contains("auth.bupt.edu.cn", ignoreCase = true)) return
    val density = view.resources.displayMetrics.density.coerceAtLeast(1f)
    val dpWidth = (view.width / density).toInt()
    if (dpWidth <= 0) return
    val js = """
        (function() {
          try {
            var href = location.href;
            var meta = document.querySelector('meta[name="viewport"]');
            if (window.__camporaFitUrl === href && meta && meta.getAttribute('data-campora-fit') === '1') return;
            var docEl = document.documentElement;
            var body = document.body;
            var contentW = Math.max(
              docEl ? (docEl.scrollWidth || 0) : 0,
              body ? (body.scrollWidth || 0) : 0
            );
            var dpW = $dpWidth;
            if (contentW > dpW + 24) {
              var fitScale = Math.max(0.25, Math.min(1.0, dpW / contentW));
              var minScale = Math.max(0.2, fitScale * 0.85);
              if (!meta) {
                meta = document.createElement('meta');
                meta.name = 'viewport';
                (document.head || docEl).appendChild(meta);
              }
              meta.setAttribute(
                'content',
                'width=' + Math.round(contentW) +
                ', initial-scale=' + fitScale.toFixed(4) +
                ', minimum-scale=' + minScale.toFixed(4) +
                ', maximum-scale=5.0, user-scalable=yes'
              );
              meta.setAttribute('data-campora-fit', '1');
              window.__camporaFitUrl = href;
            }
          } catch (e) {}
        })();
    """.trimIndent()
    view.evaluateJavascript(js, null)
}

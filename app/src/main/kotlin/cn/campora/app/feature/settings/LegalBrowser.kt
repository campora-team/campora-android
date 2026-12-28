package cn.campora.app.feature.settings

import android.graphics.Bitmap
import android.net.http.SslError
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.dp
import cn.campora.app.WebFailurePage

internal fun legalPageTitle(url: String): String? {
    if (!url.startsWith("https://")) return null
    return when (LegalHtmlParser.resolveDocAsset(url.substringBefore('#').substringBefore('?').removeSuffix(".html"))) {
        "terms.html" -> "使用条款"
        "privacy.html" -> "隐私政策"
        "licenses.html" -> "开源许可"
        else -> null
    }
}

@Composable
internal fun LegalBrowser(startUrl: String, onExternal: (String) -> Unit, onClose: () -> Unit) {
    var current by rememberSaveable(startUrl) { mutableStateOf(startUrl) }
    var attempt by remember { mutableIntStateOf(0) }
    var browser by remember { mutableStateOf<WebView?>(null) }
    val external by rememberUpdatedState(onExternal)
    fun back() {
        val view = browser
        if (view != null && view.canGoBack()) view.goBack() else onClose()
    }

    Dialog(
        onDismissRequest = ::back,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).safeDrawingPadding()) {
            Box(Modifier.fillMaxWidth().height(52.dp)) {
                IconButton(onClick = ::back, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回")
                }
                Text(legalPageTitle(current).orEmpty(), Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.titleMedium)
            }
            key(attempt) {
                var failed by remember { mutableStateOf(false) }
                var loading by remember { mutableStateOf(true) }
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { context ->
                            WebView(context).apply {
                                browser = this
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                        if (!request.isForMainFrame) return false
                                        val target = request.url.toString()
                                        if (legalPageTitle(target) != null) return false
                                        if (request.hasGesture() && request.url.scheme in setOf("https", "mailto")) {
                                            external(target)
                                        } else {
                                            failed = true
                                        }
                                        return true
                                    }

                                    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                                        if (view !== browser) return
                                        if (legalPageTitle(url) == null) {
                                            view.stopLoading()
                                            failed = true
                                            return
                                        }
                                        current = url
                                        failed = false
                                        loading = true
                                    }

                                    override fun onPageFinished(view: WebView, url: String) {
                                        if (url == current) loading = false
                                    }

                                    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                                        if (request.isForMainFrame) failed = true
                                    }

                                    override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                                        if (request.isForMainFrame) failed = true
                                    }

                                    override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                                        handler.cancel()
                                        if (error.url == current) failed = true
                                    }

                                    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                                        if (view === browser) browser = null
                                        failed = true
                                        return true
                                    }
                                }
                                loadUrl(current)
                            }
                        },
                        onRelease = { view ->
                            if (view === browser) browser = null
                            view.destroy()
                        }
                    )
                    if (failed) {
                        WebFailurePage {
                            val view = browser
                            if (view == null || view.url != current) {
                                attempt++
                            } else {
                                failed = false
                                loading = true
                                view.reload()
                            }
                        }
                    } else if (loading) {
                        LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp))
                    }
                }
            }
        }
    }
}

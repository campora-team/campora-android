package cn.campora.app.feature.settings

import android.graphics.Bitmap
import android.net.http.SslError
import android.view.View
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import cn.campora.app.WebFailurePage
import cn.campora.app.design.CampusPalette

internal fun legalPageTitle(url: String): String? {
    if (!url.startsWith("https://")) return null
    val normalized = url.trim().substringBefore('#').substringBefore('?').removeSuffix(".html").trimEnd('/')
    return when (normalized) {
        "https://campora.cn/terms", "https://www.campora.cn/terms" -> "使用条款"
        "https://campora.cn/privacy", "https://www.campora.cn/privacy" -> "隐私政策"
        "https://campora.cn/licenses", "https://www.campora.cn/licenses" -> "开源许可"
        else -> null
    }
}

/**
 * In-app legal document viewer that renders inside the main window hierarchy so it shares
 * Campora's standard page transition and pinned top-left back button with zero title or flash.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LegalBrowserPage(
    startUrl: String,
    active: Boolean,
    onRegisterBackHandler: ((() -> Unit)?) -> Unit,
    onExternal: (String) -> Unit,
    onClose: () -> Unit
) {
    var current by rememberSaveable(startUrl) { mutableStateOf(startUrl) }
    var webMounted by remember(startUrl) { mutableStateOf(false) }
    var attempt by remember(startUrl) { mutableIntStateOf(0) }
    var activeAttempt by remember(startUrl) { mutableIntStateOf(0) }
    var loadFailed by remember(startUrl) { mutableStateOf(false) }
    var pageReady by remember(startUrl) { mutableStateOf(false) }
    var loading by remember(startUrl) { mutableStateOf(true) }
    var browser by remember(startUrl) { mutableStateOf<WebView?>(null) }
    val external by rememberUpdatedState(onExternal)
    val close by rememberUpdatedState(onClose)

    LaunchedEffect(startUrl) {
        withFrameNanos { webMounted = true }
    }

    fun back() {
        val view = browser
        if (!loadFailed && view != null && view.canGoBack()) view.goBack() else close()
    }

    BackHandler(enabled = active) { back() }

    val latestBack by rememberUpdatedState(::back)
    DisposableEffect(active) {
        if (active) {
            onRegisterBackHandler { latestBack() }
        }
        onDispose {
            if (active) onRegisterBackHandler(null)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(CampusPalette.lightBackground)
            .navigationBarsPadding()
    ) {
        // Pure top bar matching CampusFixedHeader height without a title; back disc is shared globally.
        Box(
            Modifier
                .fillMaxWidth()
                .background(CampusPalette.lightBackground)
                .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
                .height(68.dp)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(CampusPalette.lightBackground)
        ) {
            if (webMounted) {
                key(startUrl, attempt) {
                    val myAttempt = attempt
                    AndroidView(
                        modifier = Modifier.fillMaxSize().background(CampusPalette.lightBackground),
                        factory = { context ->
                            var hadError = false
                            WebView(context).apply {
                                browser = this
                                visibility = View.INVISIBLE
                                setBackgroundColor(android.graphics.Color.parseColor("#F2F2F7"))
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                fun fail(view: WebView?) {
                                    hadError = true
                                    loadFailed = true
                                    pageReady = false
                                    loading = false
                                    view?.stopLoading()
                                    view?.loadUrl("about:blank")
                                }
                                webViewClient = object : WebViewClient() {
                                    private fun isStale(view: WebView?): Boolean =
                                        myAttempt != activeAttempt || view !== browser

                                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                        if (isStale(view)) return true
                                        if (!request.isForMainFrame) return false
                                        val target = request.url.toString()
                                        if (legalPageTitle(target) != null) return false
                                        if (request.hasGesture() && request.url.scheme in setOf("https", "mailto")) {
                                            external(target)
                                        } else {
                                            fail(view)
                                        }
                                        return true
                                    }

                                    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                                        if (isStale(view) || url == "about:blank") return
                                        if (legalPageTitle(url) == null) {
                                            fail(view)
                                            return
                                        }
                                        hadError = false
                                        current = url
                                        loading = true
                                    }

                                    override fun onPageCommitVisible(view: WebView, url: String) {
                                        if (isStale(view) || hadError || url == "about:blank") return
                                        if (legalPageTitle(url) != null) {
                                            pageReady = true
                                            loadFailed = false
                                        }
                                    }

                                    override fun onPageFinished(view: WebView, url: String) {
                                        if (isStale(view) || url == "about:blank") return
                                        if (!hadError && legalPageTitle(url) != null) {
                                            pageReady = true
                                            loadFailed = false
                                            loading = false
                                        }
                                    }

                                    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                                        if (!isStale(view) && request.isForMainFrame) fail(view)
                                    }

                                    override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                                        if (!isStale(view) && request.isForMainFrame && response.statusCode >= 400) fail(view)
                                    }

                                    override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                                        handler.cancel()
                                        if (!isStale(view)) fail(view)
                                    }

                                    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                                        if (view === browser) browser = null
                                        if (myAttempt == activeAttempt) {
                                            loadFailed = true
                                            pageReady = false
                                            loading = false
                                        }
                                        return true
                                    }
                                }
                                loadUrl(current)
                            }
                        },
                        update = { view ->
                            view.visibility = if (pageReady && !loadFailed) View.VISIBLE else View.INVISIBLE
                        },
                        onRelease = { view ->
                            if (view === browser) browser = null
                            view.stopLoading()
                            view.destroy()
                        }
                    )
                }
            }
            if (loadFailed) {
                WebFailurePage {
                    if (!loading) {
                        loading = true
                        pageReady = false
                        activeAttempt = attempt + 1
                        attempt = activeAttempt
                    }
                }
            }
            if (loading) {
                LinearProgressIndicator(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(2.dp),
                    color = CampusPalette.lightAccent,
                    trackColor = Color.Transparent
                )
            }
        }
    }
}

package cn.campora.app

import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import cn.campora.app.design.CampusPalette

/** Keep the offline document out of the site's history and JavaScript context. */
@Composable
internal fun WebFailurePage(onRetry: () -> Unit) {
    val retry by rememberUpdatedState(onRetry)
    AndroidView(
        modifier = Modifier.fillMaxSize().background(CampusPalette.lightBackground),
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(android.graphics.Color.parseColor("#F2F2F7"))
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.blockNetworkLoads = true
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        if (request.isForMainFrame && request.url.toString() == "campora-retry://reload") retry()
                        return true
                    }
                }
                loadUrl("file:///android_asset/web/load_failed.html")
            }
        },
        onRelease = { it.destroy() }
    )
}

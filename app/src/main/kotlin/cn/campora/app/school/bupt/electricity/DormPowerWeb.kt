package cn.campora.app.school.bupt.electricity

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.view.MotionEvent
import android.view.View
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlin.coroutines.resume
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

/** A page-scoped client. No JavaScript interface, arbitrary URLs, payment or meter-refresh actions. */
@SuppressLint("SetJavaScriptEnabled")
internal class DormPowerWeb(context: Context) {
    val view: WebView = object : WebView(context) {
        // The invisible document must never receive a tap behind the Compose controls.
        override fun dispatchTouchEvent(event: MotionEvent) = false
        override fun dispatchGenericMotionEvent(event: MotionEvent) = false
    }.apply {
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        isFocusable = false
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.blockNetworkImage = true
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                !powerOrigin(request.url.toString())
        }
    }
    private val script = context.assets.open("school/bupt/electricity.js").bufferedReader().use { it.readText() }
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private fun checkNetwork() {
        if (connectivity?.activeNetwork == null) throw java.net.UnknownHostException()
    }

    private var current: DormRoom? = null
    private var record: PowerRecord? = null

    private suspend fun command(op: String, vararg values: Pair<String, Any>): Any {
        val args = JSONObject().apply { values.forEach { (k, v) -> put(k, v) } }
        val code = script + "(" + JSONObject.quote(op) + "," + args + ")"
        return withTimeoutOrNull(if (op == "start") 18000L else 10000L) {
            var answer: Any? = null
            while (answer == null) {
                if (powerOrigin(view.url)) {
                    val result = suspendCancellableCoroutine<String?> { continuation ->
                        view.evaluateJavascript(code) { if (continuation.isActive) continuation.resume(it) }
                    }
                    if (result != null && result != "null" && powerOrigin(view.url)) {
                        answer = JSONTokener(result).nextValue()
                    }
                }
                if (answer == null) delay(240)
            }
            answer
        } ?: error("Electricity page unavailable")
    }

    suspend fun start(prefix: List<String>) {
        checkNetwork()
        current = null
        record = null
        view.stopLoading()
        view.loadUrl(POWER_URL)
        command("start")
        prefix.forEachIndexed { index, name -> select(index, name) }
    }

    suspend fun options(depth: Int): List<String> {
        val data = command("options", "depth" to depth) as JSONArray
        return List(data.length()) { data.getString(it) }.filter { it.isNotBlank() }.distinct()
    }

    suspend fun select(depth: Int, value: String) {
        command("select", "depth" to depth, "value" to value)
    }

    suspend fun query(room: DormRoom, selected: Boolean = false): PowerReading {
        if (!selected) start(room.parts) else checkNetwork()
        command("submit", "address" to room.address)
        command("enter", "address" to room.address)
        command("meter", "meter" to room.meter)
        val data = command("read", "meter" to room.meter) as JSONObject
        val reading = PowerReading.parse(room, data)
        current = room
        return reading
    }

    suspend fun history(room: DormRoom, kind: PowerRecord, period: String?): PowerHistory {
        checkNetwork()
        if (current != room) query(room)
        if (record != kind) {
            record?.let { command("back", "path" to it.path) }
            command("history", "meter" to room.meter, "title" to kind.title)
            record = kind
        }
        if (period != null) {
            // Wait for the record screen to finish mounting when switching from a bill to its daily list.
            command("calendar", "path" to kind.path)
            command("period", "path" to kind.path, "period" to period)
        }
        delay(850)
        val data = command("rows", "path" to kind.path, "period" to period.orEmpty()) as JSONObject
        val rows = data.getJSONArray("rows")
        val actual = data.getString("period")
        require(kind.shift(actual, 0) == actual)
        return PowerHistory(actual, List(rows.length()) { index ->
            val row = rows.getJSONArray(index)
            List(row.length()) { row.getString(it).take(80) }
        })
    }

    fun invalidate() { current = null }
    fun close() {
        view.stopLoading()
        view.destroy()
    }
}

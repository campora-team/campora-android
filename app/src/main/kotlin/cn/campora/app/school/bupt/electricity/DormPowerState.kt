package cn.campora.app.school.bupt.electricity

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class DormPowerState(
    private val scope: CoroutineScope,
    private val store: DormPowerStore,
    private val web: DormPowerWeb
) {
    var reading by mutableStateOf<PowerReading?>(null)
    var cached by mutableStateOf(false)
    var busy by mutableStateOf(false)
    var message by mutableStateOf("")
    var picking by mutableStateOf(false)
    var parts by mutableStateOf(emptyList<String>())
    var choices by mutableStateOf(emptyList<String>())
    var record by mutableStateOf<PowerRecord?>(null)
    var history by mutableStateOf<PowerHistory?>(null)
    private var job: Job? = null

    private fun run(block: suspend () -> Unit) {
        if (busy) return
        message = ""
        busy = true
        job = scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: java.net.UnknownHostException) {
                web.invalidate()
                message = "当前离线，请联网后重试。"
            } catch (_: Exception) {
                web.invalidate()
                message = "暂时无法获取学校数据，请检查网络后重试。"
            } finally {
                busy = false
            }
        }
    }

    fun restore() = run {
        reading = store.read()
        reading?.let {
            cached = true
            update(it.room)
        }
    }

    private suspend fun update(room: DormRoom, selected: Boolean = false) {
        val result = web.query(room, selected)
        reading = result
        cached = false
        picking = false
        try {
            store.save(result)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            message = "已查到电费，但未能保存到本机。"
        }
    }

    fun reload() = run {
        reading?.let {
            cached = true
            update(it.room)
        }
    }

    fun pick(prefix: List<String> = emptyList()) = run {
        picking = true
        parts = prefix
        choices = emptyList()
        web.start(prefix)
        choices = web.options(parts.size)
    }

    fun choose(name: String) = run {
        require(name in choices)
        web.select(parts.size, name)
        parts = parts + name
        choices = emptyList()
        if (parts.size < 5) choices = web.options(parts.size)
    }

    fun confirm() = run {
        update(DormRoom(parts), selected = true)
    }

    fun show(kind: PowerRecord, period: String? = null) = run {
        val room = reading?.room ?: return@run
        record = kind
        history = null
        history = web.history(room, kind, period)
    }

    fun dismiss() {
        if (busy) {
            job?.cancel()
            web.invalidate()
        }
        picking = false
        record = null
        history = null
        message = ""
    }

    fun forget() = run {
        store.save(null)
        reading = null
        cached = false
        parts = emptyList()
        choices = emptyList()
        web.invalidate()
        web.view.loadUrl("about:blank")
    }
}

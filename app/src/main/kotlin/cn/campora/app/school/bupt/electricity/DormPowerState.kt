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
    var activeRecord by mutableStateOf(PowerRecord.DAILY)
    var dailyHistory by mutableStateOf<PowerHistory?>(null)
    var creditHistory by mutableStateOf<PowerHistory?>(null)
    var recordBusy by mutableStateOf(false)
    var recordError by mutableStateOf("")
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

    private suspend fun fetchRecordInternal(room: DormRoom, kind: PowerRecord, period: String? = null) {
        recordBusy = true
        recordError = ""
        try {
            val res = web.history(room, kind, period)
            if (kind == PowerRecord.DAILY) dailyHistory = res else creditHistory = res
        } catch (e: CancellationException) {
            throw e
        } catch (_: java.net.UnknownHostException) {
            recordError = "当前离线，请联网后重试。"
        } catch (_: Exception) {
            recordError = "暂时无法加载${kind.title}，请稍后重试。"
        } finally {
            recordBusy = false
        }
    }

    private suspend fun update(room: DormRoom, selected: Boolean = false) {
        val result = web.query(room, selected)
        reading = result
        cached = false
        picking = false
        if (selected) {
            dailyHistory = null
            creditHistory = null
            activeRecord = PowerRecord.DAILY
        }
        try {
            store.save(result)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            message = "已查到电费，但未能保存到本机。"
        }
        fetchRecordInternal(result.room, activeRecord, periodFor(activeRecord))
    }

    private fun periodFor(kind: PowerRecord): String? =
        if (kind == PowerRecord.DAILY) dailyHistory?.period else creditHistory?.period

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

    fun selectRecord(kind: PowerRecord) {
        activeRecord = kind
        recordError = ""
        val cachedForKind = if (kind == PowerRecord.DAILY) dailyHistory else creditHistory
        if (cachedForKind == null && !busy) {
            loadRecord(kind)
        }
    }

    fun loadRecord(kind: PowerRecord, period: String? = null) {
        val room = reading?.room ?: return
        activeRecord = kind
        if (busy) return
        busy = true
        job = scope.launch {
            try {
                fetchRecordInternal(room, kind, period)
            } finally {
                busy = false
            }
        }
    }

    fun dismiss() {
        if (busy) {
            job?.cancel()
            web.invalidate()
        }
        picking = false
        message = ""
    }

    fun forget() = run {
        store.save(null)
        reading = null
        cached = false
        dailyHistory = null
        creditHistory = null
        recordError = ""
        activeRecord = PowerRecord.DAILY
        parts = emptyList()
        choices = emptyList()
        web.invalidate()
        web.view.loadUrl("about:blank")
    }
}

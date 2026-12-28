package cn.campora.app.school.bupt.electricity

import android.content.Context
import cn.campora.app.data.KeyStoreAesGcmVault
import java.net.URI
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

internal const val POWER_URL = "https://shgyfk.bupt.edu.cn/h5/bindroom"

internal fun powerOrigin(url: String?): Boolean = runCatching {
    val uri = URI(url ?: return false)
    uri.scheme == "https" && uri.host == "shgyfk.bupt.edu.cn" &&
        uri.port in listOf(-1, 443) && uri.userInfo == null
}.getOrDefault(false)

internal data class DormRoom(val parts: List<String>) {
    init {
        require(parts.size == 5 && parts.first() == "沙河校区")
        require(parts.all { it.isNotBlank() && it.length <= 48 && '/' !in it && it.none(Char::isISOControl) })
    }
    val address = parts.joinToString("/")
    val meter = parts[1] + parts[2] + parts[4]
    val display = parts[1] + " " + parts[2] + " · " + parts[4].removeSuffix("室") + "室"
}

internal fun powerSwitchSummary(raw: String): String {
    val switches = raw.split(';', '；').map(String::trim).filter(String::isNotEmpty)
    if (switches.size > 1 && switches.all { it.matches(Regex("第[0-9]+路[：:]合闸")) })
        return "${switches.size} 路均合闸"
    return switches.joinToString("\n")
}

internal data class PowerReading(val room: DormRoom, val fields: Map<String, String>) {
    val balance = fields.getValue("balance")
    val updated = fields.getValue("updated")
    init {
        require(balance.toBigDecimalOrNull() != null && updated.isNotBlank())
    }

    fun encode(): String = JSONObject().put("room", JSONArray(room.parts))
        .put("fields", JSONObject(fields)).toString()

    companion object {
        fun parse(room: DormRoom, data: JSONObject): PowerReading {
            val keys = listOf("balance", "updated", "days", "usage", "price", "subsidy", "prepaid", "status")
            return PowerReading(room, keys.associateWith { data.optString(it).trim().take(180) })
        }
        fun decode(json: String): PowerReading {
            val data = JSONObject(json)
            val parts = data.getJSONArray("room")
            return parse(DormRoom(List(parts.length()) { parts.getString(it) }), data.getJSONObject("fields"))
        }
    }
}

internal enum class PowerRecord(val title: String, val path: String) {
    DAILY("用电明细", "/h5/energydetail"),
    CREDIT("充值流水", "/h5/chargerecords");

    fun shift(period: String, step: Int): String =
        if (this == CREDIT) (period.toInt() + step).toString()
        else YearMonth.parse(period).plusMonths(step.toLong()).toString()
}

internal data class DailyPowerPoint(
    val date: String,
    val kwh: Double,
    val kwhLabel: String,
    val costLabel: String
)

internal fun parseDailyTrendPoints(rows: List<List<String>>): List<DailyPowerPoint> =
    rows.mapNotNull { row ->
        if (row.size < 3) return@mapNotNull null
        val date = row[0].trim()
        val kwhLabel = row[1].trim()
        val numeric = kwhLabel.removeSuffix("度").trim().toDoubleOrNull() ?: return@mapNotNull null
        if (!numeric.isFinite() || numeric < 0.0) return@mapNotNull null
        DailyPowerPoint(
            date = date,
            kwh = numeric,
            kwhLabel = kwhLabel,
            costLabel = row[2].trim()
        )
    }.sortedBy { it.date }

internal data class PowerHistory(val period: String, val rows: List<List<String>>)

internal class DormPowerStore(context: Context) {
    private val vault = KeyStoreAesGcmVault(context.applicationContext, "bupt_dorm_power", "bupt_dorm_power_v1")
    suspend fun read() = withContext(Dispatchers.IO) {
        runCatching { vault.readString("reading")?.let(PowerReading::decode) }.getOrNull()
    }
    suspend fun save(reading: PowerReading?) = withContext(Dispatchers.IO) {
        if (reading == null) vault.remove("reading") else vault.writeString("reading", reading.encode())
    }
}

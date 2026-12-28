package cn.campora.app.school.bupt.electricity

import cn.campora.app.feature.home.AccessGate
import cn.campora.app.feature.home.CampusBusinessContext
import cn.campora.app.feature.home.CampusBusinessPolicy
import cn.campora.app.navigation.BusinessNavigation
import cn.campora.app.school.CampusSchools
import cn.campora.app.school.api.MobileAcademicState
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class DormPowerTest {
    private val sample = DormRoom(listOf("沙河校区", "示例园", "2号楼", "三层", "301"))

    @Test fun nativePublicServiceOnlyAtSupportedSchool() {
        fun access(id: String) = CampusBusinessPolicy.gate(CampusBusinessContext.resolve(
            CampusSchools.resolve(id), "", null, false, "", MobileAcademicState()
        ), "electricity")
        assertTrue(BusinessNavigation.isInternal("electricity"))
        assertEquals(AccessGate.OPEN, access("bupt"))
        assertEquals(AccessGate.UNSUPPORTED, access("tust"))
    }

    @Test fun restrictOriginToSchoolHttps() {
        assertTrue(powerOrigin(POWER_URL))
        assertFalse(powerOrigin("https://shgyfk.bupt.edu.cn.example.org/h5/bindroom"))
        assertFalse(powerOrigin("http://shgyfk.bupt.edu.cn/h5/bindroom"))
        assertFalse(powerOrigin("https://external@shgyfk.bupt.edu.cn/"))
        assertFalse(powerOrigin(null))
    }

    @Test fun cachePreservesRoomAndZeroBalanceWithoutPaymentData() {
        val reading = PowerReading.parse(sample, JSONObject()
            .put("balance", "0.00").put("updated", "2026-01-01 10:20:00").put("extra", "ignored"))
        assertEquals("示例园2号楼301", sample.meter)
        assertEquals("沙河校区/示例园/2号楼/三层/301", sample.address)
        assertEquals(reading, PowerReading.decode(reading.encode()))
        assertFalse(reading.encode().contains("ignored"))
    }

    @Test fun badDataCannotReplaceGoodCache() {
        assertTrue(runCatching { DormRoom(sample.parts.dropLast(1)) }.isFailure)
        assertTrue(runCatching { DormRoom(sample.parts.dropLast(1) + "1/2") }.isFailure)
        assertTrue(runCatching { PowerReading.parse(sample, JSONObject().put("balance", "--")) }.isFailure)
        assertTrue(runCatching { PowerReading.parse(sample, JSONObject().put("balance", "0")) }.isFailure)
    }

    @Test fun preserveAbnormalSwitchStates() {
        assertEquals("2 路均合闸", powerSwitchSummary("第1路：合闸;第2路：合闸;"))
        assertEquals("第1路：合闸\n第2路：分闸", powerSwitchSummary("第1路：合闸;第2路：分闸;"))
    }

    @Test fun periodNavigationCrossesYear() {
        assertEquals("2025-12", PowerRecord.DAILY.shift("2026-01", -1))
        assertEquals("2026-01", PowerRecord.DAILY.shift("2025-12", 1))
        assertEquals("2025", PowerRecord.CREDIT.shift("2026", -1))
    }

    @Test fun parseDailyTrendPointsSortsAndFiltersInvalidRows() {
        val points = parseDailyTrendPoints(
            listOf(
                listOf("12-26", "3.60 度", "¥1.76"),
                listOf("12-24", "4.62 度", "¥2.25"),
                listOf("12-25", "--", "—"),
                listOf("12-23")
            )
        )
        assertEquals(listOf("12-24", "12-26"), points.map { it.date })
        assertEquals(4.62, points.first().kwh, 0.001)
        assertEquals("¥2.25", points.first().costLabel)
    }
}

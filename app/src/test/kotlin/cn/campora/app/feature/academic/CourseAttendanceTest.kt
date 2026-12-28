package cn.campora.app.feature.academic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseAttendanceTest {
    @Test
    fun normalizeTrimmedCourseKey() {
        assertEquals("数据结构", normalizeAttendanceCourseKey("  数据结构  "))
    }

    @Test
    fun summarizeAndCountGroupByCourse() {
        val records = listOf(
            AttendanceRecord("1", "数据结构", "数据结构", AttendanceKind.ABSENCE, 5, "10-12", 100L),
            AttendanceRecord("2", "数据结构", "数据结构", AttendanceKind.ROLL_CALL, 6, "10-19", 200L),
            AttendanceRecord("3", "计算机网络", "计算机网络", AttendanceKind.ROLL_CALL, 7, "10-26", 300L),
            AttendanceRecord("4", "数据结构", "数据结构", AttendanceKind.ABSENCE, 8, "11-02", 400L)
        )
        val counts = attendanceCountsByCourse(records)
        assertEquals(2 to 1, counts["数据结构"])
        assertEquals(0 to 1, counts["计算机网络"])

        val summaries = summarizeAttendanceByCourse(records)
        assertEquals(listOf("数据结构", "计算机网络"), summaries.map { it.courseName })
        assertEquals(2, summaries.first().absenceCount)
        assertEquals(1, summaries.first().rollCallCount)
        assertEquals(listOf("4", "2", "1"), summaries.first().records.map { it.id })
    }

    @Test
    fun encodeDecodeRoundTripPreservesValidRecords() {
        val records = listOf(
            AttendanceRecord("a", "高数", "高数", AttendanceKind.ABSENCE, 3, "09-25", 1000L),
            AttendanceRecord("b", "线代", "线代", AttendanceKind.ROLL_CALL, 0, "09-26", 2000L)
        )
        val decoded = decodeAttendanceRecords(encodeAttendanceRecords(records))
        assertEquals(records, decoded)
        assertTrue(decodeAttendanceRecords("not-json").isEmpty())
    }
}

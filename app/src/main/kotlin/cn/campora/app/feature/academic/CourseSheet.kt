package cn.campora.app.feature.academic

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONObject
import cn.campora.app.data.*
import cn.campora.app.design.*

internal object CourseSheetInfo {
    const val fraction = .30f
    fun weeks(values: List<Int>): String {
        val sorted = values.filter { it > 0 }.distinct().sorted()
        if (sorted.isEmpty()) return "周次未提供"
        val ranges = mutableListOf<String>()
        var first = sorted.first()
        var last = first
        fun appendRange() { ranges += if (first == last) "$first" else "$first–$last" }
        for (value in sorted.drop(1)) {
            if (value != last + 1) { appendRange(); first = value }
            last = value
        }
        appendRange()
        return "第" + ranges.joinToString("、") + "周"
    }

    fun time(course: JSONObject): String {
        val day = course.optInt("day")
        val first = course.optInt("startSlot")
        val last = course.optInt("endSlot")
        val start = course.text("start")
        val end = course.text("end")
        return buildList {
            if (day in 1..7) add("周" + "一二三四五六日"[day - 1])
            if (start.isNotBlank() && end.isNotBlank()) add("$start – $end")
            if (first > 0 && last >= first) add(if (first == last) "第 $first 节" else "第 $first–$last 节")
        }.joinToString("   ·   ").ifBlank { "时间未提供" }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun CourseSheet(
    data: JSONObject,
    id: String,
    attendanceRecords: List<AttendanceRecord> = emptyList(),
    currentWeek: Int = 0,
    onRecordAttendance: ((courseName: String, kind: AttendanceKind) -> Unit)? = null,
    onDeleteAttendance: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val schedule = data.optJSONObject("academicSchedule")
    val course = schedule?.optJSONArray("courses").objects().firstOrNull { it.text("id") == id }
    val name = course?.text("name").orEmpty().ifBlank { if (course == null) "未找到该课程" else "未命名课程" }
    val dark = LocalCampusDark.current
    val colors = MaterialTheme.colorScheme
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = CampusPalette.card(dark),
        contentColor = colors.onSurface,
        tonalElevation = 0.dp,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            Modifier.fillMaxWidth()
                .wrapContentHeight()
                .heightIn(min = 216.dp)
                .semantics { paneTitle = "课程详情" }
                .navigationBarsPadding()
        ) {
            Box(
                Modifier.align(Alignment.CenterHorizontally)
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(36.dp, 4.dp)
                    .background(colors.onSurface.copy(alpha = .22f), CircleShape)
            )
            Column(
                Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 22.dp, end = 16.dp, bottom = 22.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Row(
                        Modifier.weight(1f).height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.width(4.dp)
                                .fillMaxHeight()
                                .padding(vertical = 3.dp)
                                .background(courseColor(name), CircleShape)
                        )
                        Text(
                            name,
                            Modifier.weight(1f).padding(start = 10.dp, end = 8.dp).semantics { heading() },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 21.sp,
                            lineHeight = 27.sp
                        )
                    }
                    Box(
                        Modifier.size(32.dp)
                            .background(CampusPalette.control(dark), CircleShape)
                            .campusClickable(role = androidx.compose.ui.semantics.Role.Button) {
                                scope.launch { state.hide(); if (!state.isVisible) onDismiss() }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, "关闭课程详情", Modifier.size(18.dp))
                    }
                }
                if (course != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        CourseSheetInfo.time(course),
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurfaceVariant
                    )
                    HorizontalDivider(
                        Modifier.padding(top = 14.dp, bottom = 10.dp, end = 6.dp),
                        thickness = .5.dp,
                        color = CampusPalette.divider(dark)
                    )
                    CourseField(SettingsGlyphs.location, "教室", course.text("room").ifBlank { "教室未提供" })
                    CourseField(SettingsGlyphs.account, "教师", course.text("teacher").ifBlank { "教师未提供" })
                    Row(Modifier.fillMaxWidth().padding(end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            CourseField(SettingsGlyphs.clock, "周次", CourseSheetInfo.weeks(course.optJSONArray("weeks").ints()))
                        }
                        Text(
                            if (schedule?.optBoolean("mobileLive") == true) "学校查询" else "上次同步",
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                    if (onRecordAttendance != null) {
                        val courseKey = normalizeAttendanceCourseKey(name)
                        val courseRecords = remember(attendanceRecords, courseKey) {
                            attendanceRecords.filter { it.courseKey == courseKey }.sortedByDescending { it.timestampMs }
                        }
                        val absCount = courseRecords.count { it.kind == AttendanceKind.ABSENCE }
                        val rollCount = courseRecords.count { it.kind == AttendanceKind.ROLL_CALL }
                        HorizontalDivider(
                            Modifier.padding(top = 12.dp, bottom = 12.dp, end = 6.dp),
                            thickness = .5.dp,
                            color = CampusPalette.divider(dark)
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(end = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(Color(0xFFFCECEB))
                                    .border(0.6.dp, Color(0xFFC83E37).copy(alpha = 0.16f), RoundedCornerShape(13.dp))
                                    .campusClickable(role = Role.Button) {
                                        onRecordAttendance(name, AttendanceKind.ABSENCE)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (absCount > 0) "记旷课 · $absCount" else "记旷课",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFC83E37)
                                )
                            }
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(Color(0xFFE6F0ED))
                                    .border(0.6.dp, Color(0xFF0E4F43).copy(alpha = 0.14f), RoundedCornerShape(13.dp))
                                    .campusClickable(role = Role.Button) {
                                        onRecordAttendance(name, AttendanceKind.ROLL_CALL)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (rollCount > 0) "记点名 · $rollCount" else "记点名",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF0E4F43)
                                )
                            }
                        }
                        if (courseRecords.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Column(
                                Modifier.fillMaxWidth().padding(end = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                courseRecords.take(6).forEach { rec ->
                                    val isAbs = rec.kind == AttendanceKind.ABSENCE
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(CampusPalette.control(dark).copy(alpha = 0.55f))
                                            .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            rec.kind.label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isAbs) Color(0xFFC83E37) else Color(0xFF0E4F43)
                                        )
                                        Text(
                                            if (rec.week > 0) "第 ${rec.week} 周 · ${rec.date}" else rec.date,
                                            Modifier.weight(1f),
                                            fontSize = 12.sp,
                                            color = colors.onSurfaceVariant
                                        )
                                        if (onDeleteAttendance != null) {
                                            Box(
                                                Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .campusClickable(role = Role.Button) { onDeleteAttendance(rec.id) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    "删除考勤记录",
                                                    tint = colors.onSurfaceVariant,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun CourseField(icon: ImageVector, label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, label, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, Modifier.padding(start = 11.dp, end = 6.dp), fontSize = 15.sp, lineHeight = 21.sp)
    }
}

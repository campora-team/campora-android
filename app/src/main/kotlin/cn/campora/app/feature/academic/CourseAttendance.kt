package cn.campora.app.feature.academic

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.campora.app.design.*
import cn.campora.app.school.SchoolConfirmationCard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

internal enum class AttendanceKind(val key: String, val label: String) {
    ABSENCE("absence", "旷课"),
    ROLL_CALL("roll_call", "点名");

    companion object {
        fun fromKey(key: String): AttendanceKind? = entries.firstOrNull { it.key == key }
    }
}

internal data class AttendanceRecord(
    val id: String,
    val courseKey: String,
    val courseName: String,
    val kind: AttendanceKind,
    val week: Int,
    val date: String,
    val timestampMs: Long
)

internal data class CourseAttendanceSummary(
    val courseKey: String,
    val courseName: String,
    val absenceCount: Int,
    val rollCallCount: Int,
    val records: List<AttendanceRecord>
)

internal fun normalizeAttendanceCourseKey(name: String): String = name.trim()

internal fun summarizeAttendanceByCourse(records: List<AttendanceRecord>): List<CourseAttendanceSummary> =
    records.groupBy { it.courseKey }
        .map { (key, list) ->
            val sorted = list.sortedByDescending { it.timestampMs }
            CourseAttendanceSummary(
                courseKey = key,
                courseName = sorted.first().courseName,
                absenceCount = sorted.count { it.kind == AttendanceKind.ABSENCE },
                rollCallCount = sorted.count { it.kind == AttendanceKind.ROLL_CALL },
                records = sorted
            )
        }
        .sortedWith(
            compareByDescending<CourseAttendanceSummary> { it.absenceCount + it.rollCallCount }
                .thenByDescending { it.records.firstOrNull()?.timestampMs ?: 0L }
        )

internal fun attendanceSummaryLabel(records: List<AttendanceRecord>): String {
    if (records.isEmpty()) return "暂无记录"
    val absences = records.count { it.kind == AttendanceKind.ABSENCE }
    val calls = records.count { it.kind == AttendanceKind.ROLL_CALL }
    return "旷课 $absences · 点名 $calls"
}

internal fun attendanceCountsByCourse(records: List<AttendanceRecord>): Map<String, Pair<Int, Int>> =
    records.groupBy { it.courseKey }.mapValues { (_, list) ->
        list.count { it.kind == AttendanceKind.ABSENCE } to
            list.count { it.kind == AttendanceKind.ROLL_CALL }
    }

internal fun encodeAttendanceRecords(records: List<AttendanceRecord>): String =
    JSONArray().apply {
        records.forEach { rec ->
            put(
                JSONObject()
                    .put("id", rec.id)
                    .put("courseKey", rec.courseKey)
                    .put("courseName", rec.courseName)
                    .put("kind", rec.kind.key)
                    .put("week", rec.week)
                    .put("date", rec.date)
                    .put("timestampMs", rec.timestampMs)
            )
        }
    }.toString()

internal fun decodeAttendanceRecords(raw: String): List<AttendanceRecord> = runCatching {
    val array = JSONArray(raw)
    buildList {
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val courseName = obj.optString("courseName").trim()
            val courseKey = obj.optString("courseKey").trim().ifBlank { normalizeAttendanceCourseKey(courseName) }
            val kind = AttendanceKind.fromKey(obj.optString("kind")) ?: continue
            val date = obj.optString("date").trim()
            if (id.isBlank() || courseName.isBlank() || courseKey.isBlank()) continue
            add(
                AttendanceRecord(
                    id = id,
                    courseKey = courseKey,
                    courseName = courseName,
                    kind = kind,
                    week = obj.optInt("week", 0).coerceAtLeast(0),
                    date = date,
                    timestampMs = obj.optLong("timestampMs", 0L)
                )
            )
        }
    }
}.getOrDefault(emptyList())

internal class CourseAttendanceRepository(
    private val storageDir: File,
    private val scope: CoroutineScope
) {
    private val dateFormatter = DateTimeFormatter.ofPattern("MM-dd")
    private val _records = MutableStateFlow<List<AttendanceRecord>>(emptyList())
    val records: StateFlow<List<AttendanceRecord>> = _records.asStateFlow()

    @Volatile
    private var activeSchoolId: String = "none"

    private fun fileFor(schoolId: String): File {
        val safe = schoolId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "none" }
        return File(storageDir, "$safe.json")
    }

    fun loadSchool(schoolId: String) {
        activeSchoolId = schoolId
        if (schoolId == "none") {
            _records.value = emptyList()
            return
        }
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val file = fileFor(schoolId)
                    if (file.isFile) decodeAttendanceRecords(file.readText()) else emptyList()
                }.getOrDefault(emptyList())
            }
            if (activeSchoolId == schoolId) {
                _records.value = loaded
            }
        }
    }

    private fun persist(schoolId: String, next: List<AttendanceRecord>) {
        if (schoolId == "none") return
        scope.launch(Dispatchers.IO) {
            runCatching {
                storageDir.mkdirs()
                val target = fileFor(schoolId)
                val temp = File(storageDir, "${target.name}.tmp")
                temp.writeText(encodeAttendanceRecords(next))
                if (!temp.renameTo(target)) {
                    temp.copyTo(target, overwrite = true)
                    temp.delete()
                }
            }
        }
    }

    fun record(
        courseName: String,
        kind: AttendanceKind,
        week: Int,
        date: String = LocalDate.now().format(dateFormatter)
    ) {
        val cleanName = courseName.trim()
        if (cleanName.isBlank() || activeSchoolId == "none") return
        val schoolId = activeSchoolId
        val entry = AttendanceRecord(
            id = UUID.randomUUID().toString(),
            courseKey = normalizeAttendanceCourseKey(cleanName),
            courseName = cleanName,
            kind = kind,
            week = week.coerceAtLeast(0),
            date = date,
            timestampMs = System.currentTimeMillis()
        )
        val next = listOf(entry) + _records.value
        _records.value = next
        persist(schoolId, next)
    }

    fun delete(recordId: String) {
        val schoolId = activeSchoolId
        val next = _records.value.filterNot { it.id == recordId }
        if (next.size == _records.value.size) return
        _records.value = next
        persist(schoolId, next)
    }

    fun clearAll() {
        val schoolId = activeSchoolId
        _records.value = emptyList()
        persist(schoolId, emptyList())
    }
}

private val AttendancePine = Color(0xFF0E4F43)
private val AttendanceJadeSoft = Color(0xFFE6F0ED)
private val AttendanceDanger = Color(0xFFC83E37)
private val AttendanceDangerSoft = Color(0xFFFCECEB)
private val AttendanceHairline = Color(0x0F1C1C1E)

@Composable
internal fun LocalAttendanceInfoPage(
    records: List<AttendanceRecord>,
    onDelete: (String) -> Unit,
    onClearAll: () -> Unit
) {
    val totalAbsences = remember(records) { records.count { it.kind == AttendanceKind.ABSENCE } }
    val totalRollCalls = remember(records) { records.count { it.kind == AttendanceKind.ROLL_CALL } }
    val summaries = remember(records) { summarizeAttendanceByCourse(records) }
    var expandedKey by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Dual summary card
        Row(
            Modifier
                .fillMaxWidth()
                .clip(CampusShapes.contentCard)
                .background(Color.White)
                .border(0.6.dp, AttendanceHairline, CampusShapes.contentCard)
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                Modifier.weight(1f).padding(vertical = 18.dp, horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    totalAbsences.toString(),
                    style = CampusTypography.coreValue.copy(
                        fontSize = 26.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (totalAbsences > 0) AttendanceDanger else ink
                )
                Text("总旷课次数", style = CampusTypography.caption, color = muted)
            }
            Box(Modifier.width(0.5.dp).fillMaxHeight(0.55f).background(CampusPalette.divider(false)))
            Column(
                Modifier.weight(1f).padding(vertical = 18.dp, horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    totalRollCalls.toString(),
                    style = CampusTypography.coreValue.copy(
                        fontSize = 26.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (totalRollCalls > 0) AttendancePine else ink
                )
                Text("总点名次数", style = CampusTypography.caption, color = muted)
            }
        }

        if (summaries.isEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(CampusShapes.contentCard)
                    .background(Color.White)
                    .border(0.6.dp, AttendanceHairline, CampusShapes.contentCard)
                    .padding(horizontal = 20.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("暂无旷课或点名记录", style = CampusTypography.listTitleMedium, color = ink)
                Text("在课程表点击任意课程即可一键记录", style = CampusTypography.caption, color = muted)
            }
        } else {
            Text(
                "按课程统计",
                style = CampusTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                color = muted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                summaries.forEach { summary ->
                    val expanded = expandedKey == summary.courseKey
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(CampusShapes.contentCard)
                            .background(Color.White)
                            .border(0.6.dp, AttendanceHairline, CampusShapes.contentCard)
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .campusClickable(role = Role.Button) {
                                    expandedKey = if (expanded) null else summary.courseKey
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                summary.courseName,
                                Modifier.weight(1f),
                                style = CampusTypography.listTitleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (summary.absenceCount > 0) {
                                Text(
                                    "旷课 ${summary.absenceCount}",
                                    style = CampusTypography.caption.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = AttendanceDanger,
                                    modifier = Modifier
                                        .clip(CampusShapes.pill)
                                        .background(AttendanceDangerSoft)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (summary.rollCallCount > 0) {
                                Text(
                                    "点名 ${summary.rollCallCount}",
                                    style = CampusTypography.caption.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = AttendancePine,
                                    modifier = Modifier
                                        .clip(CampusShapes.pill)
                                        .background(AttendanceJadeSoft)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        AnimatedVisibility(visible = expanded) {
                            Column(Modifier.fillMaxWidth()) {
                                summary.records.forEach { rec ->
                                    CampusDivider(startIndent = 16.dp)
                                    val isAbsence = rec.kind == AttendanceKind.ABSENCE
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            rec.kind.label,
                                            style = CampusTypography.caption.copy(
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = if (isAbsence) AttendanceDanger else AttendancePine,
                                            modifier = Modifier
                                                .clip(CampusShapes.pill)
                                                .background(if (isAbsence) AttendanceDangerSoft else AttendanceJadeSoft)
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                        Text(
                                            if (rec.week > 0) "第 ${rec.week} 周 · ${rec.date}" else rec.date,
                                            Modifier.weight(1f),
                                            style = CampusTypography.secondaryBody.copy(fontFeatureSettings = "tnum"),
                                            color = muted
                                        )
                                        Box(
                                            Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .campusClickable(role = Role.Button) { onDelete(rec.id) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "删除记录",
                                                tint = muted,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            CampusListGroup {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .campusClickable(role = Role.Button) { confirmClear = true }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "清空本机考勤记录",
                        style = CampusTypography.listTitleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AttendanceDanger
                    )
                }
            }
        }
        CampusHintNote("旷课与点名数据仅保存在本机，按学校独立存储，不会上传至云端。")
    }

    if (confirmClear) {
        SchoolConfirmationCard(
            title = "清空本机考勤记录？",
            message = "将删除当前学校保存在本机的全部旷课与点名记录，此操作无法撤销。",
            confirmLabel = "确认清空",
            panel = Color.White,
            ink = ink,
            muted = muted,
            confirmInk = AttendanceDanger,
            onDismiss = { confirmClear = false },
            onConfirm = {
                confirmClear = false
                expandedKey = null
                onClearAll()
            }
        )
    }
}

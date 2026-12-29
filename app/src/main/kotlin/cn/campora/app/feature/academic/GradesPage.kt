package cn.campora.app.feature.academic

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.campora.app.data.*
import cn.campora.app.design.*
import cn.campora.app.feature.home.Page
import cn.campora.app.school.api.*
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

private val GradePine = Color(0xFF0E4F43)
private val GradePineMid = Color(0xFF166556)
private val GradeSummaryInk = Color(0xFFFAF8F2)
private val GradeJadeSoft = Color(0xFFE6F0ED)
private val GradeHairline = Color(0x141C1C1E)

internal enum class GradeScoreTone { EXCELLENT, NORMAL, FAIL, PENDING }

internal enum class GradeSortMode(val label: String) {
    DEFAULT("默认"),
    SCORE_DESC("分数"),
    CREDIT_DESC("学分");

    fun next(): GradeSortMode = when (this) {
        DEFAULT -> SCORE_DESC
        SCORE_DESC -> CREDIT_DESC
        CREDIT_DESC -> DEFAULT
    }
}

internal data class GradeCourseItem(
    val name: String,
    val score: String,
    val credit: String,
    val gpa: String,
    val nature: String,
    val scoreValue: Double?,
    val creditValue: Double?,
    val gpaValue: Double?
)

internal data class GradeTermSummary(
    val totalCredits: Double,
    val courseCount: Int,
    val weightedAverage: Double?
)

internal data class GradeTrendPoint(
    val termId: String,
    val shortLabel: String,
    val gpa: Double
)

internal object GradesLogic {
    fun parseNumber(raw: String): Double? {
        val cleaned = raw.trim().replace(",", ".")
        if (cleaned.isEmpty()) return null
        return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    fun classifyScore(raw: String): GradeScoreTone {
        val text = raw.trim()
        if (text.isEmpty() || text == "未公布" || text == "未提供" || text == "-" || text == "—") {
            return GradeScoreTone.PENDING
        }
        val num = parseNumber(text)
        if (num != null) {
            return when {
                num >= 90.0 -> GradeScoreTone.EXCELLENT
                num < 60.0 -> GradeScoreTone.FAIL
                else -> GradeScoreTone.NORMAL
            }
        }
        val upper = text.uppercase(Locale.US)
        return when {
            upper in setOf("优", "优秀", "A", "A+", "A-") -> GradeScoreTone.EXCELLENT
            upper in setOf("不及格", "不合格", "未通过", "不通过", "F", "E") -> GradeScoreTone.FAIL
            else -> GradeScoreTone.NORMAL
        }
    }

    fun summarizeTerm(items: List<GradeCourseItem>): GradeTermSummary {
        var totalCredits = 0.0
        var weightedSum = 0.0
        var weightedCredits = 0.0
        items.forEach { item ->
            val credit = item.creditValue
            if (credit != null && credit > 0.0) {
                totalCredits += credit
                val score = item.scoreValue
                if (score != null) {
                    weightedSum += score * credit
                    weightedCredits += credit
                }
            }
        }
        val weightedAvg = if (weightedCredits > 0.0) weightedSum / weightedCredits else null
        return GradeTermSummary(
            totalCredits = totalCredits,
            courseCount = items.size,
            weightedAverage = weightedAvg
        )
    }

    fun filterAndSort(
        items: List<GradeCourseItem>,
        natureFilter: String,
        sortMode: GradeSortMode
    ): List<GradeCourseItem> {
        val filtered = if (natureFilter.isBlank()) items else items.filter { it.nature == natureFilter }
        return when (sortMode) {
            GradeSortMode.DEFAULT -> filtered
            GradeSortMode.SCORE_DESC -> filtered.sortedWith(
                compareByDescending<GradeCourseItem> { it.scoreValue ?: Double.NEGATIVE_INFINITY }
                    .thenBy { it.name }
            )
            GradeSortMode.CREDIT_DESC -> filtered.sortedWith(
                compareByDescending<GradeCourseItem> { it.creditValue ?: Double.NEGATIVE_INFINITY }
                    .thenBy { it.name }
            )
        }
    }

    fun shortTermLabel(termId: String): String {
        val m = Regex("""(\d{4})-\d{4}-(\d+)""").find(termId.trim())
        return if (m != null) {
            "${m.groupValues[1].takeLast(2)}-${m.groupValues[2]}"
        } else {
            termId.take(7)
        }
    }

    fun trendPoints(terms: List<JSONObject>): List<GradeTrendPoint> =
        terms.mapNotNull { term ->
            val id = term.text("id").trim()
            val gpa = parseNumber(term.text("gpa"))
            if (id.isNotBlank() && gpa != null && gpa > 0.0) {
                GradeTrendPoint(id, shortTermLabel(id), gpa)
            } else {
                null
            }
        }
            .distinctBy { it.termId }
            .sortedBy { it.termId }

    fun formatCredit(value: Double): String =
        if (value == value.toLong().toDouble()) value.toLong().toString()
        else String.format(Locale.US, "%.1f", value)
}

private fun parseGradeItems(report: JSONObject?): List<GradeCourseItem> =
    report?.optJSONArray("items").objects().map { c ->
        val score = c.text("score").ifBlank { "未公布" }
        val credit = c.text("credit").ifBlank { "未提供" }
        val gpa = c.text("gpa").ifBlank { "未提供" }
        GradeCourseItem(
            name = c.text("name"),
            score = score,
            credit = credit,
            gpa = gpa,
            nature = c.text("nature").trim(),
            scoreValue = GradesLogic.parseNumber(score),
            creditValue = GradesLogic.parseNumber(credit),
            gpaValue = GradesLogic.parseNumber(gpa)
        )
    }

@Composable
internal fun GradesPage(
    data: JSONObject,
    mobile: MobileAcademicState,
    repo: AcademicProvider,
    campus: String
) {
    val snapshot = data.optJSONObject("gradeSnapshot")
    val cachedTerms = snapshot?.optJSONArray("terms").objects()
    val online = mobile.connected && mobile.account != null
    var offlineSelected by rememberSaveable(snapshot?.text("fetchedAt")) {
        mutableStateOf(snapshot?.text("currentTerm").orEmpty())
    }
    val selected = if (online) mobile.gradeTerm else offlineSelected
    val live = if (online) mobile.grades else null
    val report = if (online) {
        val current = if (selected.isBlank()) {
            mobile.currentGradeTerm.ifBlank { live?.text("currentTerm").orEmpty() }
        } else {
            selected
        }
        live?.optJSONArray("terms").objects().firstOrNull { it.text("id") == current }
            ?: if (selected.isBlank() && live == null) {
                cachedTerms.firstOrNull { it.text("id") == snapshot?.text("currentTerm") }
            } else null
    } else {
        cachedTerms.firstOrNull { it.text("id") == offlineSelected } ?: cachedTerms.firstOrNull()
    }

    val allTermsForTrend = remember(live, cachedTerms) {
        val merged = (live?.optJSONArray("terms").objects() + cachedTerms)
        GradesLogic.trendPoints(merged)
    }
    val items = remember(report) { parseGradeItems(report) }
    val summary = remember(items) { GradesLogic.summarizeTerm(items) }
    val natures = remember(items) { items.map { it.nature }.filter { it.isNotBlank() }.distinct() }

    val termKey = report?.text("id").orEmpty()
    var natureFilter by rememberSaveable(termKey, natures) { mutableStateOf("") }
    var sortModeName by rememberSaveable(termKey) { mutableStateOf(GradeSortMode.DEFAULT.name) }
    val sortMode = remember(sortModeName) {
        runCatching { GradeSortMode.valueOf(sortModeName) }.getOrDefault(GradeSortMode.DEFAULT)
    }
    val displayed = remember(items, natureFilter, sortMode) {
        GradesLogic.filterAndSort(items, natureFilter, sortMode)
    }

    var selectedCourse by remember(report) { mutableStateOf<GradeCourseItem?>(null) }
    val dark = LocalCampusDark.current

    Page {
        if (online || cachedTerms.isNotEmpty()) {
            item(key = "grades-controls") {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f)) {
                        val saved = cachedTerms.map { it.text("id") }
                        AcademicTermPicker(
                            terms = if (online) mobile.terms + saved else saved,
                            selected = if (online) selected else termKey,
                            busy = online && mobile.busy,
                            includeCurrent = online,
                            currentTermHint = mobile.currentGradeTerm.ifBlank { snapshot?.text("currentTerm").orEmpty() }
                        ) {
                            if (online) repo.query(MobileQuery.GRADES, it, campus) else offlineSelected = it
                        }
                    }
                    if (online) {
                        CampusRefreshButton(
                            busy = MobileQuery.GRADES in mobile.activeQueries,
                            enabled = !mobile.busy,
                            contentDescription = "刷新成绩",
                            onClick = { repo.query(MobileQuery.GRADES, selected, campus) }
                        )
                    }
                }
            }
        }

        if (report != null) {
            item(key = "grades-summary") {
                GradeSummaryCard(
                    officialGpa = report.text("gpa").ifBlank { "未提供" },
                    summary = summary
                )
            }

            if (allTermsForTrend.size >= 2) {
                item(key = "grades-trend") {
                    GradeTrendChartCard(
                        points = allTermsForTrend,
                        currentTermId = termKey
                    )
                }
            }

            if (items.isNotEmpty()) {
                item(key = "grades-filter-bar") {
                    GradeFilterSortRow(
                        natures = natures,
                        selectedNature = natureFilter,
                        onSelectNature = { natureFilter = it },
                        sortMode = sortMode,
                        onCycleSort = { sortModeName = sortMode.next().name }
                    )
                }

                item(key = "grades-list-card") {
                    CampusListGroup {
                        displayed.forEachIndexed { index, course ->
                            if (index > 0) CampusDivider(startIndent = 16.dp)
                            GradeCourseRow(
                                course = course,
                                dark = dark,
                                onClick = { selectedCourse = course }
                            )
                        }
                    }
                }
            } else {
                item(key = "grades-empty-items") {
                    CampusHintNote("当前学期暂未公布课程成绩。")
                }
            }
        } else {
            item(key = "grades-empty") {
                CampusListGroup {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "尚未获取所选学期成绩",
                            style = CampusTypography.listTitleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            if (online) "可点击上方刷新重新读取学校教务系统。" else "完成统一身份认证并连接教务即可同步成绩。",
                            style = CampusTypography.secondaryBody,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item(key = "grades-footer") {
            val sourceData = if (report == null) null else live ?: snapshot
            AcademicFooterNote(
                source = when {
                    report == null -> "成绩查询"
                    live != null -> "学校移动教务"
                    else -> "本地缓存"
                },
                detail = termKey,
                fetchedAt = sourceData?.text("fetchedAt").orEmpty(),
                statusPrefix = if (online && MobileQuery.GRADES in mobile.failedQueries) "最近一次刷新失败 · " else "",
                disclaimer = "成绩与学分仅供参考，请以学校官方教务系统为准。",
                color = CampusPalette.muted(dark)
            )
        }
    }

    selectedCourse?.let { course ->
        GradeDetailBottomSheet(
            course = course,
            totalTermCredits = summary.totalCredits,
            dark = dark,
            onDismiss = { selectedCourse = null }
        )
    }
}

@Composable
private fun GradeSummaryCard(
    officialGpa: String,
    summary: GradeTermSummary
) {
    Column(
        Modifier.fillMaxWidth()
            .background(Brush.linearGradient(listOf(GradePine, GradePineMid)), CampusShapes.heroCard)
            .padding(horizontal = 18.dp, vertical = 17.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("学期 GPA", Modifier.weight(1f), style = CampusTypography.listTitleMedium, color = GradeSummaryInk)
            Text(
                officialGpa,
                color = GradeSummaryInk,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(Modifier.fillMaxWidth().height(0.8.dp).background(Color.White.copy(alpha = 0.18f)))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GradeMetricCell(
                label = "总学分",
                value = if (summary.totalCredits > 0.0) GradesLogic.formatCredit(summary.totalCredits) else "—",
                modifier = Modifier.weight(1f)
            )
            GradeMetricCell(
                label = "课程门数",
                value = summary.courseCount.toString(),
                modifier = Modifier.weight(1f)
            )
            GradeMetricCell(
                label = "加权均分",
                value = summary.weightedAverage?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun GradeMetricCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            style = CampusTypography.caption,
            color = Color.White.copy(alpha = 0.78f)
        )
        Text(
            value,
            style = CampusTypography.sectionTitle.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = GradeSummaryInk,
            maxLines = 1
        )
    }
}

@Composable
private fun GradeTrendChartCard(
    points: List<GradeTrendPoint>,
    currentTermId: String
) {
    val defaultIdx = remember(points, currentTermId) {
        points.indexOfFirst { it.termId == currentTermId }.takeIf { it >= 0 } ?: points.lastIndex
    }
    var activeIndex by remember(points, currentTermId) { mutableIntStateOf(defaultIdx) }
    val active = points.getOrElse(activeIndex) { points.last() }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(CampusShapes.contentCard)
            .background(CampusPalette.card(LocalCampusDark.current))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "学期 GPA 趋势",
                style = CampusTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                color = CampusPalette.lightMuted
            )
            Text(
                String.format(Locale.US, "%s · %.2f", active.shortLabel, active.gpa),
                style = CampusTypography.badge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = GradePine,
                modifier = Modifier
                    .clip(CampusShapes.pill)
                    .background(GradeJadeSoft)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }

        Canvas(
            Modifier
                .fillMaxWidth()
                .height(112.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val padX = 12.dp.toPx()
                        val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                        val step = usableW / (points.size - 1).coerceAtLeast(1)
                        val nearest = ((offset.x - padX) / step).roundToInt().coerceIn(0, points.lastIndex)
                        activeIndex = nearest
                    }
                }
        ) {
            val padX = 12.dp.toPx()
            val padTop = 14.dp.toPx()
            val padBottom = 10.dp.toPx()
            val w = size.width
            val h = size.height
            val chartW = (w - padX * 2f).coerceAtLeast(1f)
            val chartH = (h - padTop - padBottom).coerceAtLeast(1f)

            val minVal = (points.minOf { it.gpa } - 0.35).coerceAtLeast(0.0)
            val maxVal = (points.maxOf { it.gpa } + 0.35).coerceAtLeast(minVal + 0.6)
            val span = (maxVal - minVal).coerceAtLeast(0.5)

            val coords = points.mapIndexed { idx, p ->
                val x = padX + (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * chartW
                val normY = ((p.gpa - minVal) / span).toFloat().coerceIn(0f, 1f)
                Offset(x, padTop + (1f - normY) * chartH)
            }

            val guideEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            listOf(padTop, padTop + chartH * 0.5f, h - padBottom).forEach { gy ->
                drawLine(
                    color = Color(0x111C1C1E),
                    start = Offset(padX, gy),
                    end = Offset(w - padX, gy),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = guideEffect
                )
            }

            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 0 until coords.lastIndex) {
                    val p0 = coords.getOrElse(i - 1) { coords[i] }
                    val p1 = coords[i]
                    val p2 = coords[i + 1]
                    val p3 = coords.getOrElse(i + 2) { p2 }
                    val cp1x = p1.x + (p2.x - p0.x) / 6f
                    val cp1y = (p1.y + (p2.y - p0.y) / 6f).coerceIn(padTop, h - padBottom)
                    val cp2x = p2.x - (p3.x - p1.x) / 6f
                    val cp2y = (p2.y - (p3.y - p1.y) / 6f).coerceIn(padTop, h - padBottom)
                    cubicTo(cp1x, cp1y, cp2x, cp2y, p2.x, p2.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, h - padBottom)
                lineTo(coords.first().x, h - padBottom)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(GradePine.copy(alpha = 0.20f), Color.Transparent),
                    startY = padTop,
                    endY = h - padBottom
                )
            )
            drawPath(
                path = linePath,
                color = GradePine,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            coords.forEachIndexed { idx, pt ->
                if (idx == activeIndex) {
                    drawCircle(GradePine.copy(alpha = 0.16f), radius = 8.dp.toPx(), center = pt)
                    drawCircle(Color.White, radius = 4.5.dp.toPx(), center = pt)
                    drawCircle(GradePine, radius = 4.5.dp.toPx(), center = pt, style = Stroke(width = 2.2.dp.toPx()))
                } else {
                    drawCircle(GradePine.copy(alpha = 0.65f), radius = 2.6.dp.toPx(), center = pt)
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(points.first().shortLabel, style = CampusTypography.badge, color = CampusPalette.lightInactiveGlyph)
            if (points.size > 2) {
                Text(points[points.size / 2].shortLabel, style = CampusTypography.badge, color = CampusPalette.lightInactiveGlyph)
            }
            Text(points.last().shortLabel, style = CampusTypography.badge, color = CampusPalette.lightInactiveGlyph)
        }
    }
}

@Composable
private fun GradeFilterSortRow(
    natures: List<String>,
    selectedNature: String,
    onSelectNature: (String) -> Unit,
    sortMode: GradeSortMode,
    onCycleSort: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (natures.size > 1) {
            Row(
                Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChipPill("全部", selectedNature.isBlank()) { onSelectNature("") }
                natures.forEach { nature ->
                    FilterChipPill(nature, selectedNature == nature) { onSelectNature(nature) }
                }
            }
        } else {
            Text(
                "课程明细",
                style = CampusTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                color = CampusPalette.lightMuted,
                modifier = Modifier.weight(1f).padding(start = 4.dp)
            )
        }

        Text(
            "排序：${sortMode.label}",
            style = CampusTypography.badge.copy(fontWeight = FontWeight.SemiBold),
            color = if (sortMode == GradeSortMode.DEFAULT) CampusPalette.lightMuted else GradePine,
            modifier = Modifier
                .clip(CampusShapes.pill)
                .background(if (sortMode == GradeSortMode.DEFAULT) Color.White else GradeJadeSoft)
                .border(0.6.dp, if (sortMode == GradeSortMode.DEFAULT) GradeHairline else GradePine.copy(alpha = 0.2f), CampusShapes.pill)
                .campusClickable(role = Role.Button, onClick = onCycleSort)
                .padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun FilterChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        style = CampusTypography.badge.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
        color = if (selected) GradePine else CampusPalette.lightMuted,
        modifier = Modifier
            .clip(CampusShapes.pill)
            .background(if (selected) GradeJadeSoft else Color.White)
            .border(0.6.dp, if (selected) GradePine.copy(alpha = 0.22f) else GradeHairline, CampusShapes.pill)
            .campusClickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

@Composable
private fun GradeCourseRow(
    course: GradeCourseItem,
    dark: Boolean,
    onClick: () -> Unit
) {
    val scoreColor = when (GradesLogic.classifyScore(course.score)) {
        GradeScoreTone.EXCELLENT -> GradePine
        GradeScoreTone.FAIL -> CampusPalette.danger(dark)
        GradeScoreTone.PENDING -> CampusPalette.muted(dark)
        GradeScoreTone.NORMAL -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        Modifier
            .fillMaxWidth()
            .campusClickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                course.name,
                style = CampusTypography.listTitleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "学分 ${course.credit} · 绩点 ${course.gpa}",
                    style = CampusTypography.caption.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                if (course.nature.isNotBlank()) {
                    Text(
                        course.nature,
                        style = CampusTypography.badge.copy(fontSize = 10.5.sp),
                        color = CampusPalette.lightMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFEEEEF3))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
        Text(
            course.score,
            style = CampusTypography.sectionTitle.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = scoreColor,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GradeDetailBottomSheet(
    course: GradeCourseItem,
    totalTermCredits: Double,
    dark: Boolean,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scoreColor = when (GradesLogic.classifyScore(course.score)) {
        GradeScoreTone.EXCELLENT -> GradePine
        GradeScoreTone.FAIL -> CampusPalette.danger(dark)
        GradeScoreTone.PENDING -> CampusPalette.muted(dark)
        GradeScoreTone.NORMAL -> MaterialTheme.colorScheme.onSurface
    }
    val creditShare = if (course.creditValue != null && course.creditValue > 0.0 && totalTermCredits > 0.0) {
        String.format(Locale.US, "%.1f%%", (course.creditValue / totalTermCredits) * 100.0)
    } else "—"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CampusPalette.lightBackground,
        contentColor = CampusPalette.lightInk,
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 2.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(Color(0x241C1C1E))
            )
        },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (course.nature.isNotBlank()) {
                        Text(
                            course.nature,
                            style = CampusTypography.badge.copy(fontWeight = FontWeight.SemiBold),
                            color = GradePine,
                            modifier = Modifier
                                .clip(CampusShapes.pill)
                                .background(GradeJadeSoft)
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        course.name,
                        style = CampusTypography.coreValue.copy(fontSize = 20.sp, lineHeight = 26.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(0.6.dp, GradeHairline, CircleShape)
                        .campusClickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "关闭",
                        tint = CampusPalette.lightMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(CampusShapes.contentCard)
                    .background(Color.White)
                    .border(0.6.dp, GradeHairline, CampusShapes.contentCard)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("最终成绩", style = CampusTypography.secondaryBody, color = CampusPalette.lightMuted)
                Text(
                    course.score,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = scoreColor
                )
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(CampusShapes.contentCard)
                    .background(Color.White)
                    .border(0.6.dp, GradeHairline, CampusShapes.contentCard)
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SheetMetric("学分", course.credit, Modifier.weight(1f))
                Box(Modifier.width(0.8.dp).height(28.dp).background(GradeHairline))
                SheetMetric("绩点", course.gpa, Modifier.weight(1f))
                Box(Modifier.width(0.8.dp).height(28.dp).background(GradeHairline))
                SheetMetric("学分占比", creditShare, Modifier.weight(1f))
            }

            CampusHintNote("成绩与学分来自学校教务系统，仅供查询参考。")
        }
    }
}

@Composable
private fun SheetMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            value,
            style = CampusTypography.sectionTitle.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(label, style = CampusTypography.badge, color = CampusPalette.lightMuted)
    }
}

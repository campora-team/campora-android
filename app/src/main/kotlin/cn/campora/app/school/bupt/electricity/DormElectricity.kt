package cn.campora.app.school.bupt.electricity

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import cn.campora.app.design.*
import cn.campora.app.feature.home.*
import cn.campora.app.school.SchoolConfirmationCard
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs

private val PowerPine = Color(0xFF0E4F43)
private val PowerPineMid = Color(0xFF166556)
private val PowerJadeSoft = Color(0xFFE6F0ED)
private val PowerHairline = Color(0x0F1C1C1E)
private val PowerDanger = Color(0xFFC83E37)

@Composable
internal fun DormElectricity(@Suppress("UNUSED_PARAMETER") open: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { runCatching { DormPowerWeb(context) }.getOrNull() }
    if (engine == null) {
        Page {
            item { Heading("宿舍电费", "请更新系统 WebView 后重试") }
            item { CampusHintNote("当前设备的系统 WebView 不可用，暂无法查询宿舍电费。") }
        }
        return
    }
    val state = remember(engine) { DormPowerState(scope, DormPowerStore(context), engine) }
    var removing by remember { mutableStateOf(false) }
    LaunchedEffect(state) { state.restore() }
    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { engine.view },
            modifier = Modifier.matchParentSize().alpha(0f),
            onRelease = { engine.close() }
        )
        Page {
            val data = state.reading
            item(key = "power-header") {
                if (data == null) Heading("沙河公寓", "北京邮电大学 · 水电缴费系统")
                else Row(
                    Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            data.room.display,
                            style = CampusTypography.coreValue.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                            color = CampusPalette.lightInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "沙河校区 · " + data.room.parts[3],
                            style = CampusTypography.caption,
                            color = CampusPalette.lightMuted
                        )
                    }
                    Text(
                        "更换房间",
                        style = CampusTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = if (state.busy) CampusPalette.lightMuted else PowerPine,
                        modifier = Modifier
                            .clip(CampusShapes.pill)
                            .background(PowerJadeSoft)
                            .border(0.6.dp, PowerPine.copy(alpha = 0.12f), CampusShapes.pill)
                            .campusClickable(enabled = !state.busy, role = Role.Button) { state.pick() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            if (data == null) {
                item(key = "power-empty-hero") {
                    PowerCard {
                        Icon(ColorSettingsGlyphs.electricity, null, Modifier.size(38.dp), tint = Color.Unspecified)
                        Spacer(Modifier.height(10.dp))
                        Text("选择你的宿舍", style = CampusTypography.coreValue.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "查看电费余额、预计可用天数与每日用电趋势",
                            style = CampusTypography.secondaryBody,
                            color = Color.White.copy(alpha = 0.84f)
                        )
                    }
                }
                item(key = "power-pick-cta") {
                    CampusButton("选择房间", Modifier.fillMaxWidth(), busy = state.busy) { state.pick() }
                }
            } else {
                item(key = "power-hero") {
                    PowerCard {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "剩余电费（元）",
                                Modifier.weight(1f),
                                style = CampusTypography.caption,
                                color = Color.White.copy(alpha = 0.80f)
                            )
                            Text(
                                if (state.cached) "上次查询" else "学校数据",
                                style = CampusTypography.caption.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                                color = Color(0xFFFAF8F2),
                                modifier = Modifier
                                    .clip(CampusShapes.pill)
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            data.balance,
                            fontSize = 42.sp,
                            lineHeight = 48.sp,
                            fontWeight = FontWeight.Bold,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                        HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Metric("预计可用", data.fields["days"].orEmpty(), " 天", Modifier.weight(1f))
                            Metric("累计用电", data.fields["usage"].orEmpty(), " 度", Modifier.weight(1.2f))
                        }
                    }
                }
                item(key = "power-updated-row") {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "更新于 " + data.updated,
                            Modifier.weight(1f),
                            style = CampusTypography.caption,
                            color = CampusPalette.lightMuted
                        )
                        Text(
                            if (state.busy) "查询中…" else "重新查询",
                            style = CampusTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = if (state.busy) CampusPalette.lightMuted else PowerPine,
                            modifier = Modifier
                                .clip(CampusShapes.pill)
                                .campusClickable(enabled = !state.busy, role = Role.Button, onClick = state::reload)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (!state.picking && state.message.isNotEmpty()) {
                    item(key = "power-warning") { CampusHintNote(state.message, color = CampusPalette.lightWarning) }
                }
                item(key = "power-record-tabs") {
                    CampusSegmentedControl(
                        options = listOf(
                            PowerRecord.DAILY to PowerRecord.DAILY.title,
                            PowerRecord.CREDIT to PowerRecord.CREDIT.title
                        ),
                        selectedOption = state.activeRecord,
                        modifier = Modifier.fillMaxWidth(),
                        onSelect = state::selectRecord
                    )
                }
                item(key = "power-records-inline") {
                    val kind = state.activeRecord
                    val history = if (kind == PowerRecord.DAILY) state.dailyHistory else state.creditHistory
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        when {
                            history != null -> Records(kind, history, loading = state.recordBusy) { period ->
                                state.loadRecord(kind, period)
                            }
                            state.recordBusy || state.busy -> Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(CampusShapes.contentCard)
                                    .background(Color.White)
                                    .border(0.6.dp, PowerHairline, CampusShapes.contentCard)
                                    .height(140.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(Modifier.size(24.dp), color = PowerPine, strokeWidth = 2.4.dp)
                            }
                            state.recordError.isNotBlank() -> Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(CampusShapes.contentCard)
                                    .background(Color.White)
                                    .border(0.6.dp, PowerHairline, CampusShapes.contentCard)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CampusHintNote(state.recordError)
                                CampusButton("重新加载", Modifier.fillMaxWidth(), style = CampusButtonStyle.SECONDARY) {
                                    state.loadRecord(kind)
                                }
                            }
                            else -> Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(CampusShapes.contentCard)
                                    .background(Color.White)
                                    .border(0.6.dp, PowerHairline, CampusShapes.contentCard)
                                    .padding(horizontal = 16.dp, vertical = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "点击上方重新加载${kind.title}",
                                    style = CampusTypography.secondaryBody,
                                    color = CampusPalette.lightMuted
                                )
                            }
                        }
                    }
                }
                item(key = "power-meter-info") {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            "电表信息",
                            style = CampusTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = CampusPalette.lightMuted,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        CampusListGroup {
                            val entries = listOf(
                                "预付费余额" to "prepaid",
                                "补助电余额" to "subsidy",
                                "单价" to "price",
                                "表计状态" to "status"
                            )
                            entries.forEachIndexed { idx, (name, key) ->
                                if (idx > 0) CampusDivider(startIndent = CampusSpacing.rowHorizontal)
                                val raw = data.fields[key].orEmpty()
                                val display = when {
                                    raw.isBlank() -> "—"
                                    key == "status" -> powerSwitchSummary(raw)
                                    key == "price" -> raw.replace("(元)/度", " 元/度")
                                    else -> "¥$raw"
                                }
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(name, style = CampusTypography.secondaryBody, color = CampusPalette.lightMuted)
                                    Text(
                                        display,
                                        Modifier.weight(1f),
                                        textAlign = TextAlign.End,
                                        style = CampusTypography.secondaryBody.copy(
                                            fontWeight = FontWeight.Medium,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (key == "status" && display.contains("均合闸")) PowerPine else CampusPalette.lightInk
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "power-remove") {
                    CampusListGroup {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .campusClickable(enabled = !state.busy, role = Role.Button) { removing = true }
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "移除本机房间",
                                style = CampusTypography.listTitleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = PowerDanger
                            )
                        }
                    }
                }
            }
            if (data == null && !state.picking && state.message.isNotEmpty()) {
                item(key = "power-error") { CampusHintNote(state.message, color = CampusPalette.lightDanger) }
            }
            item(key = "power-footnote") {
                CampusHintNote("房间与最近一次查询结果仅加密保存在本机；重新查询读取学校已有数据，不消耗主动抄表次数。")
            }
        }
    }
    if (state.picking) PowerSheet(state)
    if (removing) {
        SchoolConfirmationCard(
            title = "移除本机房间？",
            message = "将删除本机保存的房间和电费结果，学校的电表及账户不受影响。",
            confirmLabel = "移除",
            panel = Color.White,
            ink = CampusPalette.lightInk,
            muted = CampusPalette.lightMuted,
            confirmInk = PowerDanger,
            onDismiss = { removing = false },
            onConfirm = {
                removing = false
                state.forget()
            }
        )
    }
}

@Composable
private fun PowerCard(content: @Composable ColumnScope.() -> Unit) {
    val brush = Brush.linearGradient(listOf(PowerPine, PowerPineMid))
    CompositionLocalProvider(LocalContentColor provides Color(0xFFFAF8F2)) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(brush, CampusShapes.heroCard)
                .padding(horizontal = 18.dp, vertical = 17.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
private fun Metric(label: String, value: String, unit: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = CampusTypography.caption, color = Color.White.copy(alpha = 0.78f))
        val amount = value.toBigDecimalOrNull()?.stripTrailingZeros()?.toPlainString()
        Text(
            if (amount == null) "—" else amount + unit,
            style = CampusTypography.sectionTitle.copy(
                fontSize = 16.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PowerSheet(state: DormPowerState) {
    val titles = listOf("选择校区", "选择园区", "选择楼栋", "选择楼层", "选择房间", "确认房间")
    ModalBottomSheet(
        onDismissRequest = state::dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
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
                .padding(horizontal = 16.dp)
                .padding(top = 6.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    titles[state.parts.size.coerceAtMost(titles.lastIndex)],
                    Modifier.weight(1f),
                    style = CampusTypography.sectionTitle.copy(fontSize = 18.5.sp, fontWeight = FontWeight.Bold),
                    color = CampusPalette.lightInk
                )
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(0.6.dp, PowerHairline, CircleShape)
                        .campusClickable(role = Role.Button, onClick = state::dismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Close, "关闭", tint = CampusPalette.lightInk, modifier = Modifier.size(16.dp))
                }
            }
            if (state.parts.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.parts.forEach { part ->
                        Text(
                            part,
                            style = CampusTypography.caption.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                            color = CampusPalette.lightMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(CampusShapes.pill)
                                .background(Color.White)
                                .border(0.6.dp, PowerHairline, CampusShapes.pill)
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            when {
                state.busy -> Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp), color = PowerPine, strokeWidth = 2.5.dp)
                }
                state.message.isNotBlank() -> {
                    CampusHintNote(state.message)
                    CampusButton("重试", Modifier.fillMaxWidth()) {
                        state.pick()
                    }
                }
                else -> {
                    val depth = state.parts.size
                    if (depth == 5) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CampusButton("上一步", Modifier.weight(1f), style = CampusButtonStyle.SECONDARY) {
                                state.pick(state.parts.dropLast(1))
                            }
                            CampusButton("查询并保存", Modifier.weight(1.5f)) { state.confirm() }
                        }
                    } else key(depth) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.choices) { choice ->
                                Box(
                                    Modifier
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(Color.White)
                                        .border(0.6.dp, PowerHairline, RoundedCornerShape(13.dp))
                                        .campusClickable(role = Role.Button) { state.choose(choice) }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        choice,
                                        style = CampusTypography.secondaryBody.copy(fontWeight = FontWeight.Medium),
                                        color = CampusPalette.lightInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                        if (depth > 0) {
                            CampusButton(
                                "上一步",
                                Modifier.fillMaxWidth(),
                                style = CampusButtonStyle.SECONDARY
                            ) { state.pick(state.parts.dropLast(1)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Records(
    kind: PowerRecord,
    data: PowerHistory,
    loading: Boolean = false,
    change: (String) -> Unit
) {
    val yearly = kind == PowerRecord.CREDIT
    val now = YearMonth.now(ZoneId.of("Asia/Shanghai"))
    val latest = if (yearly) now.year.toString() else now.toString()
    val canNext = data.period < latest

    // Unified period pill bar
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CampusShapes.pill)
            .background(Color.White)
            .border(0.6.dp, PowerHairline, CampusShapes.pill)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "‹",
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = if (loading) Color(0xFFC2C0B9) else PowerPine,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .campusClickable(enabled = !loading, role = Role.Button) { change(kind.shift(data.period, -1)) }
                .wrapContentHeight(Alignment.CenterVertically)
        )
        Text(
            if (loading) "${data.period} · 加载中" else data.period,
            style = CampusTypography.listTitleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = CampusPalette.lightInk
        )
        Text(
            "›",
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = if (canNext && !loading) PowerPine else Color(0xFFC2C0B9),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .campusClickable(enabled = canNext && !loading, role = Role.Button) { change(kind.shift(data.period, 1)) }
                .wrapContentHeight(Alignment.CenterVertically)
        )
    }

    if (data.rows.isEmpty()) {
        CampusHintNote("学校暂未返回该时段的记录。")
        return
    }

    if (kind == PowerRecord.DAILY) {
        val trendPoints = remember(data.period, data.rows) { parseDailyTrendPoints(data.rows) }
        var selectedDate by remember(data.period, trendPoints) { mutableStateOf(trendPoints.lastOrNull()?.date) }
        if (trendPoints.size >= 2) {
            val activeIndex = trendPoints.indexOfFirst { it.date == selectedDate }.coerceAtLeast(trendPoints.lastIndex)
            DailyPowerTrendChart(
                points = trendPoints,
                activeIndex = activeIndex,
                onSelect = { idx -> selectedDate = trendPoints.getOrNull(idx)?.date }
            )
        }
        CampusListGroup {
            Column(Modifier.fillMaxWidth()) {
                data.rows.forEachIndexed { i, row ->
                    if (i > 0) CampusDivider(startIndent = 14.dp)
                    val date = row.first()
                    val isSelected = selectedDate != null && date == selectedDate
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(if (isSelected) Color(0xFFEEF5F3) else Color.Transparent)
                            .campusClickable(role = Role.Button) { selectedDate = date }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            date,
                            Modifier.width(56.dp),
                            style = CampusTypography.secondaryBody.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = CampusPalette.lightInk
                        )
                        Text(
                            row.getOrNull(1).orEmpty(),
                            Modifier.weight(1f),
                            style = CampusTypography.secondaryBody.copy(fontFeatureSettings = "tnum"),
                            color = CampusPalette.lightMuted
                        )
                        Text(
                            row.last(),
                            style = CampusTypography.secondaryBody.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = PowerPine
                        )
                    }
                }
            }
        }
    } else {
        CampusListGroup {
            Column(Modifier.fillMaxWidth()) {
                data.rows.forEachIndexed { i, row ->
                    if (i > 0) CampusDivider(startIndent = 14.dp)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(row.first(), style = CampusTypography.listTitleMedium, color = CampusPalette.lightInk)
                            Text(
                                row.getOrNull(1).orEmpty(),
                                style = CampusTypography.caption.copy(fontFeatureSettings = "tnum"),
                                color = CampusPalette.lightMuted
                            )
                        }
                        Text(
                            row.last(),
                            style = CampusTypography.listTitleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = PowerPine
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyPowerTrendChart(
    points: List<DailyPowerPoint>,
    activeIndex: Int,
    onSelect: (Int) -> Unit
) {
    val totalKwh = remember(points) { points.sumOf { it.kwh } }
    val avgKwh = remember(points) { totalKwh / points.size }
    val active = points.getOrElse(activeIndex) { points.last() }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(CampusShapes.contentCard)
            .background(Color.White)
            .border(0.6.dp, PowerHairline, CampusShapes.contentCard)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                String.format(Locale.US, "本期 %.1f 度 · 日均 %.2f 度", totalKwh, avgKwh),
                style = CampusTypography.caption.copy(fontFeatureSettings = "tnum"),
                color = CampusPalette.lightMuted
            )
            Text(
                String.format(Locale.US, "%s · %.2f 度", active.date, active.kwh),
                style = CampusTypography.caption.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = PowerPine,
                modifier = Modifier
                    .clip(CampusShapes.pill)
                    .background(PowerJadeSoft)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }

        Canvas(
            Modifier
                .fillMaxWidth()
                .height(132.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val padX = 10.dp.toPx()
                        val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                        val step = usableW / (points.size - 1).coerceAtLeast(1)
                        val nearest = ((offset.x - padX) / step).let { raw ->
                            kotlin.math.round(raw).toInt().coerceIn(0, points.lastIndex)
                        }
                        if (abs(nearest - activeIndex) >= 0) onSelect(nearest)
                    }
                }
        ) {
            val padX = 10.dp.toPx()
            val padTop = 14.dp.toPx()
            val padBottom = 10.dp.toPx()
            val w = size.width
            val h = size.height
            val chartW = (w - padX * 2f).coerceAtLeast(1f)
            val chartH = (h - padTop - padBottom).coerceAtLeast(1f)

            val minVal = (points.minOf { it.kwh } - 0.55).coerceAtLeast(0.0)
            val maxVal = points.maxOf { it.kwh } + 0.55
            val span = (maxVal - minVal).coerceAtLeast(0.5)

            val coords = points.mapIndexed { idx, p ->
                val x = padX + (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * chartW
                val normY = ((p.kwh - minVal) / span).toFloat().coerceIn(0f, 1f)
                val y = padTop + (1f - normY) * chartH
                Offset(x, y)
            }

            // Subtle horizontal dashed guide lines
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

            // Vertical dashed marker under active point
            val activePt = coords[activeIndex.coerceIn(0, coords.lastIndex)]
            drawLine(
                color = PowerPine.copy(alpha = 0.24f),
                start = Offset(activePt.x, activePt.y),
                end = Offset(activePt.x, h - padBottom),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
            )

            // Smooth Catmull-Rom to cubic Bezier path
            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                val tension = 0.20f
                for (i in 0 until coords.lastIndex) {
                    val p0 = coords[(i - 1).coerceAtLeast(0)]
                    val p1 = coords[i]
                    val p2 = coords[i + 1]
                    val p3 = coords[(i + 2).coerceAtMost(coords.lastIndex)]
                    val cp1x = p1.x + (p2.x - p0.x) * tension
                    val cp1y = (p1.y + (p2.y - p0.y) * tension).coerceIn(padTop * 0.5f, h - padBottom)
                    val cp2x = p2.x - (p3.x - p1.x) * tension
                    val cp2y = (p2.y - (p3.y - p1.y) * tension).coerceIn(padTop * 0.5f, h - padBottom)
                    cubicTo(cp1x, cp1y, cp2x, cp2y, p2.x, p2.y)
                }
            }

            val areaPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, h - padBottom)
                lineTo(coords.first().x, h - padBottom)
                close()
            }

            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(PowerPine.copy(alpha = 0.20f), PowerPine.copy(alpha = 0f)),
                    startY = padTop,
                    endY = h - padBottom
                )
            )
            drawPath(
                path = linePath,
                color = PowerPine,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            coords.forEachIndexed { idx, pt ->
                if (idx == activeIndex) {
                    drawCircle(color = PowerPine.copy(alpha = 0.16f), radius = 7.5.dp.toPx(), center = pt)
                    drawCircle(color = Color.White, radius = 4.2.dp.toPx(), center = pt)
                    drawCircle(
                        color = PowerPine,
                        radius = 4.2.dp.toPx(),
                        center = pt,
                        style = Stroke(width = 2.2.dp.toPx())
                    )
                } else {
                    drawCircle(color = Color.White, radius = 2.2.dp.toPx(), center = pt)
                    drawCircle(
                        color = PowerPine.copy(alpha = 0.50f),
                        radius = 2.2.dp.toPx(),
                        center = pt,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                points.first().date,
                style = CampusTypography.caption.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
                color = CampusPalette.lightMuted
            )
            Text(
                points[points.size / 2].date,
                style = CampusTypography.caption.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
                color = CampusPalette.lightMuted
            )
            Text(
                points.last().date,
                style = CampusTypography.caption.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
                color = CampusPalette.lightMuted
            )
        }
    }
}

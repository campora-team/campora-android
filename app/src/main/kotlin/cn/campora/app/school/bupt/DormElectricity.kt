package cn.campora.app.school.bupt

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import cn.campora.app.design.*
import cn.campora.app.feature.home.*
import java.time.YearMonth
import java.time.ZoneId

@Composable
internal fun DormElectricity(open: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { runCatching { DormPowerWeb(context) }.getOrNull() }
    if (engine == null) {
        Page {
            item { Heading("宿舍电费", "请更新系统 WebView 后重试") }
            item { CampusButton("打开学校缴费页面") { open(POWER_URL) } }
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
            item {
                if (data == null) Heading("沙河公寓", "北京邮电大学 · 水电缴费系统")
                else Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(data.room.display, style = CampusTypography.coreValue)
                        Text("沙河校区 · " + data.room.parts[3], style = CampusTypography.caption, color = CampusPalette.lightMuted)
                    }
                    TextButton(enabled = !state.busy, onClick = { state.pick() }) { Text("更换房间") }
                }
            }
            if (data == null) {
                item {
                    PowerCard {
                        Icon(ColorSettingsGlyphs.electricity, null, Modifier.size(38.dp), tint = Color.Unspecified)
                        Spacer(Modifier.height(18.dp))
                        Text("选择你的宿舍", style = CampusTypography.coreValue)
                        Text("查看电费余额、预计可用天数和用电记录", style = CampusTypography.secondaryBody)
                    }
                }
                item { CampusButton("选择房间", Modifier.fillMaxWidth(), busy = state.busy) { state.pick() } }
                item { CampusHintNote("房间和最近一次查询结果仅加密保存在本机，可随时移除。") }
            } else {
                item {
                    PowerCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("剩余电费（元）", Modifier.weight(1f), style = CampusTypography.secondaryBody)
                            Text(if (state.cached) "上次查询" else "学校数据", style = CampusTypography.caption)
                        }
                        Text(data.balance, fontSize = 42.sp, lineHeight = 50.sp, fontWeight = FontWeight.SemiBold)
                        HorizontalDivider(color = Color.White.copy(alpha = .18f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Metric("预计可用", data.fields["days"].orEmpty(), " 天", Modifier.weight(1f))
                            Metric("累计用电", data.fields["usage"].orEmpty(), " 度", Modifier.weight(1.3f))
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("数据更新于 " + data.updated, Modifier.weight(1f), style = CampusTypography.caption,
                            color = CampusPalette.lightMuted)
                        TextButton(enabled = !state.busy, onClick = state::reload) {
                            Text(if (state.busy) "查询中…" else "重新查询", color = CampusPalette.lightAccent)
                        }
                    }
                }
                if (!state.picking && state.record == null && state.message.isNotEmpty()) {
                    item { CampusHintNote(state.message, color = CampusPalette.lightWarning) }
                }
                item {
                    CampusListGroup {
                        PowerRecord.entries.forEachIndexed { i, kind ->
                            if (i > 0) CampusDivider()
                            CampusListRow(title = kind.title, enabled = !state.busy, onClick = { state.show(kind) })
                        }
                    }
                }
                item {
                    Panel {
                        Text("电表信息", style = CampusTypography.listTitleMedium)
                        for ((name, value) in listOf("预付费余额" to "prepaid", "补助电余额" to "subsidy",
                            "单价" to "price", "表计状态" to "status")) {
                            val raw = data.fields[value].orEmpty()
                            val display = when {
                                raw.isBlank() -> "—"
                                value == "status" -> powerSwitchSummary(raw)
                                value == "price" -> raw.replace("(元)/度", " 元/度")
                                else -> "¥$raw"
                            }
                            Row(Modifier.fillMaxWidth()) {
                                Text(name, style = CampusTypography.secondaryBody, color = CampusPalette.lightMuted)
                                Text(display, Modifier.weight(1f), textAlign = TextAlign.End, style = CampusTypography.secondaryBody)
                            }
                        }
                    }
                }
                item {
                    CampusListGroup {
                        CampusListRow("移除本机房间", enabled = !state.busy, onClick = { removing = true })
                    }
                }
            }
            if (data == null && !state.picking && state.record == null && state.message.isNotEmpty()) {
                item { CampusHintNote(state.message, color = CampusPalette.lightDanger) }
            }
            item {
                CampusButton("前往学校缴费", Modifier.fillMaxWidth(), style = CampusButtonStyle.SECONDARY) { open(POWER_URL) }
            }
            item { CampusHintNote("重新查询读取学校已有数据，不消耗主动抄表次数。充值和主动抄表请在学校网页核对房间后操作。") }
        }
    }
    if (state.picking || state.record != null) PowerSheet(state)
    if (removing) AlertDialog(
        onDismissRequest = { removing = false },
        title = { Text("移除房间？") },
        text = { Text("将删除本机保存的房间和电费结果，学校的电表及账户不受影响。") },
        confirmButton = { TextButton(onClick = { removing = false; state.forget() }) { Text("移除", color = CampusPalette.lightDanger) } },
        dismissButton = { TextButton(onClick = { removing = false }) { Text("取消") } }
    )
}

@Composable
private fun PowerCard(content: @Composable ColumnScope.() -> Unit) {
    val brush = Brush.linearGradient(listOf(CampusPalette.lightAccent, Color(0xFF166556)))
    CompositionLocalProvider(LocalContentColor provides Color(0xFFFAF8F2)) {
        Column(Modifier.fillMaxWidth().background(brush, CampusShapes.heroCard).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun Metric(label: String, value: String, unit: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = CampusTypography.caption, color = Color.White.copy(alpha = .8f))
        val amount = value.toBigDecimalOrNull()?.stripTrailingZeros()?.toPlainString()
        Text(if (amount == null) "—" else amount + unit, style = CampusTypography.sectionTitle)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PowerSheet(state: DormPowerState) {
    val kind = state.record
    val titles = listOf("选择校区", "选择园区", "选择楼栋", "选择楼层", "选择房间", "确认房间")
    ModalBottomSheet(
        onDismissRequest = state::dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CampusPalette.lightBackground,
        contentColor = CampusPalette.lightInk,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(kind?.title ?: titles[state.parts.size], Modifier.weight(1f), style = CampusTypography.sectionTitle)
                TextButton(onClick = state::dismiss) { Text("关闭") }
            }
            if (kind == null && state.parts.isNotEmpty()) {
                Text(state.parts.joinToString(" · "), style = CampusTypography.secondaryBody)
            }
            when {
                state.busy -> Box(Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp), color = CampusPalette.lightAccent)
                }
                state.message.isNotBlank() -> {
                    CampusHintNote(state.message)
                    CampusButton("重试", Modifier.fillMaxWidth()) {
                        if (kind == null) state.pick() else state.show(kind)
                    }
                }
                kind != null -> state.history?.let { data ->
                    Records(kind, data) { period -> state.show(kind, period) }
                    if (kind == PowerRecord.MONTH && data.rows.isEmpty()) {
                        CampusButton("查看当月用电明细", Modifier.fillMaxWidth()) {
                            state.show(PowerRecord.DAILY, data.period)
                        }
                    }
                }
                else -> {
                    val depth = state.parts.size
                    if (depth == 5) {
                        CampusButton("查询并保存房间", Modifier.fillMaxWidth()) { state.confirm() }
                    } else key(depth) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(92.dp), modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.choices) { choice ->
                                CampusButton(choice, style = CampusButtonStyle.SECONDARY) { state.choose(choice) }
                            }
                        }
                    }
                    if (depth > 0) TextButton(onClick = { state.pick(state.parts.dropLast(1)) }) { Text("上一步") }
                }
            }
        }
    }
}

@Composable
private fun Records(kind: PowerRecord, data: PowerHistory, change: (String) -> Unit) {
    val yearly = kind == PowerRecord.CREDIT
    val now = YearMonth.now(ZoneId.of("Asia/Shanghai"))
    val latest = if (yearly) now.year.toString() else now.toString()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = { change(kind.shift(data.period, -1)) }) { Text(if (yearly) "上一年" else "上月") }
        Text(data.period, style = CampusTypography.listTitleMedium)
        TextButton(enabled = data.period < latest, onClick = { change(kind.shift(data.period, 1)) }) {
            Text(if (yearly) "下一年" else "下月")
        }
    }
    if (data.rows.isEmpty()) {
        CampusHintNote("学校暂未返回该时段的记录。")
    } else {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp).background(Color.White, CampusShapes.heroCard)) {
            itemsIndexed(data.rows) { i, row ->
                if (i > 0) CampusDivider()
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(row.first(), style = CampusTypography.listTitleMedium)
                        if (yearly) Text(row[1], style = CampusTypography.caption, color = CampusPalette.lightMuted)
                    }
                    if (kind == PowerRecord.DAILY) Text(row[1], Modifier.weight(1.3f), style = CampusTypography.secondaryBody)
                    Text(row.last(), style = CampusTypography.listTitleMedium, color = CampusPalette.lightAccent)
                }
            }
        }
    }
}

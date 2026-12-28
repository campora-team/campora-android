package cn.campora.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import cn.campora.app.data.objects
import cn.campora.app.data.text
import cn.campora.app.design.*
import cn.campora.app.navigation.BusinessGroup
import cn.campora.app.navigation.BusinessNavigation

@Composable internal fun destinationGlyph(route: String): ImageVector = when (route) {
    "schedule" -> ColorSettingsGlyphs.clock
    "grades" -> ColorSettingsGlyphs.identity
    "exams" -> ColorSettingsGlyphs.exam
    "assignments" -> ColorSettingsGlyphs.homework
    "rooms" -> ColorSettingsGlyphs.classroom
    "official_academic" -> ColorSettingsGlyphs.academic
    "official_cloud" -> ColorSettingsGlyphs.database
    "map" -> ColorSettingsGlyphs.map
    "bus" -> ColorSettingsGlyphs.bus
    "electricity" -> ColorSettingsGlyphs.electricity
    "library" -> ColorSettingsGlyphs.terms
    "dining" -> ColorSettingsGlyphs.dining
    "notices" -> ColorSettingsGlyphs.bulletin
    else -> ColorSettingsGlyphs.info
}

private val nativeToolOrder = listOf(
    "schedule", "assignments", "exams", "rooms", "grades", "bus", "electricity", "map"
)

private val officialLinkOrder = listOf(
    "official_academic", "official_cloud", "library", "dining"
)

private fun toolSubtitle(route: String): String = when (route) {
    "schedule" -> "每日课表与课程详情"
    "assignments" -> "待交作业与截止提醒"
    "exams" -> "考试时间与考场安排"
    "rooms" -> "按教学楼查询空闲教室"
    "grades" -> "各学期成绩与绩点明细"
    "bus" -> "校际班车发车时刻"
    "electricity" -> "沙河公寓余额与用电趋势"
    "map" -> "校区建筑与常用地点"
    else -> ""
}

private fun officialShortLabel(route: String, fallback: String): String = when (route) {
    "official_academic" -> "教务系统"
    "official_cloud" -> "教学云"
    "library" -> "图书馆"
    "dining" -> "后勤餐饮"
    else -> fallback
}

/** Top-level Functions tab (功能): Scheme A with top dual feature cards (校园资讯 + 官网通知),
 *  row-by-row 校内功能 grouped list (with 管理日常), and 4-column 官方直达 external links. */
@Composable internal fun FunctionsHubPage(
    context: CampusBusinessContext,
    dailyChannels: List<DailyDestination>,
    onManageDaily: () -> Unit,
    go: (String) -> Unit
) {
    val allEntriesByRoute = CampusBusinessPolicy.visibleGroups(context)
        .flatMap { it.entries }
        .associateBy { it.route }
    val nativeTools = nativeToolOrder.mapNotNull { allEntriesByRoute[it] }
    val officialLinks = officialLinkOrder.mapNotNull { allEntriesByRoute[it] }
    val dailyRouteSet = remember(dailyChannels) { dailyChannels.map { it.route }.toSet() }
    val hasDailyManager = context.provider.channels.isNotEmpty()

    Page {
        item(key = "functions-feature-cards") {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FeatureEntryCard(
                    icon = ColorSettingsGlyphs.news,
                    tag = "摘要",
                    title = "校园资讯",
                    subtitle = "通知与文章导入",
                    modifier = Modifier.weight(1f),
                    onClick = { go("news") }
                )
                FeatureEntryCard(
                    icon = ColorSettingsGlyphs.bulletin,
                    tag = "官方",
                    title = "官网通知",
                    subtitle = "免密直达与公告",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (context.stage == CampusStage.NO_SCHOOL) go("my/school")
                        else go("notices")
                    }
                )
            }
        }
        if (context.stage == CampusStage.NO_SCHOOL) {
            item(key = "functions-select-school") {
                CampusListGroup {
                    CampusListRow(
                        icon = ColorSettingsGlyphs.campus,
                        iconTint = Color.Unspecified,
                        title = "选择学校",
                        subtitle = "选择所在高校以解锁校内功能",
                        large = true,
                        onClick = { go("my/school") }
                    )
                }
            }
        } else {
            if (nativeTools.isNotEmpty()) {
                item(key = "functions-native-list") {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "校内功能",
                                Modifier.weight(1f),
                                style = CampusTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (hasDailyManager) {
                                Text(
                                    "管理日常",
                                    style = CampusTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = CampusPalette.lightAccent,
                                    modifier = Modifier
                                        .clip(CampusShapes.pill)
                                        .background(Color(0xFFE6F0ED))
                                        .border(0.6.dp, CampusPalette.lightAccent.copy(alpha = 0.12f), CampusShapes.pill)
                                        .campusClickable(role = Role.Button, onClick = onManageDaily)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        CampusListGroup {
                            nativeTools.forEachIndexed { idx, entry ->
                                if (idx > 0) CampusDivider(startIndent = 56.dp)
                                val baseSub = toolSubtitle(entry.route)
                                val subtitle = if (entry.route in dailyRouteSet) {
                                    if (baseSub.isNotEmpty()) "$baseSub · 已在日常" else "已在日常"
                                } else baseSub
                                CampusListRow(
                                    icon = destinationGlyph(entry.route),
                                    iconTint = Color.Unspecified,
                                    title = entry.title,
                                    subtitle = subtitle.takeIf { it.isNotEmpty() },
                                    large = subtitle.isNotEmpty(),
                                    trailing = CampusRowTrailing.CHEVRON,
                                    onClick = { go(entry.route) }
                                )
                            }
                        }
                    }
                }
            }
            if (officialLinks.isNotEmpty()) {
                item(key = "functions-official-links") {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            "官方直达",
                            style = CampusTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        CampusListGroup {
                            Column(
                                Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                officialLinks.chunked(4).forEach { rowItems ->
                                    Row(Modifier.fillMaxWidth()) {
                                        rowItems.forEach { entry ->
                                            Column(
                                                Modifier.weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .campusClickable(role = Role.Button) { go(entry.route) }
                                                    .padding(horizontal = 2.dp, vertical = 10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(7.dp)
                                            ) {
                                                Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        destinationGlyph(entry.route),
                                                        contentDescription = null,
                                                        tint = Color.Unspecified,
                                                        modifier = Modifier.size(30.dp)
                                                    )
                                                    Box(
                                                        Modifier
                                                            .align(Alignment.TopEnd)
                                                            .offset(x = 5.dp, y = (-3).dp)
                                                            .size(15.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(0xFFF4F3EE))
                                                            .border(0.6.dp, Color(0x171C1C1E), CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            "↗",
                                                            fontSize = 9.sp,
                                                            lineHeight = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = officialShortLabel(entry.route, entry.title),
                                                    style = CampusTypography.badge,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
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

@Composable
private fun FeatureEntryCard(
    icon: ImageVector,
    tag: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = CampusShapes.contentCard
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color.White)
            .border(0.6.dp, Color(0x0F1C1C1E), shape)
            .campusClickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(32.dp)
            )
            Text(
                tag,
                style = CampusTypography.caption.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
                color = CampusPalette.lightAccent,
                modifier = Modifier
                    .clip(CampusShapes.pill)
                    .background(Color(0xFFE6F0ED))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                style = CampusTypography.listTitleMedium.copy(fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                style = CampusTypography.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable internal fun GatedBusiness(
    context: CampusBusinessContext,
    route: String,
    go: (String) -> Unit,
    content: @Composable () -> Unit
) {
    val gate = CampusBusinessPolicy.gate(context, route)
    if (gate == AccessGate.OPEN) {
        CompositionLocalProvider(
            LocalSchoolProvider provides context.provider
        ) { content() }
    } else Page {
        item { Heading(if (route == "schedule") "课程表" else BusinessNavigation.titles[route] ?: "校园服务") }
        item {
            val label = when (gate) {
                AccessGate.LOADING -> "正在恢复学校状态"
                AccessGate.SELECT_SCHOOL -> "请先选择学校"
                AccessGate.VERIFY_IDENTITY -> "请先完成学校统一身份认证"
                AccessGate.CONNECT_ACADEMIC -> "请连接学校教务"
                AccessGate.SELECT_CAMPUS -> "请先选择常用校区"
                else -> "当前学校尚未接入此服务"
            }
            CampusListGroup {
                CampusListRow(title = label, trailing = CampusRowTrailing.NONE)
                CampusBusinessPolicy.recoveryRoute(gate)?.let { target ->
                    CampusDivider(startIndent = CampusSpacing.rowHorizontal)
                    CampusListRow(
                        title = when (gate) {
                            AccessGate.SELECT_SCHOOL -> "选择学校"
                            AccessGate.VERIFY_IDENTITY -> "统一身份认证"
                            AccessGate.CONNECT_ACADEMIC -> "教务查询"
                            AccessGate.SELECT_CAMPUS -> "选择常用校区"
                            else -> "返回学校管理"
                        },
                        onClick = { go(target) }
                    )
                }
            }
        }
    }
}

@Composable internal fun BusinessCategory(
    group: BusinessGroup,
    go: (String) -> Unit,
) = Page {
    item { Heading(group.title) }
    item {
        CampusListGroup {
            group.entries.forEachIndexed { i, d ->
                if (i > 0) CampusDivider()
                CampusListRow(
                    icon = destinationGlyph(d.route),
                    iconTint = Color.Unspecified,
                    title = d.title,
                    trailing = if (d.external) CampusRowTrailing.EXTERNAL else CampusRowTrailing.CHEVRON,
                    onClick = { go(d.route) }
                )
            }
        }
    }
}

@Composable internal fun Notices(
    ref: JSONObject,
    open: (String) -> Unit,
    go: (String) -> Unit = {},
    webAuthenticated: Boolean = false
) = Page {
    item {
        Heading("官网通知", "内置参考通知，非实时列表")
        Spacer(Modifier.height(10.dp))
        if (webAuthenticated) {
            CampusButton(text = "免密查看学校官方通知") { go("school_web/notices") }
            Spacer(Modifier.height(8.dp))
        }
        External(LocalSchoolProvider.current.noticesUrl, "浏览器打开官方通知", open)
    }
    val notices = ref.optJSONArray("notices").objects()
    if (notices.isEmpty()) item { Text("没有内置参考通知", color = MaterialTheme.colorScheme.onSurfaceVariant) }
    else item {
        CampusListGroup {
            notices.forEachIndexed { idx, n ->
                if (idx > 0) CampusDivider(startIndent = CampusSpacing.rowHorizontal)
                CampusListRow(
                    title = n.text("title"),
                    subtitle = "${n.text("department")} · ${n.text("date")}",
                    large = true,
                    trailing = CampusRowTrailing.EXTERNAL,
                    onClick = { open(n.text("url")) }
                )
            }
        }
    }
}

@Composable
internal fun EmptyDailyPage(context: CampusBusinessContext, go: (String) -> Unit) {
    if (!context.ready || context.stage == CampusStage.NO_SCHOOL) {
        GatedBusiness(context, "daily", go) {}
        return
    }
    Page {
        item { Heading("日常") }
        item { CampusListGroup { CampusListRow(title = "当前学校暂无可用的日常服务", trailing = CampusRowTrailing.NONE) } }
    }
}

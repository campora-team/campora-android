package cn.campora.app.feature.home

import cn.campora.app.school.api.ServiceKind
import cn.campora.app.school.api.AcademicStartup

import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import cn.campora.app.data.*
import cn.campora.app.design.*
import cn.campora.app.feature.academic.AcademicExamsLogic
import cn.campora.app.feature.academic.AcademicLogic
import cn.campora.app.feature.academic.ExamPhase
import cn.campora.app.feature.academic.visibleCourses
import cn.campora.app.motion.rememberCampusListState
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

private val homeWeekdays = listOf("一", "二", "三", "四", "五", "六", "日")

private fun dashboardWeek(snapshot: JSONObject?, date: LocalDate): Int? =
    runCatching { AcademicLogic.week(LocalDate.parse(snapshot?.text("termStart")), date, snapshot?.optInt("weeks") ?: 0) }.getOrNull()

private fun dashboardLessons(data: JSONObject, snapshot: JSONObject?, date: LocalDate): List<HomeLesson> {
    val week = dashboardWeek(snapshot, date) ?: return emptyList()
    return visibleCourses(data, week).filter { it.optInt("day") == date.dayOfWeek.value }
        .mapNotNull { course ->
            val start = runCatching { LocalTime.parse(course.text("start")) }.getOrNull() ?: return@mapNotNull null
            val end = runCatching { LocalTime.parse(course.text("end")) }.getOrNull() ?: return@mapNotNull null
            if (start >= end || course.text("name").isBlank()) null
            else HomeLesson(course.text("id"), course.text("name"), course.text("room"), date, start, end)
        }.sortedBy { it.start }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun HomeFloatingHeaderTitle(
    data: JSONObject,
    context: CampusBusinessContext,
) {
    val now by rememberCampusMinuteClock()
    val date = now.toLocalDate()
    val showDashboard = context.provider.supportsMobileAcademic && (context.stage == CampusStage.ACADEMIC_CONNECTED || context.mobile.schedule != null)
    val schedule = if (showDashboard) data.optJSONObject("academicSchedule") else null
    val week = dashboardWeek(schedule, date)
    val courses = remember(data, schedule, date) { dashboardLessons(data, schedule, date) }
    val dateLabel = "${date.monthValue}月${date.dayOfMonth}日 周${homeWeekdays[date.dayOfWeek.value - 1]}"
    val subLabel = when {
        week != null && courses.isNotEmpty() -> "第${week}周 · 今日 ${courses.size} 节课"
        week != null -> "第${week}周 · 今日无课"
        courses.isNotEmpty() -> "今日 ${courses.size} 节课"
        else -> "今日无课"
    }
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.fillMaxWidth().height(CampusHeaderButtonSize),
        contentAlignment = Alignment.CenterStart
    ) {
        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                dateLabel,
                style = CampusTypography.topBarTitle.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, letterSpacing = (-0.3).sp),
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subLabel,
                style = CampusTypography.badge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                color = CampusPalette.lightAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable private fun HomeSkeletonPlaceholder() {
    val dark = LocalCampusDark.current
    val fill = CampusPalette.control(dark).copy(alpha = if (dark) 0.72f else 0.82f)
    Page(verticalSpacing = CampusSpacing.cardGap) {
        item(key = "home-skeleton-lesson") {
            HomeSurface {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.width(76.dp).height(24.dp).clip(CampusShapes.pill).background(fill))
                    Box(Modifier.fillMaxWidth(0.62f).height(22.dp).clip(RoundedCornerShape(8.dp)).background(fill))
                    Box(Modifier.fillMaxWidth(0.45f).height(15.dp).clip(RoundedCornerShape(6.dp)).background(fill))
                }
            }
        }
        item(key = "home-skeleton-metrics") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CampusSpacing.cardGap)) {
                repeat(2) {
                    HomeSurface(Modifier.weight(1f)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(fill))
                            Box(Modifier.width(44.dp).height(24.dp).clip(RoundedCornerShape(8.dp)).background(fill))
                            Box(Modifier.width(64.dp).height(14.dp).clip(RoundedCornerShape(6.dp)).background(fill))
                        }
                    }
                }
            }
        }
        item(key = "home-skeleton-services") {
            HomeSurface {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    repeat(4) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(fill))
                            Box(Modifier.width(38.dp).height(12.dp).clip(RoundedCornerShape(5.dp)).background(fill))
                        }
                    }
                }
            }
        }
    }
}

@Composable internal fun CampusHome(
    data: JSONObject,
    reference: JSONObject,
    context: CampusBusinessContext,
    go: (String) -> Unit,
    cloudNotices: List<CamporaCloudNotice> = emptyList(),
    homeShortcuts: List<String> = listOf("grades", "rooms", "map", "bus"),
    onDismissNotice: (String) -> Unit = {},
    onRefreshNotices: () -> Unit = {}
) {
    val school = context.school
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onRefreshNotices() }
    Crossfade(
        targetState = context.ready,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "home-ready-crossfade"
    ) { ready ->
        if (!ready) {
            HomeSkeletonPlaceholder()
        } else {
            CampusHomeReady(
                data = data,
                reference = reference,
                context = context,
                go = go,
                cloudNotices = cloudNotices,
                homeShortcuts = homeShortcuts,
                onDismissNotice = onDismissNotice
            )
        }
    }
}

@Composable private fun CampusHomeReady(
    data: JSONObject,
    reference: JSONObject,
    context: CampusBusinessContext,
    go: (String) -> Unit,
    cloudNotices: List<CamporaCloudNotice>,
    homeShortcuts: List<String>,
    onDismissNotice: (String) -> Unit
) {
    val school = context.school
    val listState = rememberCampusListState()

    val noticeSignature = remember(cloudNotices) {
        cloudNotices.map { Triple(it.id, it.pinned, it.publishedAtSec) }
    }
    var previousNoticeSignature by remember { mutableStateOf(noticeSignature) }
    LaunchedEffect(noticeSignature) {
        val changed = noticeSignature != previousNoticeSignature
        previousNoticeSignature = noticeSignature
        // Only stay anchored to top when the user is already at the very top of Home.
        if (changed && cloudNotices.isNotEmpty() &&
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        ) {
            listState.scrollToItem(0, 0)
        }
    }

    val now by rememberCampusMinuteClock()
    val date = now.toLocalDate()
    val nowTime = now.toLocalTime()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val capabilities = context.provider.capabilities
    val supportsAcademic = context.provider.supportsMobileAcademic
    val showAssignments = "assignments" in capabilities && context.identity != null
    val showExams = "exams" in capabilities && context.identity != null
    val hasShortcuts = listOf("grades", "rooms", "map", "bus").any { it in capabilities }
    val showDashboard = context.provider.supportsMobileAcademic && (context.stage == CampusStage.ACADEMIC_CONNECTED || context.mobile.schedule != null)
    val schedule = if (showDashboard) data.optJSONObject("academicSchedule") else null
    val week = dashboardWeek(schedule, date)
    val courses = remember(data, schedule, date) { dashboardLessons(data, schedule, date) }
    val tomorrow = remember(data, schedule, date) { dashboardLessons(data, schedule, date.plusDays(1)) }
    val feature = HomeDashboardLogic.featured(courses, tomorrow, now)
    val assignments = if (showAssignments) data.optJSONObject("assignmentSnapshot") else null
    val pending = remember(assignments) {
        assignments?.optJSONArray("items").objects().count { AcademicLogic.assignmentMatches(it.text("status"), "pending") }
    }
    val exams = if (showDashboard) data.optJSONObject("examSnapshot") else null
    val examItems = remember(exams, date, nowTime) {
        AcademicExamsLogic.buildItems(exams?.optJSONArray("items").objects(), date, nowTime)
    }
    val nextExamsCount = remember(examItems) {
        examItems.count { (it.phase == ExamPhase.TODAY || it.phase == ExamPhase.UPCOMING) && (it.daysDelta ?: 99L) < 14L }
    }
    val undated = remember(examItems) { examItems.count { it.phase == ExamPhase.UNDATED } }

    fun openLesson(lesson: HomeLesson) {
        if (lesson.id.isNotBlank()) go("course/" + Uri.encode(lesson.id)) else go("schedule")
    }

    val placementSpec = spring<androidx.compose.ui.unit.IntOffset>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    Page(state = listState, verticalSpacing = 0.dp) {
        item(key = "home-cloud-notices") {
            HomeCloudNoticesSection(cloudNotices, onDismissNotice)
        }
        val pendingLogin = context.mobile.busy && context.mobile.savedPassword && context.mobile.autoRefresh
        if (!showDashboard && !pendingLogin && context.mobile.startup == AcademicStartup.DISCONNECTED) item(key = "home-onboarding") {
            val dark = LocalCampusDark.current
            val target = when (context.stage) {
                CampusStage.NO_SCHOOL -> "my/school"
                CampusStage.SCHOOL_SELECTED -> "my/auth"
                else -> if (context.provider.supportsMobileAcademic) "my/academic" else "my/school"
            }
            val label = when {
                context.stage == CampusStage.NO_SCHOOL -> "开启校园服务"
                context.stage == CampusStage.SCHOOL_SELECTED -> "认证校园身份"
                !context.provider.supportsMobileAcademic -> "校园身份已记录"
                else -> "连接学校教务"
            }
            val description = when {
                context.stage == CampusStage.NO_SCHOOL -> "选择学校后即可使用课表与校内服务。"
                context.stage == CampusStage.SCHOOL_SELECTED -> "完成统一身份认证以同步校内数据。"
                !context.provider.supportsMobileAcademic -> "当前学校的教务与校园服务正在适配中。"
                else -> "连接教务即可同步课表、考试与成绩。"
            }
            val action = when {
                context.stage == CampusStage.NO_SCHOOL -> "选择学校"
                context.stage == CampusStage.SCHOOL_SELECTED -> "去认证"
                !context.provider.supportsMobileAcademic -> "学校管理"
                else -> "连接教务"
            }
            HomeSurface(Modifier.padding(bottom = CampusSpacing.cardGap).animateItem(placementSpec = placementSpec), onClick = { go(target) }) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HomeGlyph(if (context.stage != CampusStage.NO_SCHOOL) ColorSettingsGlyphs.shield else ColorSettingsGlyphs.campus)
                        Text(label, Modifier.weight(1f), style = CampusTypography.coreValue)
                    }
                    CampusHintNote(description, fontSize = CampusTypography.secondaryBody.fontSize, lineHeight = CampusTypography.secondaryBody.lineHeight)
                    Box(
                        Modifier.fillMaxWidth()
                            .background(CampusPalette.accent(dark), CampusShapes.pill)
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CampusCenteredButtonText(action, fontSize = CampusTypography.body.fontSize, color = CampusPalette.onAccent(dark))
                    }
                }
            }
        }
        if (showDashboard) item(key = "home-feature") {
            val itemMod = Modifier.padding(bottom = CampusSpacing.cardGap).animateItem(placementSpec = placementSpec)
            if (feature != null) {
                val nextToday = if (feature.date == date) {
                    courses.firstOrNull { it.start > feature.start }
                } else null
                Box(
                    itemMod
                        .campusShadow(CampusElevation.Content, CampusShapes.heroCardRadius, strength = 0.8f)
                        .clip(CampusShapes.heroCard)
                        .campusClickable(role = Role.Button, onClick = { openLesson(feature) })
                ) {
                    HomeLessonCard(feature, now, source = null, nextLesson = nextToday)
                }
            } else {
                val title = when {
                    schedule == null && supportsAcademic -> "连接教务，查看课程"
                    schedule == null -> "暂未获取本校课表"
                    week == null -> "当前不在已获取学期内"
                    courses.isEmpty() -> "今日无课程"
                    else -> "今日课程已结束"
                }
                val detail = when {
                    schedule == null && supportsAcademic -> "完成学校认证并连接教务即可查看课表"
                    schedule == null -> "前往学校管理进行设置"
                    week == null -> "查看已获取学期的完整课表"
                    tomorrow.isNotEmpty() -> "明日第一节课  ${tomorrow.first().start.format(homeTimeFormat)} · ${tomorrow.first().name}"
                    else -> "查看完整课表"
                }
                HomeSurface(itemMod, onClick = { go(if (schedule != null) "schedule" else if (supportsAcademic) "my/academic" else "my/school") }) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HomeCardTitle("课程表", ColorSettingsGlyphs.clock)
                        Text(title, style = CampusTypography.coreValue)
                        Text(detail, style = CampusTypography.secondaryBody, color = muted)
                    }
                }
            }
        }
        if ((showDashboard && (showAssignments || showExams)) || (showAssignments && !supportsAcademic)) item(key = "home-counts") {
            HomeSurface(Modifier.padding(bottom = CampusSpacing.cardGap).animateItem(placementSpec = placementSpec)) {
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showAssignments) {
                        val pendingText = if (assignments == null) "—" else pending.toString()
                        Row(
                            Modifier.weight(1f)
                                .fillMaxHeight()
                                .campusClickable(role = Role.Button) { go("assignments") }
                                .padding(horizontal = 12.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(ColorSettingsGlyphs.homework, null, tint = Color.Unspecified, modifier = Modifier.size(25.dp))
                            Column {
                                Text(
                                    pendingText,
                                    style = CampusTypography.coreValue.copy(
                                        fontSize = 19.sp,
                                        lineHeight = 22.sp,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (pendingText == "—") muted else MaterialTheme.colorScheme.onSurface
                                )
                                Text("待交作业", style = CampusTypography.badge, color = muted)
                            }
                        }
                    }
                    if (showAssignments && showExams) {
                        Box(Modifier.width(0.5.dp).fillMaxHeight(0.56f).background(CampusPalette.divider(false)))
                    }
                    if (showExams) {
                        val examsText = if (exams == null || (examItems.isNotEmpty() && undated == examItems.size)) "—" else nextExamsCount.toString()
                        Row(
                            Modifier.weight(1f)
                                .fillMaxHeight()
                                .campusClickable(role = Role.Button) { go("exams") }
                                .padding(horizontal = 12.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(ColorSettingsGlyphs.exam, null, tint = Color.Unspecified, modifier = Modifier.size(25.dp))
                            Column {
                                Text(
                                    examsText,
                                    style = CampusTypography.coreValue.copy(
                                        fontSize = 19.sp,
                                        lineHeight = 22.sp,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (examsText == "—") muted else MaterialTheme.colorScheme.onSurface
                                )
                                Text("近期考试", style = CampusTypography.badge, color = muted)
                            }
                        }
                    }
                }
            }
        }
        if (hasShortcuts) item(key = "home-services") {
            Column(Modifier.padding(bottom = CampusSpacing.cardGap).animateItem(placementSpec = placementSpec), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                HomeSection("常用服务", "全部") { go("services/detail") }
                HomeSurface {
                    val availableShortcuts: List<cn.campora.app.navigation.BusinessDestination> = remember(context.provider, homeShortcuts) {
                        val allEntries = cn.campora.app.navigation.BusinessNavigation.entries
                            .filter { context.provider.capabilities.containsKey(it.route) }
                            .associateBy { it.route }
                        homeShortcuts.mapNotNull { allEntries[it] }.take(8)
                    }
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        availableShortcuts.chunked(4).forEach { rowItems ->
                            Row(Modifier.fillMaxWidth()) {
                                rowItems.forEach { entry ->
                                    Column(
                                        Modifier.weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .campusClickable(role = Role.Button) { go(entry.route) }
                                            .padding(horizontal = 3.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        HomeGlyph(destinationGlyph(entry.route))
                                        Text(entry.title, style = CampusTypography.badge, textAlign = TextAlign.Center, maxLines = 1)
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

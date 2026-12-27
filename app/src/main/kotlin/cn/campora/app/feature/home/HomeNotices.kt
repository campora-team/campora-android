package cn.campora.app.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.campora.app.data.CamporaCloudNotice
import cn.campora.app.design.*
import java.time.Instant

private fun formatNoticeDate(publishedAtSec: Long): String {
    if (publishedAtSec <= 0L) return ""
    return runCatching {
        val dt = Instant.ofEpochSecond(publishedAtSec).atZone(CampusClock.zone).toLocalDate()
        "${dt.monthValue}月${dt.dayOfMonth}日"
    }.getOrDefault("")
}

@Composable private fun NoticePinGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(12.dp)) {
        val s = size.minDimension
        val head = Path().apply {
            moveTo(s * 0.42f, s * 0.14f)
            lineTo(s * 0.86f, s * 0.58f)
            lineTo(s * 0.69f, s * 0.66f)
            lineTo(s * 0.52f, s * 0.83f)
            lineTo(s * 0.17f, s * 0.48f)
            lineTo(s * 0.34f, s * 0.31f)
            close()
        }
        drawPath(
            path = head,
            color = tint,
            style = Stroke(width = s * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawLine(
            color = tint,
            start = Offset(s * 0.34f, s * 0.66f),
            end = Offset(s * 0.13f, s * 0.87f),
            strokeWidth = s * 0.14f,
            cap = StrokeCap.Round
        )
    }
}

/** Home displays ONLY pinned notices; non-pinned notices live in the drawer Notifications page. */
@Composable internal fun HomeCloudNoticesSection(
    cloudNotices: List<CamporaCloudNotice>,
    onDismissNotice: (String) -> Unit
) {
    val pinnedNotices = remember(cloudNotices) { cloudNotices.filter { it.pinned } }

    val (alerts, ordinary) = pinnedNotices.partition { it.level.equals("warn", true) || it.level.equals("error", true) }
    var showAll by rememberSaveable { mutableStateOf(false) }
    val visibleNotices = alerts + if (showAll) ordinary else ordinary.take(1)
    AnimatedVisibility(
        visible = pinnedNotices.isNotEmpty(),
        enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) + expandVertically(
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
            expandFrom = Alignment.Top
        ),
        exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) + shrinkVertically(
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
            shrinkTowards = Alignment.Top
        )
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            visibleNotices.forEach { notice ->
                key(notice.id, notice.publishedAtSec, notice.level) {
                    HomeNoticeBanner(
                        notice = notice,
                        bottomGap = 0.dp,
                        inlineActionLabel = null,
                        onInlineAction = null,
                        onDismiss = { onDismissNotice(notice.id) }
                    )
                }
            }
            if (ordinary.size > 1) {
                Box(
                    Modifier.fillMaxWidth().campusClickable(role = Role.Button) { showAll = !showAll }
                        .heightIn(min = 48.dp).padding(horizontal = 24.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        if (showAll) "收起其他公告" else "另有 ${ordinary.size - 1} 条公告",
                        style = CampusTypography.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable private fun HomeNoticeBanner(
    notice: CamporaCloudNotice,
    bottomGap: Dp,
    inlineActionLabel: String? = null,
    onInlineAction: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val dark = LocalCampusDark.current
    val scheme = MaterialTheme.colorScheme
    val muted = scheme.onSurfaceVariant
    val visibleState = remember(notice.id) { MutableTransitionState(true) }
    var expanded by rememberSaveable(notice.id, notice.publishedAtSec, notice.level) { mutableStateOf(notice.level.lowercase() in setOf("warn", "error")) }
    LaunchedEffect(visibleState.currentState, visibleState.isIdle, notice.pinned) {
        if (!notice.pinned && !visibleState.currentState && visibleState.isIdle) onDismiss()
    }
    val level = notice.level.lowercase()
    val accent = when (level) {
        "warn" -> CampusPalette.warning(dark)
        "error" -> CampusPalette.danger(dark)
        else -> muted
    }
    val label = when (level) {
        "warn" -> "重要通知"
        "error" -> "紧急通知"
        else -> "公告"
    }
    AnimatedVisibility(visibleState = visibleState) {
        Column(Modifier.fillMaxWidth().padding(bottom = bottomGap)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).campusClickable(role = Role.Button) { expanded = !expanded }
                        .heightIn(min = 48.dp).padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NoticePinGlyph(accent)
                    Text(
                        notice.title.ifBlank { label },
                        Modifier.weight(1f),
                        style = CampusTypography.secondaryBody,
                        color = accent,
                        maxLines = if (expanded) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(if (expanded) "收起" else "展开", style = CampusTypography.badge, color = muted)
                }
                if (inlineActionLabel != null && onInlineAction != null) {
                    Text(inlineActionLabel, Modifier.campusClickable(role = Role.Button, onClick = onInlineAction),
                        style = CampusTypography.badge, color = accent)
                }
                if (!notice.pinned) {
                    Box(Modifier.size(48.dp).campusClickable(role = Role.Button) { visibleState.targetState = false },
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Close, "关闭公告", tint = muted, modifier = Modifier.size(16.dp))
                    }
                }
            }
            if (expanded) {
                Column(Modifier.padding(start = 24.dp, end = 8.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (notice.content.isNotBlank()) Text(notice.content, style = CampusTypography.secondaryBody)
                    Text(listOf(label, formatNoticeDate(notice.publishedAtSec)).filter { it.isNotBlank() }.joinToString(" · "),
                        style = CampusTypography.badge, color = muted)
                }
            }
        }
    }
}

package cn.campora.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.campora.app.feature.academic.courseColor
import cn.campora.app.design.*
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

internal val homeTimeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Composable internal fun HomeGlyph(icon: ImageVector) {
    Icon(icon, null, tint = Color.Unspecified, modifier = Modifier.size(24.dp))
}

@Composable internal fun HomeSource(label: String) {
    CampusHintNote(label, fontSize = CampusTypography.badge.fontSize, lineHeight = CampusTypography.caption.lineHeight)
}

@Composable internal fun HomeLessonCard(
    lesson: HomeLesson,
    now: ZonedDateTime,
    source: String?,
    nextLesson: HomeLesson? = null
) {
    val ongoing = HomeDashboardLogic.state(lesson, now) == HomeLessonState.ONGOING
    val today = lesson.date == now.toLocalDate()
    val title = when {
        ongoing -> "正在上课"
        today -> "下一节课"
        else -> "明日第一节课"
    }
    val mins = HomeDashboardLogic.minutesUntil(lesson, now)
    val duration = Duration.between(lesson.start, lesson.end).seconds.coerceAtLeast(1)
    val left = Duration.between(now.toLocalTime(), lesson.end).seconds.coerceIn(0, duration)
    val ivory = Color(0xFFFAF8F2)
    val mint = Color(0xFF6EE7B7)
    val heroShape = CampusShapes.heroCard
    val heroBrush = Brush.linearGradient(
        listOf(Color(0xFF0E4F43), Color(0xFF166556))
    )
    Column(
        Modifier.fillMaxWidth()
            .campusShadow(CampusElevation.Content, CampusShapes.heroCardRadius, strength = 0.8f)
            .clip(heroShape)
            .background(heroBrush)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.background(Color.White.copy(alpha = 0.16f), CampusShapes.pill)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (ongoing) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(mint))
                }
                Text(
                    title,
                    style = CampusTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = ivory
                )
            }
            if (today) {
                val countdown = if (ongoing) "距下课 " + HomeDashboardLogic.countdown((left + 59) / 60)
                else "距上课 " + HomeDashboardLogic.countdown(mins)
                Text(
                    countdown,
                    Modifier.weight(1f),
                    style = CampusTypography.caption.copy(fontFeatureSettings = "tnum"),
                    color = ivory.copy(alpha = 0.85f),
                    textAlign = TextAlign.End
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = ivory.copy(alpha = 0.72f), modifier = Modifier.size(18.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                lesson.name,
                style = CampusTypography.coreValue.copy(
                    fontSize = 21.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                ),
                color = ivory,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val meta = listOf(
                "${lesson.start.format(homeTimeFormat)} – ${lesson.end.format(homeTimeFormat)}",
                lesson.room
            ).filter { it.isNotBlank() }.joinToString(" · ")
            Text(
                meta,
                style = CampusTypography.secondaryBody.copy(fontFeatureSettings = "tnum"),
                color = ivory.copy(alpha = 0.80f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (ongoing) {
            Box(
                Modifier.fillMaxWidth().height(4.dp).clip(CampusShapes.pill).background(Color.White.copy(alpha = 0.20f))
            ) {
                Box(
                    Modifier.fillMaxWidth((1f - left.toFloat() / duration).coerceIn(0f, 1f))
                        .fillMaxHeight().clip(CampusShapes.pill).background(mint)
                )
            }
        } else if (today && mins <= 60) {
            Box(
                Modifier.fillMaxWidth().height(4.dp).clip(CampusShapes.pill).background(Color.White.copy(alpha = 0.20f))
            ) {
                Box(
                    Modifier.fillMaxWidth((1f - mins / 60f).coerceIn(0f, 1f))
                        .fillMaxHeight().clip(CampusShapes.pill).background(mint)
                )
            }
        }
        if (nextLesson != null) {
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.16f)))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "下节 · ${nextLesson.start.format(homeTimeFormat)} ${nextLesson.name}",
                    style = CampusTypography.caption.copy(fontFeatureSettings = "tnum"),
                    color = ivory.copy(alpha = 0.84f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (nextLesson.room.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        nextLesson.room,
                        style = CampusTypography.caption,
                        color = ivory.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                }
            }
        }
        if (source != null) HomeSource(source)
    }
}

@Composable internal fun HomeSurface(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val dark = LocalCampusDark.current
    val shape = CampusShapes.contentCard
    val fill = CampusPalette.card(dark)
    val stroke = CampusPalette.cardBorder(dark)
    val source = rememberCampusPressSource()
    val pressed by source.collectIsPressedAsState()
    val shade = CampusPalette.pressed(dark)
    val click = if (onClick != null) {
        Modifier.background(if (pressed) shade else Color.Transparent)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
    } else Modifier
    Box(
        modifier.fillMaxWidth()
            .clip(shape)
            .background(fill)
            .then(if (stroke.alpha > 0f) Modifier.border(0.6.dp, stroke, shape) else Modifier)
            .then(click)
    ) { content() }
}

@Composable internal fun HomeCardTitle(label: String, icon: ImageVector) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Color.Unspecified, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(7.dp))
        Text(label, Modifier.weight(1f), style = CampusTypography.secondaryBody, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

@Composable private fun HomeDetail(icon: ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        Text(
            label,
            style = CampusTypography.secondaryBody,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable private fun HomeProgress(progress: Float, color: Color) {
    Box(
        Modifier.fillMaxWidth()
            .height(4.dp)
            .clip(CampusShapes.pill)
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .15f))
    ) {
        Box(
            Modifier.fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(CampusShapes.pill)
                .background(color)
        )
    }
}

@Composable internal fun HomeMetric(
    modifier: Modifier,
    stacked: Boolean,
    icon: ImageVector,
    value: String,
    label: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val valueColor = if (value == "—") muted else MaterialTheme.colorScheme.onSurface
    HomeSurface(modifier, onClick) {
        if (stacked) {
            Row(
                Modifier.fillMaxWidth().padding(CampusSpacing.cardInner),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(icon, null, tint = Color.Unspecified, modifier = Modifier.size(20.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(label, style = CampusTypography.listTitleMedium)
                    Text(subtitle, style = CampusTypography.badge, color = muted)
                }
                Text(value, style = CampusTypography.coreValue, color = valueColor)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = muted, modifier = Modifier.size(16.dp))
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(CampusSpacing.cardInner), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(icon, null, tint = Color.Unspecified, modifier = Modifier.size(19.dp))
                    Text(label, Modifier.weight(1f), style = CampusTypography.secondaryBody.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = muted, modifier = Modifier.size(16.dp))
                }
                Text(
                    value,
                    style = CampusTypography.pageTitle.copy(
                        fontSize = 28.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp
                    ),
                    color = valueColor
                )
                Text(subtitle, style = CampusTypography.badge, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable internal fun HomeSection(label: String, actionLabel: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = CampusTypography.sectionTitle)
        Row(
            Modifier.clip(CampusShapes.pill)
                .campusClickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 48.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(actionLabel, style = CampusTypography.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, modifier = Modifier.size(17.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

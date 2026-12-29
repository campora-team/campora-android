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
import androidx.compose.material.icons.rounded.LocationOn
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
    Icon(icon, null, tint = Color.Unspecified, modifier = Modifier.size(30.dp))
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
    val heroBrush = Brush.linearGradient(
        listOf(Color(0xFF0E4F43), Color(0xFF166556))
    )
    Column(
        Modifier.fillMaxWidth()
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
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (lesson.room.isNotBlank()) {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = ivory,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            lesson.room,
                            style = CampusTypography.secondaryBody.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = ivory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    "${lesson.start.format(homeTimeFormat)} – ${lesson.end.format(homeTimeFormat)}",
                    style = CampusTypography.secondaryBody.copy(
                        fontSize = 13.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = ivory.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
                        style = CampusTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = ivory.copy(alpha = 0.92f),
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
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

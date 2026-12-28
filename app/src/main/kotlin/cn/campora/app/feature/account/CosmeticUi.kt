package cn.campora.app.feature.account

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import cn.campora.app.data.AvatarRingItem
import cn.campora.app.data.AvatarRingStyle
import cn.campora.app.data.CosmeticsCodec
import cn.campora.app.data.NameplateItem
import cn.campora.app.design.CampusPalette
import cn.campora.app.design.SettingsGlyphs

/**
 * Renders a circular avatar inset inside a fixed outer [size] frame with a detached outer ring (轮廓).
 * Keeps the outer footprint unchanged while maintaining a visible gap between the avatar and the ring.
 * When [ring] is null, draws a default adaptive neutral white ring.
 */
@Composable
internal fun AvatarWithRing(
    size: Dp,
    ring: AvatarRingItem?,
    dark: Boolean,
    avatarModel: Any?,
    contentDescription: String?,
    muted: Color,
    modifier: Modifier = Modifier,
    placeholderIconSize: Dp = size * 0.48f,
    strokeWidth: Dp = if (size >= 84.dp) 3.dp else 2.5.dp,
    ringGap: Dp = if (size >= 84.dp) 3.5.dp else 2.5.dp
) {
    val avatarSize = (size - (strokeWidth + ringGap) * 2f).coerceAtLeast(size * 0.65f)
    val controlBg = CampusPalette.control(dark)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(avatarSize)
                .clip(CircleShape)
                .background(controlBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                SettingsGlyphs.account,
                contentDescription = null,
                tint = muted,
                modifier = Modifier.size(placeholderIconSize)
            )
            if (avatarModel != null) {
                AsyncImage(
                    model = avatarModel,
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }
        AvatarRingOverlay(
            ring = ring,
            dark = dark,
            strokeWidth = strokeWidth,
            showDefaultWhite = true
        )
    }
}

/**
 * Draws a solid, dual-color gradient, or default adaptive neutral white avatar ring (轮廓).
 * Note: For avatars in profile, drawer, and My tab, prefer [AvatarWithRing] so the ring stays
 * separated from the avatar image.
 */
@Composable
internal fun AvatarRingOverlay(
    ring: AvatarRingItem?,
    dark: Boolean,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 2.5.dp,
    showDefaultWhite: Boolean = false
) {
    if (ring == null && !showDefaultWhite) return
    val startColor = ring?.let {
        Color(CosmeticsCodec.parseColorArgb(if (dark) it.darkStartHex else it.lightStartHex, 0xFF299D7CL))
    }
    val endColor = ring?.let {
        val fallback = (startColor ?: Color(0xFF299D7C)).toArgb().toLong() and 0xFFFFFFFFL
        Color(CosmeticsCodec.parseColorArgb(if (dark) it.darkEndHex else it.lightEndHex, fallback))
    }
    Canvas(modifier.fillMaxSize()) {
        val strokePx = strokeWidth.toPx()
        val radius = (size.minDimension - strokePx) / 2f
        if (radius <= 0f) return@Canvas

        if (ring == null || startColor == null || endColor == null) {
            // Adaptive default neutral white ring:
            // - Dark mode: soft neutral white (#E0E0E5 @ 78%) that reads cleanly on OLED #000000 / #1C1C1E.
            // - Light mode: crisp white ring backed by a whisper-thin dark hairline so it stays visible
            //   on both #F2F2F7 grouped canvas and pure #FFFFFF cards.
            if (dark) {
                drawCircle(
                    color = CampusPalette.lightInk.copy(alpha = 0.78f),
                    radius = radius,
                    style = Stroke(width = strokePx)
                )
            } else {
                drawCircle(
                    color = Color.Black.copy(alpha = 0.11f),
                    radius = radius,
                    style = Stroke(width = strokePx + 1.dp.toPx())
                )
                drawCircle(
                    color = Color(0xFFFDFDFD),
                    radius = radius,
                    style = Stroke(width = strokePx)
                )
            }
            return@Canvas
        }

        if (ring.style == AvatarRingStyle.GRADIENT && startColor != endColor) {
            drawCircle(
                brush = Brush.linearGradient(listOf(startColor, endColor)),
                radius = radius,
                style = Stroke(width = strokePx)
            )
        } else {
            drawCircle(
                color = startColor,
                radius = radius,
                style = Stroke(width = strokePx)
            )
        }
    }
}

private val ExLibrisPaper = Color(0xFFFAF8F2)
private val BuiltInEmblemKeys = setOf("pine", "spark", "crest", "star", "book", "crown", "leaf", "bolt")

/** Renders a Scheme 6 Ex-Libris Ticket nameplate (典藏编号藏书票) with customizable emblem and optional serial number. */
@Composable
internal fun NameplateChip(
    nameplate: NameplateItem?,
    dark: Boolean,
    modifier: Modifier = Modifier
) {
    if (nameplate == null) return
    val fg = Color(CosmeticsCodec.parseColorArgb(if (dark) nameplate.darkFgHex else nameplate.lightFgHex, 0xFF0E4F43L))
    val fgEnd = Color(
        CosmeticsCodec.parseColorArgb(
            if (dark) nameplate.darkEndFgHex else nameplate.lightEndFgHex,
            fg.toArgb().toLong() and 0xFFFFFFFFL
        )
    )
    val shape = RoundedCornerShape(5.5.dp)
    val tabBrush = if (fg == fgEnd) Brush.verticalGradient(listOf(fg, fg)) else Brush.verticalGradient(listOf(fg, fgEnd))
    val emblem = nameplate.resolvedEmblem()
    val serialNo = nameplate.serialNo.trim()

    Row(
        modifier = modifier
            .height(IntrinsicSize.Min)
            .clip(shape)
            .background(ExLibrisPaper)
            .border(0.75.dp, fg.copy(alpha = 0.28f), shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left customizable emblem tab
        Box(
            Modifier
                .width(20.dp)
                .fillMaxHeight()
                .background(tabBrush),
            contentAlignment = Alignment.Center
        ) {
            when {
                emblem.startsWith("https://", ignoreCase = true) -> {
                    AsyncImage(
                        model = emblem,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        contentScale = ContentScale.Fit
                    )
                }
                emblem.lowercase() in BuiltInEmblemKeys -> {
                    NameplateEmblemGlyph(emblem.lowercase(), ExLibrisPaper, Modifier.size(11.dp))
                }
                else -> {
                    Text(
                        text = emblem.take(2),
                        fontSize = 9.5.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ExLibrisPaper,
                        maxLines = 1
                    )
                }
            }
        }
        // Center label
        Box(
            Modifier
                .fillMaxHeight()
                .padding(horizontal = 7.dp, vertical = 3.5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = nameplate.label,
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp,
                color = fg,
                maxLines = 1
            )
        }
        // Optional right dashed-perforation serial number
        if (serialNo.isNotEmpty()) {
            Canvas(Modifier.width(1.dp).fillMaxHeight()) {
                drawLine(
                    color = fg.copy(alpha = 0.34f),
                    start = Offset(size.width / 2f, 0f),
                    end = Offset(size.width / 2f, size.height),
                    strokeWidth = size.width,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
                )
            }
            Box(
                Modifier
                    .fillMaxHeight()
                    .background(lerp(ExLibrisPaper, fg, 0.08f))
                    .padding(horizontal = 6.5.dp, vertical = 3.5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = serialNo,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.5.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    color = lerp(fg, Color(0xFF1C1C1E), 0.22f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun NameplateEmblemGlyph(key: String, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val sx = size.width / 16f
        val sy = size.height / 16f
        val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path()
        when (key) {
            "pine" -> {
                path.moveTo(8f * sx, 1.8f * sy)
                path.lineTo(4f * sx, 7.2f * sy)
                path.lineTo(6.4f * sx, 7.2f * sy)
                path.lineTo(3.5f * sx, 11.5f * sy)
                path.lineTo(12.5f * sx, 11.5f * sy)
                path.lineTo(9.6f * sx, 7.2f * sy)
                path.lineTo(12f * sx, 7.2f * sy)
                path.close()
                drawPath(path, tint, style = stroke)
                drawLine(tint, Offset(8f * sx, 11.5f * sy), Offset(8f * sx, 14.2f * sy), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
            "spark" -> {
                path.moveTo(8f * sx, 1.6f * sy)
                path.lineTo(9.6f * sx, 6.4f * sy)
                path.lineTo(14.4f * sx, 8f * sy)
                path.lineTo(9.6f * sx, 9.6f * sy)
                path.lineTo(8f * sx, 14.4f * sy)
                path.lineTo(6.4f * sx, 9.6f * sy)
                path.lineTo(1.6f * sx, 8f * sy)
                path.lineTo(6.4f * sx, 6.4f * sy)
                path.close()
                drawPath(path, tint)
            }
            "crest" -> {
                path.moveTo(8f * sx, 1.8f * sy)
                path.lineTo(13f * sx, 3.7f * sy)
                path.lineTo(13f * sx, 7.7f * sy)
                path.cubicTo(13f * sx, 10.9f * sy, 10.9f * sx, 13.1f * sy, 8f * sx, 14.2f * sy)
                path.cubicTo(5.1f * sx, 13.1f * sy, 3f * sx, 10.9f * sy, 3f * sx, 7.7f * sy)
                path.lineTo(3f * sx, 3.7f * sy)
                path.close()
                drawPath(path, tint, style = stroke)
                drawCircle(tint, radius = 1.4f * sx, center = Offset(8f * sx, 7.5f * sy))
            }
            "star" -> {
                path.moveTo(8f * sx, 1.8f * sy)
                path.lineTo(9.8f * sx, 5.7f * sy)
                path.lineTo(14f * sx, 6.2f * sy)
                path.lineTo(10.9f * sx, 9.1f * sy)
                path.lineTo(11.7f * sx, 13.3f * sy)
                path.lineTo(8f * sx, 11.2f * sy)
                path.lineTo(4.3f * sx, 13.3f * sy)
                path.lineTo(5.1f * sx, 9.1f * sy)
                path.lineTo(2f * sx, 6.2f * sy)
                path.lineTo(6.2f * sx, 5.7f * sy)
                path.close()
                drawPath(path, tint, style = stroke)
            }
            "book" -> {
                path.moveTo(8f * sx, 4f * sy)
                path.lineTo(2.5f * sx, 3f * sy)
                path.lineTo(2.5f * sx, 12.2f * sy)
                path.lineTo(8f * sx, 13.2f * sy)
                path.lineTo(13.5f * sx, 12.2f * sy)
                path.lineTo(13.5f * sx, 3f * sy)
                path.close()
                drawPath(path, tint, style = stroke)
                drawLine(tint, Offset(8f * sx, 4f * sy), Offset(8f * sx, 13.2f * sy), strokeWidth = stroke.width)
            }
            "crown" -> {
                path.moveTo(2.5f * sx, 11.5f * sy)
                path.lineTo(3.5f * sx, 5f * sy)
                path.lineTo(6.5f * sx, 8f * sy)
                path.lineTo(8f * sx, 3.8f * sy)
                path.lineTo(9.5f * sx, 8f * sy)
                path.lineTo(12.5f * sx, 5f * sy)
                path.lineTo(13.5f * sx, 11.5f * sy)
                path.close()
                drawPath(path, tint, style = stroke)
            }
            "leaf" -> {
                path.moveTo(3f * sx, 13f * sy)
                path.cubicTo(3f * sx, 6f * sy, 7.5f * sx, 2.5f * sy, 13.5f * sx, 2.5f * sy)
                path.cubicTo(13.5f * sx, 8.5f * sy, 10f * sx, 13f * sy, 3f * sx, 13f * sy)
                path.close()
                drawPath(path, tint, style = stroke)
                drawLine(tint, Offset(3.5f * sx, 12.5f * sy), Offset(9.5f * sx, 6.5f * sy), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
            }
            "bolt" -> {
                path.moveTo(9.2f * sx, 1.8f * sy)
                path.lineTo(3.8f * sx, 8.8f * sy)
                path.lineTo(7.8f * sx, 8.8f * sy)
                path.lineTo(6.8f * sx, 14.2f * sy)
                path.lineTo(12.2f * sx, 7.2f * sy)
                path.lineTo(8.2f * sx, 7.2f * sy)
                path.close()
                drawPath(path, tint)
            }
        }
    }
}

package cn.campora.app.feature.account

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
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
    placeholderIconSize: Dp = size * 0.48f,
    strokeWidth: Dp = if (size >= 84.dp) 3.dp else 2.5.dp,
    ringGap: Dp = if (size >= 84.dp) 3.5.dp else 2.5.dp,
    modifier: Modifier = Modifier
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
    strokeWidth: Dp = 2.5.dp,
    showDefaultWhite: Boolean = false,
    modifier: Modifier = Modifier.fillMaxSize()
) {
    if (ring == null && !showDefaultWhite) return
    val startColor = ring?.let {
        Color(CosmeticsCodec.parseColorArgb(if (dark) it.darkStartHex else it.lightStartHex, 0xFF299D7CL))
    }
    val endColor = ring?.let {
        val fallback = (startColor ?: Color(0xFF299D7C)).toArgb().toLong() and 0xFFFFFFFFL
        Color(CosmeticsCodec.parseColorArgb(if (dark) it.darkEndHex else it.lightEndHex, fallback))
    }
    Canvas(modifier) {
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

/** Convenience slot wrapper when an outer container supplies [BoxScope]. */
@Composable
internal fun BoxScope.AvatarRingSlot(
    ring: AvatarRingItem?,
    dark: Boolean,
    strokeWidth: Dp = 2.5.dp,
    showDefaultWhite: Boolean = true
) {
    AvatarRingOverlay(
        ring = ring,
        dark = dark,
        strokeWidth = strokeWidth,
        showDefaultWhite = showDefaultWhite,
        modifier = Modifier.fillMaxSize()
    )
}

/** Renders a Brushed Metal Plate nameplate (拉丝金属小方牌) with micro-rivets and bevel highlights. */
@Composable
internal fun NameplateChip(
    nameplate: NameplateItem?,
    dark: Boolean,
    modifier: Modifier = Modifier
) {
    if (nameplate == null) return
    val fgStart = Color(CosmeticsCodec.parseColorArgb(if (dark) nameplate.darkFgHex else nameplate.lightFgHex, 0xFF0E4F43L))
    val rawEnd = Color(CosmeticsCodec.parseColorArgb(if (dark) nameplate.darkEndFgHex else nameplate.lightEndFgHex, fgStart.toArgb().toLong() and 0xFFFFFFFFL))
    val sheenMid = if (fgStart == rawEnd) lerp(fgStart, Color.White, 0.26f) else rawEnd
    val shape = RoundedCornerShape(6.dp)
    val metalBrush = Brush.linearGradient(
        0.0f to fgStart,
        0.48f to sheenMid,
        1.0f to fgStart
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(metalBrush)
            .border(0.75.dp, Color.White.copy(alpha = 0.32f), shape)
            .drawWithContent {
                drawContent()
                val stroke = 0.8.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.36f),
                    start = Offset(3.dp.toPx(), stroke / 2f),
                    end = Offset(size.width - 3.dp.toPx(), stroke / 2f),
                    strokeWidth = stroke
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.18f),
                    start = Offset(3.dp.toPx(), size.height - stroke / 2f),
                    end = Offset(size.width - 3.dp.toPx(), size.height - stroke / 2f),
                    strokeWidth = stroke
                )
            }
            .padding(horizontal = 7.5.dp, vertical = 3.5.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.5.dp)
        ) {
            Box(
                Modifier.size(2.5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.72f))
            )
            Text(
                text = nameplate.label,
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                color = Color.White,
                maxLines = 1
            )
            Box(
                Modifier.size(2.5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.72f))
            )
        }
    }
}

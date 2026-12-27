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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import cn.campora.app.data.AvatarRingItem
import cn.campora.app.data.AvatarRingStyle
import cn.campora.app.data.CosmeticsCodec
import cn.campora.app.data.NameplateItem
import cn.campora.app.data.NameplateMotif
import cn.campora.app.data.NameplateStyle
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

/** Renders a refined Enamel Crest nameplate (精工珐琅微章) beside a nickname. */
@Composable
internal fun NameplateChip(
    nameplate: NameplateItem?,
    dark: Boolean,
    modifier: Modifier = Modifier
) {
    if (nameplate == null) return
    val fgStart = Color(CosmeticsCodec.parseColorArgb(if (dark) nameplate.darkFgHex else nameplate.lightFgHex, 0xFF1C1C1EL))
    val fgEnd = Color(CosmeticsCodec.parseColorArgb(if (dark) nameplate.darkEndFgHex else nameplate.lightEndFgHex, fgStart.toArgb().toLong() and 0xFFFFFFFFL))
    val bgRaw = if (dark) nameplate.darkBgHex else nameplate.lightBgHex
    val shape = RoundedCornerShape(50)
    val enamelBrush = if (bgRaw.isNotBlank()) {
        val parsedBg = Color(CosmeticsCodec.parseColorArgb(bgRaw, fgStart.copy(alpha = 0.12f).toArgb().toLong() and 0xFFFFFFFFL))
        Brush.linearGradient(listOf(parsedBg, fgEnd.copy(alpha = 0.16f)))
    } else {
        Brush.linearGradient(listOf(fgStart.copy(alpha = 0.11f), fgEnd.copy(alpha = 0.18f)))
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(enamelBrush)
            .border(0.75.dp, fgStart.copy(alpha = 0.28f), shape)
            .drawWithContent {
                drawContent()
                val inset = size.height * 0.28f
                drawLine(
                    color = Color.White.copy(alpha = 0.72f),
                    start = Offset(inset, 0.8.dp.toPx()),
                    end = Offset(size.width - inset, 0.8.dp.toPx()),
                    strokeWidth = 0.8.dp.toPx()
                )
            }
            .padding(start = 6.5.dp, end = 8.5.dp, top = 3.5.dp, bottom = 3.5.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Canvas(Modifier.size(9.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val outer = size.minDimension * 0.48f
                val inner = outer * 0.28f
                val star = Path().apply {
                    moveTo(cx, cy - outer)
                    lineTo(cx + inner, cy - inner)
                    lineTo(cx + outer, cy)
                    lineTo(cx + inner, cy + inner)
                    lineTo(cx, cy + outer)
                    lineTo(cx - inner, cy + inner)
                    lineTo(cx - outer, cy)
                    lineTo(cx - inner, cy - inner)
                    close()
                }
                if (fgStart != fgEnd) {
                    drawPath(star, brush = Brush.linearGradient(listOf(fgStart, fgEnd)))
                } else {
                    drawPath(star, color = fgStart)
                }
            }
            val textStyle = if (nameplate.style == NameplateStyle.GRADIENT_TEXT && fgStart != fgEnd) {
                TextStyle(
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.2.sp,
                    brush = Brush.linearGradient(listOf(fgStart, fgEnd))
                )
            } else {
                TextStyle(
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.2.sp,
                    color = fgStart
                )
            }
            Text(
                text = nameplate.label,
                style = textStyle,
                maxLines = 1
            )
        }
    }
}

/** Renders a panoramic ambient banner surface behind profile headers when a nameplate is equipped. */
@Composable
internal fun NameplateBannerSurface(
    nameplate: NameplateItem?,
    dark: Boolean = false,
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    fallbackBackground: Color = Color.Transparent,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    if (nameplate == null) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(fallbackBackground),
            content = content
        )
        return
    }
    val fgStart = Color(CosmeticsCodec.parseColorArgb(if (dark) nameplate.darkFgHex else nameplate.lightFgHex, 0xFF0E4F43L))
    val fgEnd = Color(CosmeticsCodec.parseColorArgb(if (dark) nameplate.darkEndFgHex else nameplate.lightEndFgHex, fgStart.toArgb().toLong() and 0xFFFFFFFFL))
    val motif = nameplate.resolvedMotif()
    val bannerBrush = Brush.linearGradient(
        0.0f to Color.White.copy(alpha = 0.96f),
        0.42f to Color.White.copy(alpha = 0.90f),
        0.78f to fgEnd.copy(alpha = 0.14f),
        1.0f to fgStart.copy(alpha = 0.22f)
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(bannerBrush)
            .border(0.75.dp, fgStart.copy(alpha = 0.18f), shape)
    ) {
        Canvas(Modifier.matchParentSize()) {
            val artW = size.width * 0.58f
            val artLeft = size.width - artW
            val sx = artW / 220f
            val sy = size.height / 96f
            withTransform({
                translate(left = artLeft, top = 0f)
                scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero)
            }) {
                when (motif) {
                    NameplateMotif.MOUNTAIN -> {
                        drawCircle(color = fgEnd.copy(alpha = 0.18f), radius = 16f, center = Offset(176f, 24f))
                        val backPeak = Path().apply {
                            moveTo(18f, 96f); lineTo(82f, 40f); lineTo(122f, 72f); lineTo(166f, 26f); lineTo(224f, 78f); lineTo(224f, 96f); close()
                        }
                        drawPath(backPeak, color = fgEnd.copy(alpha = 0.16f))
                        val frontPeak = Path().apply {
                            moveTo(58f, 96f); lineTo(118f, 48f); lineTo(156f, 76f); lineTo(194f, 42f); lineTo(226f, 70f); lineTo(226f, 96f); close()
                        }
                        drawPath(frontPeak, color = fgStart.copy(alpha = 0.18f))
                        val star = Path().apply {
                            moveTo(130f, 22f); lineTo(132f, 27f); lineTo(137f, 29f); lineTo(132f, 31f)
                            lineTo(130f, 36f); lineTo(128f, 31f); lineTo(123f, 29f); lineTo(128f, 27f); close()
                        }
                        drawPath(star, color = fgStart.copy(alpha = 0.42f))
                    }
                    NameplateMotif.ORBIT -> {
                        rotate(degrees = -14f, pivot = Offset(175f, 52f)) {
                            drawOval(
                                color = fgStart.copy(alpha = 0.22f),
                                topLeft = Offset(99f, 26f),
                                size = Size(152f, 52f),
                                style = Stroke(width = 1.4f)
                            )
                            drawOval(
                                color = fgEnd.copy(alpha = 0.30f),
                                topLeft = Offset(123f, 34f),
                                size = Size(104f, 36f),
                                style = Stroke(width = 1.2f)
                            )
                        }
                        drawCircle(color = fgEnd.copy(alpha = 0.20f), radius = 22f, center = Offset(175f, 52f))
                        drawCircle(color = fgStart.copy(alpha = 0.52f), radius = 4f, center = Offset(128f, 36f))
                        drawCircle(color = fgEnd.copy(alpha = 0.62f), radius = 2.8f, center = Offset(202f, 30f))
                    }
                    NameplateMotif.WAVE -> {
                        val wave1 = Path().apply {
                            moveTo(20f, 76f)
                            cubicTo(70f, 28f, 128f, 84f, 178f, 36f)
                            cubicTo(196f, 18f, 210f, 22f, 224f, 14f)
                            lineTo(224f, 96f); lineTo(20f, 96f); close()
                        }
                        drawPath(wave1, color = fgEnd.copy(alpha = 0.16f))
                        val wave2 = Path().apply {
                            moveTo(40f, 86f)
                            cubicTo(94f, 42f, 146f, 92f, 224f, 44f)
                            lineTo(224f, 96f); lineTo(40f, 96f); close()
                        }
                        drawPath(wave2, color = fgStart.copy(alpha = 0.14f))
                        drawCircle(color = fgStart.copy(alpha = 0.42f), radius = 3.5f, center = Offset(182f, 24f))
                    }
                    NameplateMotif.CONSTELLATION -> {
                        val line = Path().apply {
                            moveTo(98f, 70f); lineTo(132f, 38f); lineTo(168f, 52f); lineTo(198f, 22f)
                        }
                        drawPath(
                            line,
                            color = fgStart.copy(alpha = 0.28f),
                            style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 3f)))
                        )
                        drawCircle(color = fgEnd.copy(alpha = 0.12f), radius = 18f, center = Offset(198f, 22f))
                        drawCircle(color = fgEnd.copy(alpha = 0.55f), radius = 3f, center = Offset(98f, 70f))
                        drawCircle(color = fgStart.copy(alpha = 0.45f), radius = 4.2f, center = Offset(132f, 38f))
                        drawCircle(color = fgEnd.copy(alpha = 0.60f), radius = 3.5f, center = Offset(168f, 52f))
                        drawCircle(color = fgStart.copy(alpha = 0.36f), radius = 5f, center = Offset(198f, 22f))
                    }
                }
            }
        }
        content()
    }
}

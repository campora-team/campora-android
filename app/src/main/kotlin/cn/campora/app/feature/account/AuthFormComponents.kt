package cn.campora.app.feature.account

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.campora.app.R
import cn.campora.app.design.*
import kotlinx.coroutines.delay

internal enum class AuthFlowStep {
    WELCOME,
    LEGAL,
    STATS,
    ACCOUNT_CHOICE,
    EMAIL,
    VERIFY_CODE,
    SET_PASSWORD,
    ENTER_PASSWORD
}

internal val AuthFlowStep.isGuideStep: Boolean
    get() = this == AuthFlowStep.WELCOME ||
        this == AuthFlowStep.LEGAL ||
        this == AuthFlowStep.STATS ||
        this == AuthFlowStep.ACCOUNT_CHOICE

internal val QqBrandBlue = Color(0xFF12B7F5)

/** Extracts a 6-digit verification code from raw input or pasted email snippets. */
internal fun extractOtpDigits(raw: String, length: Int = 6): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    val exact = Regex("""(?<!\d)(\d{$length})(?!\d)""").find(trimmed)?.groupValues?.get(1)
    if (exact != null) return exact
    return trimmed.filter { it.isDigit() }.take(length)
}

@Composable
internal fun QqSymbolGlyph(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.brand_qq_symbol),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(22.dp)
    )
}

@Composable
internal fun AuthOtpCodeField(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    length: Int = 6,
    enabled: Boolean,
    readOnly: Boolean = false,
    isError: Boolean,
    ink: Color,
    muted: Color,
    outline: Color,
    resendSeconds: Int,
    onResend: () -> Unit,
    onPasteClick: () -> Unit,
    onDone: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    var cursorVisible by remember { mutableStateOf(true) }
    val pine = CampusPalette.lightAccent
    val jadeSoft = CampusPalette.lightAccentContainer

    LaunchedEffect(focused, value.length) {
        if (!focused || value.length >= length) {
            cursorVisible = false
            return@LaunchedEffect
        }
        cursorVisible = true
        while (true) {
            delay(520L)
            cursorVisible = !cursorVisible
        }
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "6 位验证码",
            Modifier.padding(start = 4.dp),
            style = CampusTypography.caption.copy(fontWeight = FontWeight.Medium),
            color = muted
        )

        BasicTextField(
            value = value,
            onValueChange = { raw ->
                if (!readOnly && enabled) {
                    onChange(extractOtpDigits(raw, length))
                }
            },
            singleLine = true,
            enabled = enabled,
            readOnly = readOnly,
            cursorBrush = SolidColor(Color.Transparent),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { if (!readOnly) onDone() }),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = "6 位验证码输入框" },
            decorationBox = {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repeat(length) { idx ->
                        val ch = value.getOrNull(idx)?.toString().orEmpty()
                        val isActiveCell = focused && !isError && idx == value.length.coerceAtMost(length - 1) && (ch.isEmpty() || idx == length - 1)
                        val borderColor = when {
                            isError -> CampusDanger
                            isActiveCell -> pine
                            ch.isNotEmpty() -> ink.copy(alpha = 0.22f)
                            else -> outline
                        }
                        val borderWidth = if (isActiveCell || isError) 1.5.dp else 0.7.dp
                        Box(
                            Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .border(borderWidth, borderColor, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                ch.isNotEmpty() -> Text(
                                    text = ch,
                                    fontSize = 22.sp,
                                    lineHeight = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ink,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                )
                                isActiveCell && cursorVisible -> Box(
                                    Modifier
                                        .width(2.dp)
                                        .height(22.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(pine)
                                )
                            }
                        }
                    }
                }
            }
        )

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val canResend = enabled && !readOnly && resendSeconds == 0
            Text(
                text = if (resendSeconds > 0) "${resendSeconds}s 后可重新发送" else "重新发送验证码",
                style = CampusTypography.caption.copy(
                    fontWeight = if (canResend) FontWeight.SemiBold else FontWeight.Normal,
                    fontFeatureSettings = "tnum"
                ),
                color = if (canResend) pine else muted,
                modifier = Modifier
                    .clip(CampusShapes.pill)
                    .campusClickable(enabled = canResend, role = Role.Button, onClick = onResend)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
            Text(
                text = "粘贴验证码",
                style = CampusTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled && !readOnly) pine else muted,
                modifier = Modifier
                    .clip(CampusShapes.pill)
                    .background(jadeSoft)
                    .campusClickable(enabled = enabled && !readOnly, role = Role.Button, onClick = onPasteClick)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
internal fun AuthCapsuleField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    enabled: Boolean,
    readOnly: Boolean = false,
    isError: Boolean,
    dark: Boolean,
    outline: Color,
    ink: Color,
    muted: Color,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
    onAction: () -> Unit
) {
    val fill = Color.White
    val borderColor = if (isError) CampusDanger else outline
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            label,
            Modifier.padding(start = 6.dp),
            style = CampusTypography.caption.copy(fontWeight = FontWeight.Medium),
            color = muted
        )
        OutlinedTextField(
            value = value,
            onValueChange = { if (!readOnly) onChange(it) },
            singleLine = true,
            enabled = enabled,
            readOnly = readOnly,
            isError = isError,
            placeholder = if (placeholder.isNotEmpty()) ({
                Text(placeholder, style = CampusTypography.body, color = muted.copy(alpha = 0.65f))
            }) else null,
            trailingIcon = trailingIcon,
            modifier = modifier
                .fillMaxWidth()
                .settingsRowHeight()
                .semantics { contentDescription = label },
            textStyle = LocalTextStyle.current.copy(fontSize = 16.sp),
            shape = CampusShapes.pill,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = fill,
                unfocusedContainerColor = fill,
                disabledContainerColor = fill,
                errorContainerColor = fill,
                focusedBorderColor = CampusPalette.lightAccent,
                unfocusedBorderColor = borderColor,
                disabledBorderColor = outline,
                errorBorderColor = CampusDanger,
                focusedTextColor = ink,
                unfocusedTextColor = ink,
                disabledTextColor = muted,
                errorTextColor = ink,
                cursorColor = CampusPalette.lightAccent
            ),
            visualTransformation = visualTransformation,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(
                onDone = { if (!readOnly) onAction() },
                onNext = { if (!readOnly) onAction() }
            )
        )
    }
}

@Composable
internal fun AuthQqBarButton(
    enabled: Boolean = true,
    busy: Boolean = false,
    succeeded: Boolean = false,
    failed: Boolean = false,
    onClick: () -> Unit
) {
    val activeState = busy || succeeded || failed
    val outcome = when {
        succeeded -> CampusSpinnerOutcome.SUCCESS
        failed -> CampusSpinnerOutcome.FAILURE
        else -> CampusSpinnerOutcome.LOADING
    }
    Box(
        Modifier.campusPrimaryButtonSize()
            .clip(CampusShapes.pill)
            .background(if (enabled || activeState) QqBrandBlue else QqBrandBlue.copy(alpha = 0.55f))
            .campusClickable(enabled = enabled && !activeState, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = activeState,
            transitionSpec = {
                ((fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(180))) togetherWith fadeOut(tween(110)))
                    .using(SizeTransform(clip = false))
            },
            contentAlignment = Alignment.Center,
            label = "qqAuthButtonState"
        ) { active ->
            if (active) {
                CampusSpinnerToCheck(outcome = outcome, contentColor = Color.White)
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QqSymbolGlyph()
                    CampusCenteredButtonText(
                        "使用 QQ 账户继续",
                        fontSize = SchoolAuthButtonTextSize,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
internal fun AuthPillButton(
    text: String,
    filled: Boolean,
    enabled: Boolean = true,
    interactive: Boolean = true,
    busy: Boolean = false,
    succeeded: Boolean = false,
    failed: Boolean = false,
    ghostOutlined: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val style = when {
        filled -> CampusButtonStyle.PRIMARY
        ghostOutlined -> CampusButtonStyle.GHOST_OUTLINED
        else -> CampusButtonStyle.SECONDARY
    }
    CampusButton(
        text = text,
        style = style,
        enabled = enabled,
        interactive = interactive,
        busy = busy,
        succeeded = succeeded,
        failed = failed,
        leadingIcon = leadingIcon,
        onClick = onClick
    )
}

@Composable
internal fun AuthOrDivider(outline: Color, muted: Color) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(Modifier.weight(1f), thickness = CampusSpacing.dividerThickness, color = outline)
        Text("或", style = CampusTypography.caption, color = muted)
        HorizontalDivider(Modifier.weight(1f), thickness = CampusSpacing.dividerThickness, color = outline)
    }
}

@Composable
internal fun AuthLegalFooter(
    muted: Color,
    open: (String) -> Unit
) {
    val text = remember(muted) {
        buildAnnotatedString {
            withLink(
                LinkAnnotation.Clickable(
                    tag = "terms",
                    styles = TextLinkStyles(SpanStyle(color = muted, textDecoration = TextDecoration.Underline))
                ) { open("https://campora.cn/terms") }
            ) { append("使用条款") }
            append("  ·  ")
            withLink(
                LinkAnnotation.Clickable(
                    tag = "privacy",
                    styles = TextLinkStyles(SpanStyle(color = muted, textDecoration = TextDecoration.Underline))
                ) { open("https://campora.cn/privacy") }
            ) { append("隐私政策") }
        }
    }
    Text(
        text = text,
        style = CampusTypography.caption,
        color = muted,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
    )
}

@Composable
internal fun PasswordRuleLine(label: String, met: Boolean, accent: Color, muted: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            Icons.Default.Check,
            contentDescription = null,
            tint = if (met) accent else muted.copy(alpha = 0.45f),
            modifier = Modifier.size(14.dp)
        )
        Text(
            label,
            style = CampusTypography.badge,
            color = if (met) accent else muted
        )
    }
}

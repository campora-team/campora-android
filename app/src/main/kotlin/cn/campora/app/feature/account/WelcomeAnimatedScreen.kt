package cn.campora.app.feature.account

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import cn.campora.app.R
import cn.campora.app.design.*
import kotlinx.coroutines.delay

internal data class WelcomePhrase(
    val headline: String,
    val subtitle: String
)

internal val welcomePhrases = listOf(
    WelcomePhrase(
        headline = "让校园生活更顺手",
        subtitle = "课表 · 作业 · 考试 · 电费 · 班车"
    ),
    WelcomePhrase(
        headline = "教务课表一键同步",
        subtitle = "单屏全显，课前准时提醒"
    ),
    WelcomePhrase(
        headline = "空教室与校车随手查",
        subtitle = "多校区课表与时刻表随手查"
    ),
    WelcomePhrase(
        headline = "作业日程不错过",
        subtitle = "截止提醒、附件查看与本地缓存"
    )
)

internal enum class WelcomeTypePhase { TYPING, HOLDING, DELETING, GAP }

@Composable
private fun WelcomeNotebookGrid(alpha: Float) {
    if (alpha <= 0.005f) return
    val gridColor = CampusPalette.brandLightPrimary.copy(alpha = 0.055f * alpha)
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val stepPx = 24.dp.toPx()
            onDrawBehind {
                var x = stepPx
                while (x < size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += stepPx
                }
                var y = stepPx
                while (y < size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += stepPx
                }
            }
        }
    )
}

@Stable
internal class WelcomeTypewriterState(initialFullLength: Int = 0) {
    var phraseIndex by mutableIntStateOf(0)
    var visibleChars by mutableIntStateOf(initialFullLength)
    var phase by mutableStateOf(WelcomeTypePhase.TYPING)
}

/**
 * Unified 4-step first-launch guide stage:
 * WELCOME -> LEGAL (1/3) -> STATS (2/3) -> ACCOUNT_CHOICE (3/3).
 *
 * A single shared Logo + Campora (CamporaSans) lockup smoothly translates & scales
 * from center on WELCOME to the top-left corner across the following 3 steps.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnboardingGuideStage(
    step: AuthFlowStep,
    qqBusy: Boolean,
    qqSucceeded: Boolean,
    qqFailed: Boolean,
    emailBusy: Boolean,
    active: Boolean,
    typewriterState: WelcomeTypewriterState = remember { WelcomeTypewriterState() },
    onStart: () -> Unit,
    onBack: () -> Unit,
    onAgreeLegal: () -> Unit,
    onDisagreeExit: () -> Unit,
    onChooseStats: (Boolean) -> Unit,
    onQqClick: () -> Unit,
    onEmailClick: () -> Unit,
    onEnterDirectly: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var isResumed by remember { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            isResumed = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                isResumed = false
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    val animatorsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val runningTypewriter = active && step == AuthFlowStep.WELCOME && isResumed && animatorsEnabled
    var cursorVisible by remember { mutableStateOf(true) }
    val phrase = welcomePhrases[typewriterState.phraseIndex]
    val onTypeTick = rememberCampusTickFeedback()
    val isTypingOrDeleting = typewriterState.phase == WelcomeTypePhase.TYPING || typewriterState.phase == WelcomeTypePhase.DELETING

    LaunchedEffect(runningTypewriter, animatorsEnabled) {
        if (!animatorsEnabled) {
            typewriterState.visibleChars = welcomePhrases[typewriterState.phraseIndex].headline.length
            typewriterState.phase = WelcomeTypePhase.HOLDING
            return@LaunchedEffect
        }
        if (!runningTypewriter) return@LaunchedEffect
        if (typewriterState.phraseIndex == 0 && typewriterState.visibleChars == 0 && typewriterState.phase == WelcomeTypePhase.TYPING) {
            delay(220L)
        }
        while (true) {
            val currentPhrase = welcomePhrases[typewriterState.phraseIndex]
            val target = currentPhrase.headline.length
            when (typewriterState.phase) {
                WelcomeTypePhase.TYPING -> {
                    while (typewriterState.visibleChars < target) {
                        delay(72L)
                        typewriterState.visibleChars += 1
                        onTypeTick()
                    }
                    typewriterState.phase = WelcomeTypePhase.HOLDING
                }
                WelcomeTypePhase.HOLDING -> {
                    delay(2_200L)
                    typewriterState.phase = WelcomeTypePhase.DELETING
                }
                WelcomeTypePhase.DELETING -> {
                    while (typewriterState.visibleChars > 0) {
                        delay(32L)
                        typewriterState.visibleChars -= 1
                    }
                    typewriterState.phase = WelcomeTypePhase.GAP
                }
                WelcomeTypePhase.GAP -> {
                    delay(180L)
                    typewriterState.phraseIndex = (typewriterState.phraseIndex + 1) % welcomePhrases.size
                    typewriterState.phase = WelcomeTypePhase.TYPING
                }
            }
        }
    }

    LaunchedEffect(isTypingOrDeleting, runningTypewriter) {
        if (!runningTypewriter || isTypingOrDeleting) {
            cursorVisible = true
            return@LaunchedEffect
        }
        cursorVisible = true
        while (true) {
            delay(530L)
            cursorVisible = !cursorVisible
        }
    }

    val inFlow = step != AuthFlowStep.WELCOME
    val motionSpec = tween<Float>(durationMillis = 520, easing = FastOutSlowInEasing)
    val inFlowProgress by animateFloatAsState(
        targetValue = if (inFlow) 1f else 0f,
        animationSpec = motionSpec,
        label = "guideBrandFlight"
    )
    val stageBg = lerp(CampusPalette.brandLightBg, CampusPalette.lightBackground, inFlowProgress)
    val statusTop = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
    val density = LocalDensity.current

    var lockupWidthPx by remember { mutableIntStateOf(0) }
    var lockupHeightPx by remember { mutableIntStateOf(0) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(stageBg)
    ) {
        Box(Modifier.fillMaxSize().blockChromeTouches())
        WelcomeNotebookGrid(alpha = (1f - inFlowProgress).coerceIn(0f, 1f))

        val screenWidthPx = with(density) { maxWidth.toPx() }
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val dockX = with(density) { 20.dp.toPx() }
        val dockY = with(density) { (statusTop + 16.dp).toPx() }
        val welcomeScale = 1.46f
        val startX = if (lockupWidthPx > 0) (screenWidthPx - lockupWidthPx * welcomeScale) * 0.5f else dockX
        val startY = if (lockupHeightPx > 0) screenHeightPx * 0.36f - lockupHeightPx * welcomeScale * 0.5f else screenHeightPx * 0.34f
        val currentScale = welcomeScale + (1f - welcomeScale) * inFlowProgress
        val currentX = startX + (dockX - startX) * inFlowProgress
        val currentY = startY + (dockY - startY) * inFlowProgress

        // Top-right 3-segment step indicator (steps 1–3)
        val activeStepIndex = when (step) {
            AuthFlowStep.LEGAL -> 0
            AuthFlowStep.STATS -> 1
            AuthFlowStep.ACCOUNT_CHOICE -> 2
            else -> -1
        }
        Row(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = statusTop + 29.dp, end = 20.dp)
                .graphicsLayer {
                    alpha = ((inFlowProgress - 0.25f) / 0.75f).coerceIn(0f, 1f)
                    translationY = with(density) { (-6.dp).toPx() } * (1f - inFlowProgress)
                },
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { idx ->
                val isCurrent = idx == activeStepIndex
                val isDone = idx < activeStepIndex
                val segWidth by animateDpAsState(
                    targetValue = if (isCurrent) 24.dp else 14.dp,
                    animationSpec = tween(280, easing = FastOutSlowInEasing),
                    label = "guideProgWidth"
                )
                Box(
                    Modifier
                        .width(segWidth)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            when {
                                isCurrent -> CampusPalette.brandLightPrimary
                                isDone -> CampusPalette.brandLightPrimary.copy(alpha = 0.42f)
                                else -> Color(0x1F1C1C1E)
                            }
                        )
                )
            }
        }

        // Animated content layer for steps 0–3
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val forward = targetState.ordinal >= initialState.ordinal
                if (initialState == AuthFlowStep.WELCOME || targetState == AuthFlowStep.WELCOME) {
                    fadeIn(tween(340, delayMillis = 90, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(180, easing = FastOutSlowInEasing))
                } else {
                    val shift = if (forward) 1 else -1
                    (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                        slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { it / 12 * shift }) togetherWith
                        (fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 14 * shift })
                }
            },
            label = "guideStepContent",
            modifier = Modifier.fillMaxSize()
        ) { currentStep ->
            when (currentStep) {
                AuthFlowStep.WELCOME -> GuideWelcomeStep(
                    headline = phrase.headline,
                    subtitle = phrase.subtitle,
                    typewriterState = typewriterState,
                    cursorVisible = cursorVisible,
                    onStart = onStart
                )
                AuthFlowStep.LEGAL -> GuideLegalStep(
                    statusTop = statusTop,
                    onBack = onBack,
                    onAgree = onAgreeLegal,
                    onDisagreeExit = onDisagreeExit,
                    onOpenUrl = onOpenUrl
                )
                AuthFlowStep.STATS -> GuideStatsStep(
                    statusTop = statusTop,
                    onBack = onBack,
                    onChoose = onChooseStats
                )
                AuthFlowStep.ACCOUNT_CHOICE -> GuideAccountChoiceStep(
                    statusTop = statusTop,
                    qqBusy = qqBusy,
                    qqSucceeded = qqSucceeded,
                    qqFailed = qqFailed,
                    emailBusy = emailBusy,
                    onBack = onBack,
                    onQqClick = onQqClick,
                    onEmailClick = onEmailClick,
                    onEnterDirectly = onEnterDirectly
                )
                else -> Unit
            }
        }

        // Single shared-element brand lockup (stays mounted across all 4 guide steps)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier
                .onSizeChanged {
                    lockupWidthPx = it.width
                    lockupHeightPx = it.height
                }
                .graphicsLayer {
                    translationX = currentX
                    translationY = currentY
                    scaleX = currentScale
                    scaleY = currentScale
                    transformOrigin = TransformOrigin(0f, 0f)
                }
        ) {
            Image(
                painter = painterResource(R.drawable.brand_artwork_light),
                contentDescription = "Campora",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(0.5.dp, CampusPalette.brandLightPrimary.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
            )
            Text(
                text = "Campora",
                fontFamily = CamporaBrandFontFamily,
                fontSize = 20.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.25.sp,
                color = CampusPalette.brandLightPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GuideWelcomeStep(
    headline: String,
    subtitle: String,
    typewriterState: WelcomeTypewriterState,
    cursorVisible: Boolean,
    onStart: () -> Unit
) {
    val pine = CampusPalette.brandLightPrimary
    val subPine = CampusPalette.brandLightSecondary

    Box(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp)
    ) {
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = 0.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(22.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.heightIn(min = 26.dp)
            ) {
                Text(
                    text = headline.take(typewriterState.visibleChars),
                    fontSize = 17.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = pine,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
                if (typewriterState.visibleChars > 0) Spacer(Modifier.width(2.dp))
                Box(
                    Modifier
                        .width(2.dp)
                        .height(17.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (cursorVisible) pine else Color.Transparent)
                )
            }
            Spacer(Modifier.height(6.dp))
            AnimatedContent(
                targetState = subtitle,
                transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(220)) },
                label = "welcomeSub"
            ) { sub ->
                Text(
                    text = sub,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = subPine,
                    textAlign = TextAlign.Center
                )
            }
        }

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CampusButton(
                text = "开始",
                modifier = Modifier.fillMaxWidth(),
                style = CampusButtonStyle.PRIMARY,
                onClick = onStart
            )
        }
    }
}

@Composable
private fun GuideStepScaffold(
    statusTop: androidx.compose.ui.unit.Dp,
    backLabel: String,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    body: @Composable ColumnScope.() -> Unit,
    actions: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(top = statusTop + 62.dp, start = 22.dp, end = 22.dp, bottom = 22.dp)
    ) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "‹ $backLabel",
                style = CampusTypography.caption.copy(fontWeight = FontWeight.Medium, fontSize = 13.5.sp),
                color = CampusPalette.lightMuted,
                modifier = Modifier
                    .clip(CampusShapes.pill)
                    .campusClickable(role = Role.Button, onClick = onBack)
                    .padding(vertical = 6.dp, horizontal = 2.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = CampusTypography.pageTitle.copy(
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                ),
                color = CampusPalette.lightInk
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = CampusTypography.secondaryBody.copy(lineHeight = 21.sp),
                color = CampusPalette.lightMuted
            )
            Spacer(Modifier.height(20.dp))
            body()
        }
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = actions
        )
    }
}

@Composable
private fun GuideInfoCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(CampusShapes.heroCard)
            .background(Color.White)
            .border(0.6.dp, Color(0x141C1C1E), CampusShapes.heroCard)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}

@Composable
private fun GuideHighlightRow(badge: String, title: String, desc: String, badgeBg: Color, badgeInk: Color) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Text(badge, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = badgeInk)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = CampusTypography.secondaryBody.copy(fontWeight = FontWeight.SemiBold), color = CampusPalette.lightInk)
            Text(desc, style = CampusTypography.caption.copy(lineHeight = 18.sp), color = CampusPalette.lightMuted)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuideLegalStep(
    statusTop: androidx.compose.ui.unit.Dp,
    onBack: () -> Unit,
    onAgree: () -> Unit,
    onDisagreeExit: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val pine = CampusPalette.lightAccent
    val jadeSoft = CampusPalette.lightAccentContainer
    GuideStepScaffold(
        statusTop = statusTop,
        backLabel = "返回",
        title = "使用前请阅读并同意",
        subtitle = "我们用清楚、直接的方式说明 Campora 如何处理你的信息。",
        onBack = onBack,
        body = {
            GuideInfoCard {
                GuideHighlightRow("1", "校园密码仅留在手机里", "学校账号、密码与教务结果仅本机加密保存，不会上传至 Campora 服务器。", jadeSoft, pine)
                Box(Modifier.fillMaxWidth().padding(start = 42.dp).height(0.6.dp).background(Color(0x141C1C1E)))
                GuideHighlightRow("2", "免费、无开屏广告", "不接入第三方广告追踪 SDK，也不推送无关推广。", jadeSoft, pine)
                Box(Modifier.fillMaxWidth().padding(start = 42.dp).height(0.6.dp).background(Color(0x141C1C1E)))
                GuideHighlightRow("3", "客户端代码公开可查", "Android 客户端采用 Apache-2.0 开源协议，随时可查验行为。", jadeSoft, pine)
            }
            Spacer(Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "隐私政策" to "https://campora.cn/privacy",
                    "使用条款" to "https://campora.cn/terms",
                    "开源许可" to "https://campora.cn/licenses"
                ).forEach { (label, url) ->
                    Text(
                        label,
                        style = CampusTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = pine,
                        modifier = Modifier
                            .clip(CampusShapes.pill)
                            .background(Color.White)
                            .border(0.6.dp, Color(0x141C1C1E), CampusShapes.pill)
                            .campusClickable(role = Role.Button) { onOpenUrl(url) }
                            .padding(horizontal = 13.dp, vertical = 7.dp)
                    )
                }
            }
        },
        actions = {
            CampusButton("同意并继续", Modifier.fillMaxWidth(), onClick = onAgree)
            CampusButton("不同意并退出", Modifier.fillMaxWidth(), style = CampusButtonStyle.GHOST_OUTLINED, onClick = onDisagreeExit)
        }
    )
}

@Composable
private fun GuideStatsStep(
    statusTop: androidx.compose.ui.unit.Dp,
    onBack: () -> Unit,
    onChoose: (Boolean) -> Unit
) {
    val pine = CampusPalette.lightAccent
    val jadeSoft = CampusPalette.lightAccentContainer
    GuideStepScaffold(
        statusTop = statusTop,
        backLabel = "上一步",
        title = "是否参与使用统计？",
        subtitle = "你的选择保存在本机，后续随时可在「设置 → 常规」里开启或关闭。",
        onBack = onBack,
        body = {
            GuideInfoCard {
                GuideHighlightRow("✓", "仅包含匿名基础统计", "只记录应用版本、功能使用频次与崩溃情况，用来发现问题和排期优化。", jadeSoft, pine)
                Box(Modifier.fillMaxWidth().padding(start = 42.dp).height(0.6.dp).background(Color(0x141C1C1E)))
                GuideHighlightRow("×", "绝不包含个人与校园隐私", "不会上传学号、学校账号、密码、课表内容、成绩或宿舍房间号。", Color(0xFFFCECEB), CampusPalette.lightDanger)
            }
        },
        actions = {
            CampusButton("参与统计", Modifier.fillMaxWidth(), onClick = { onChoose(true) })
            CampusButton("暂不参与", Modifier.fillMaxWidth(), style = CampusButtonStyle.SECONDARY, onClick = { onChoose(false) })
            Text(
                "无论选哪项，都不影响任何校园功能正常使用。",
                style = CampusTypography.caption,
                color = CampusPalette.lightInactiveGlyph,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
            )
        }
    )
}

@Composable
private fun GuideAccountChoiceStep(
    statusTop: androidx.compose.ui.unit.Dp,
    qqBusy: Boolean,
    qqSucceeded: Boolean,
    qqFailed: Boolean,
    emailBusy: Boolean,
    onBack: () -> Unit,
    onQqClick: () -> Unit,
    onEmailClick: () -> Unit,
    onEnterDirectly: () -> Unit
) {
    val pine = CampusPalette.lightAccent
    val jadeSoft = CampusPalette.lightAccentContainer
    val busy = qqBusy || emailBusy || qqSucceeded || qqFailed
    GuideStepScaffold(
        statusTop = statusTop,
        backLabel = "上一步",
        title = "开启你的校园助手",
        subtitle = "登录 Campora ID 可同步装扮、通知与个性化设置；也可以直接进入，之后随时在「我的」里登录。",
        onBack = onBack,
        body = {
            GuideInfoCard {
                GuideHighlightRow(
                    "✦",
                    "Campora ID 与学校账号分开",
                    "不登录 Campora ID，依然可以正常绑定学校、查课表、作业、电费和班车。",
                    jadeSoft,
                    pine
                )
            }
        },
        actions = {
            AuthQqBarButton(enabled = !emailBusy, busy = qqBusy, succeeded = qqSucceeded, failed = qqFailed, onClick = onQqClick)
            AuthPillButton(
                text = "使用电子邮件继续",
                filled = false,
                enabled = !emailBusy,
                interactive = !busy,
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Email,
                        contentDescription = null,
                        tint = CampusPalette.lightInk,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = onEmailClick
            )
            CampusButton(
                text = "直接进入 App",
                modifier = Modifier.fillMaxWidth(),
                style = CampusButtonStyle.GHOST_OUTLINED,
                enabled = !busy,
                onClick = onEnterDirectly
            )
        }
    )
}

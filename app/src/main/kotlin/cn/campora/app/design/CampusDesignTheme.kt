package cn.campora.app.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.random.Random
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlassColors
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.core.glasmioColorScheme
import io.github.neoruaa.glasmio.glass.*
import io.github.neoruaa.glasmio.icons.GlasmioIconProvider
import io.github.neoruaa.glasmio.icons.GlasmioIconResolver
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.ui.*

internal enum class CampusDesignTheme(val id: String, val label: String) {
    CLASSIC("classic", "经典"), LIQUID_GLASS("liquid_glass", "Liquid Glass");

    companion object {
        fun fromId(id: String?) = when (id) {
            "glass", "liquid_glass" -> LIQUID_GLASS
            else -> CLASSIC
        }
    }
}

internal val LocalCampusDesign = staticCompositionLocalOf { CampusDesignTheme.CLASSIC }
internal val LocalCampusDark = staticCompositionLocalOf { false }

/** Only the home tab bar samples the real page. Keep app Material3 styles. */
@Composable internal fun CampusPageLayers(
    modifier: Modifier,
    glassNavigation: Boolean = false,
    sampled: @Composable BoxScope.() -> Unit,
    overlay: @Composable BoxScope.() -> Unit
) {
    if (!glassNavigation) {
        Box(modifier) { sampled(); overlay() }
    } else {
        val colors = MaterialTheme.colorScheme
        val shapes = MaterialTheme.shapes
        val typography = MaterialTheme.typography
        val appearance = remember { glassBarAppearance() }
        val glassColors = remember { glassBarColors() }
        GlasmioTheme(
            isDark = false,
            colorScheme = glasmioColorScheme(isDark = false, accent = CampusPalette.lightInk),
            colors = glassColors,
            appearance = appearance
        ) {
            GlasmioBackdropHost(
                modifier = modifier,
                sampledContent = {
                    MaterialTheme(colorScheme = colors, shapes = shapes, typography = typography) {
                        Box(Modifier.fillMaxSize().background(colors.background)) { sampled() }
                    }
                },
                overlayContent = {
                    MaterialTheme(colorScheme = colors, shapes = shapes, typography = typography) { overlay() }
                }
            )
        }
    }
}

// Use Glasmio's built-in Clear preset (glassDiffusion = 0f) on light mode; adaptiveColorScheme stays off.
internal fun glassBarAppearance(dark: Boolean = false) = GlassAppearance(
    adaptiveColorScheme = false,
    glassDiffusion = 0f
)

// Native Glasmio light glass container paired with Campora's crisp light ink/muted roles.
internal fun glassBarColors(dark: Boolean = false): GlassColors = defaultGlassColors(
    isDark = false,
    accent = CampusPalette.lightInk
).copy(
    content = CampusPalette.lightInk,
    secondaryContent = CampusPalette.lightMuted
)

/**
 * Pure scroll-delta accumulator driving iOS 26-style bottom bar minimization.
 * Content scrolling down yields negative [consumedY]; scrolling up yields positive [consumedY].
 */
internal class GlassBarScrollReducer(
    private val collapseThresholdPx: Float,
    private val expandThresholdPx: Float
) {
    var compact: Boolean = false
        private set
    private var downwardAccum = 0f
    private var upwardAccum = 0f

    fun onPostScroll(consumedY: Float): Boolean {
        if (consumedY < -0.5f) {
            upwardAccum = 0f
            downwardAccum += -consumedY
            if (!compact && downwardAccum >= collapseThresholdPx) {
                compact = true
                downwardAccum = 0f
            }
        } else if (consumedY > 0.5f) {
            downwardAccum = 0f
            upwardAccum += consumedY
            if (compact && upwardAccum >= expandThresholdPx) {
                compact = false
                upwardAccum = 0f
            }
        }
        return compact
    }

    fun expand(): Boolean {
        compact = false
        downwardAccum = 0f
        upwardAccum = 0f
        return false
    }
}

/** Mochi Sprite mascot icon for the AI assistant entry button, with live eye-gaze tracking and expressive micro-animations. */
@Composable internal fun AiSparkleIcon(
    color: Color,
    modifier: Modifier = Modifier.size(24.dp),
    gazeEnabled: Boolean = false,
    thinking: Boolean = false,
    happyTrigger: Int = 0,
    happy: Boolean = false
) {
    val bodyPath = remember {
        Path().apply {
            moveTo(12f, 4.2f)
            cubicTo(17.5f, 4.2f, 20.4f, 8.2f, 20.4f, 13.4f)
            cubicTo(20.4f, 17.6f, 17.4f, 19.8f, 12f, 19.8f)
            cubicTo(6.6f, 19.8f, 3.6f, 17.6f, 3.6f, 13.4f)
            cubicTo(3.6f, 8.2f, 6.5f, 4.2f, 12f, 4.2f)
            close()
        }
    }
    val gazeState = if (gazeEnabled) LocalAiPetGaze.current else null
    var iconCenterRoot by remember { mutableStateOf<Offset?>(null) }
    val eyeDx = remember { Animatable(0f) }
    val eyeDy = remember { Animatable(0f) }
    val leftBlinkScaleY = remember { Animatable(1f) }
    val rightBlinkScaleY = remember { Animatable(1f) }
    val sleepyScaleY = remember { Animatable(1f) }
    var isHappyBurst by remember { mutableStateOf(false) }

    LaunchedEffect(happyTrigger) {
        if (happyTrigger > 0) {
            isHappyBurst = true
            delay(650L)
            isHappyBurst = false
        }
    }

    LaunchedEffect(thinking) {
        if (thinking) {
            eyeDy.animateTo(-1.6f, tween(220))
            while (true) {
                eyeDx.animateTo(1.4f, tween(520))
                eyeDx.animateTo(-1.4f, tween(520))
            }
        }
    }

    if (gazeEnabled) {
        LaunchedEffect(gazeState, thinking) {
            if (thinking) return@LaunchedEffect
            val gazeSpec = spring<Float>(dampingRatio = 0.76f, stiffness = 1800f)
            val returnSpec = spring<Float>(dampingRatio = 0.78f, stiffness = 420f)
            snapshotFlow {
                val target = gazeState?.targetRootOffset
                val pointerActive = gazeState?.isPointerActive == true
                val seq = gazeState?.interactionSeq ?: 0L
                val center = iconCenterRoot
                arrayOf(target, pointerActive, center, seq)
            }.collectLatest { state ->
                val target = state[0] as Offset?
                val pointerActive = state[1] as Boolean
                val center = state[2] as Offset?
                if (pointerActive) {
                    launch { sleepyScaleY.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 700f)) }
                }
                if (target != null && center != null) {
                    val offset = AiPetGazeMath.computeEyeOffset(
                        targetRootX = target.x,
                        targetRootY = target.y,
                        iconCenterRootX = center.x,
                        iconCenterRootY = center.y
                    )
                    launch { eyeDx.animateTo(offset.x, gazeSpec) }
                    launch { eyeDy.animateTo(offset.y, gazeSpec) }
                    if (!pointerActive) {
                        delay(AiPetGazeMath.IDLE_RETURN_MS)
                        launch { eyeDx.animateTo(0f, returnSpec) }
                        launch { eyeDy.animateTo(0f, returnSpec) }
                        delay(10_800L)
                        launch { sleepyScaleY.animateTo(0.34f, tween(durationMillis = 520)) }
                    }
                } else {
                    launch { eyeDx.animateTo(0f, returnSpec) }
                    launch { eyeDy.animateTo(0f, returnSpec) }
                    delay(12_000L)
                    launch { sleepyScaleY.animateTo(0.34f, tween(durationMillis = 520)) }
                }
            }
        }
        LaunchedEffect(Unit) {
            while (true) {
                delay(Random.nextLong(3400L, 5400L))
                val isWink = Random.nextInt(4) == 0
                if (isWink) {
                    rightBlinkScaleY.animateTo(0.12f, tween(durationMillis = 80))
                    delay(90L)
                    rightBlinkScaleY.animateTo(1f, tween(durationMillis = 120))
                } else {
                    launch {
                        leftBlinkScaleY.animateTo(0.12f, tween(durationMillis = 75))
                        leftBlinkScaleY.animateTo(1f, tween(durationMillis = 115))
                    }
                    rightBlinkScaleY.animateTo(0.12f, tween(durationMillis = 75))
                    rightBlinkScaleY.animateTo(1f, tween(durationMillis = 115))
                }
            }
        }
    }

    val isCurious = gazeEnabled && !thinking && gazeState?.isPointerActive == true &&
        hypot(eyeDx.value, eyeDy.value) > 1.2f
    val leftCuriousScale by animateFloatAsState(
        targetValue = when {
            isCurious && eyeDx.value < 0f -> 1.14f
            isCurious && eyeDx.value > 0f -> 0.90f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "mochiLeftCurious"
    )
    val rightCuriousScale by animateFloatAsState(
        targetValue = when {
            isCurious && eyeDx.value > 0f -> 1.14f
            isCurious && eyeDx.value < 0f -> 0.90f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "mochiRightCurious"
    )

    val canvasModifier = if (gazeEnabled) {
        modifier.onGloballyPositioned { iconCenterRoot = it.boundsInRoot().center }
    } else {
        modifier
    }

    val showHappy = happy || isHappyBurst
    val eyeColor = Color(0xFFFAF8F2) // Warm ceramic white against #1C1C1E body
    Canvas(canvasModifier) {
        scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) {
            drawPath(path = bodyPath, color = color)
            val dx = if (gazeEnabled || thinking) eyeDx.value else 0f
            val dy = if (gazeEnabled || thinking) eyeDy.value else 0f
            if (showHappy) {
                val smileStroke = Stroke(width = 2.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val leftArc = Path().apply {
                    moveTo(6.7f + dx * 0.45f, 13.4f + dy * 0.45f)
                    quadraticTo(8.7f + dx * 0.45f, 10.6f + dy * 0.45f, 10.7f + dx * 0.45f, 13.4f + dy * 0.45f)
                }
                val rightArc = Path().apply {
                    moveTo(13.3f + dx * 0.45f, 13.4f + dy * 0.45f)
                    quadraticTo(15.3f + dx * 0.45f, 10.6f + dy * 0.45f, 17.3f + dx * 0.45f, 13.4f + dy * 0.45f)
                }
                drawPath(leftArc, color = eyeColor, style = smileStroke)
                drawPath(rightArc, color = eyeColor, style = smileStroke)
            } else {
                val sleepy = if (gazeEnabled && !thinking) sleepyScaleY.value else 1f
                val lBlink = if (gazeEnabled) leftBlinkScaleY.value else 1f
                val rBlink = if (gazeEnabled) rightBlinkScaleY.value else 1f

                val lW = 2.45f * leftCuriousScale
                val lH = (3.9f * lBlink * sleepy * leftCuriousScale).coerceAtLeast(0.45f)
                val lY = 12.5f + dy - lH / 2f
                drawRoundRect(
                    color = eyeColor,
                    topLeft = Offset(8.7f + dx - lW / 2f, lY),
                    size = Size(lW, lH),
                    cornerRadius = CornerRadius(lW / 2f, (lH / 2f).coerceAtMost(lW / 2f))
                )

                val rW = 2.45f * rightCuriousScale
                val rH = (3.9f * rBlink * sleepy * rightCuriousScale).coerceAtLeast(0.45f)
                val rY = 12.5f + dy - rH / 2f
                drawRoundRect(
                    color = eyeColor,
                    topLeft = Offset(15.3f + dx - rW / 2f, rY),
                    size = Size(rW, rH),
                    cornerRadius = CornerRadius(rW / 2f, (rH / 2f).coerceAtMost(rW / 2f))
                )
            }
        }
    }
}

/** Floating circular AI entry button used on Home when Classic bottom bar is active. */
@Composable internal fun CampusClassicAiFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = LocalCampusDark.current
    val fill = CampusPalette.card(dark)
    val border = CampusPalette.cardBorder(dark)
    val ink = CampusPalette.ink(dark)
    val source = rememberCampusPressSource()
    val pressed by source.collectIsPressedAsState()
    val overlay = if (dark) Color.White else Color.Black
    Box(
        modifier
            .size(52.dp)
            .then(if (!dark) Modifier.campusShadow(CampusElevation.Content, 26.dp, strength = 0.85f) else Modifier)
            .clip(CircleShape)
            .background(fill)
            .then(if (border.alpha > 0f) Modifier.border(0.5.dp, border, CircleShape) else Modifier)
            .background(overlay.copy(alpha = if (pressed) 0.10f else 0f))
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "AI 助手" },
        contentAlignment = Alignment.Center
    ) {
        AiSparkleIcon(color = ink, modifier = Modifier.size(38.dp), gazeEnabled = true)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun CampusGlasmioBottomBar(
    route: String,
    aiButtonSide: String = "right",
    onBounds: (Rect) -> Unit,
    onOpenAi: () -> Unit,
    compact: Boolean = false,
    onExpand: () -> Unit = {},
    onSelect: (String) -> Unit
) {
    val items = remember {
        listOf(
            GlasmioTabItem("home", "首页", SfSymbol.House),
            GlasmioTabItem("schedule", "日常", SfSymbol.SquareStack),
            GlasmioTabItem("services", "功能", SfSymbol.Ellipsis),
            GlasmioTabItem("my", "我的", SfSymbol.PersonFilled)
        )
    }
    val feedback = rememberCampusTapFeedback()
    val expanded = animateFloatAsState(
        targetValue = if (compact) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
        label = "glassBarCompact"
    )
    val isWide = LocalConfiguration.current.screenWidthDp >= 600
    val barStyle = if (isWide) GlasmioNavigationBarStyle.Horizontal else GlasmioNavigationBarStyle.Portrait
    val homeTab = ClassicTabVectors.get("home")
    val scheduleTab = ClassicTabVectors.get("schedule")
    val servicesTab = ClassicTabVectors.get("services")
    val myTab = ClassicTabVectors.get("my")
    val resolver = remember(homeTab, scheduleTab, servicesTab, myTab) {
        GlasmioIconResolver { name ->
            when (name) {
                "house", "house.fill" -> homeTab
                "square.stack", "square.stack.fill" -> scheduleTab
                "ellipsis" -> servicesTab
                "person", "person.fill" -> myTab
                else -> null
            }
        }
    }
    val navigationColors = remember { glassBarColors() }
    // Render every route in the lens source with true transparent cutout for inner lines.
    val lensIcon: @Composable (GlasmioTabItem<*>, Modifier) -> Unit = { item, slot ->
        BottomGlyph(
            route = item.key as String,
            selected = true,
            color = navigationColors.accent,
            cutout = Color.Transparent,
            modifier = slot,
            trueCutout = true
        )
    }
    Box(
        Modifier.fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.navigationBarsIgnoringVisibility.union(
                    WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                )
            )
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        CompositionLocalProvider(
            LocalCampusHaptics provides false,
            LocalGlassColors provides navigationColors,
            LocalNavigationLensIcon provides lensIcon
        ) {
            BottomNavigationContact(
                backdrop = LocalGlassBackdrop.current,
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
            ) {
                var happyTrigger by remember { mutableIntStateOf(0) }
                val aiBtn: @Composable () -> Unit = {
                    GlasmioIconButton(
                        onClick = { feedback(); happyTrigger += 1; onOpenAi() },
                        size = barStyle.surfaceHeight,
                        nativeNavigationFlex = true,
                        modifier = Modifier.semantics { contentDescription = "AI 助手" }
                    ) {
                        AiSparkleIcon(
                            color = navigationColors.content,
                            modifier = Modifier.size(38.dp),
                            gazeEnabled = true,
                            happyTrigger = happyTrigger
                        )
                    }
                }
                if (aiButtonSide == "left") {
                    aiBtn()
                    Spacer(Modifier.width(8.dp))
                }
                GlasmioIconProvider(resolver = resolver) {
                    GlasmioNavigationBar(
                        items = items,
                        selectedKey = route,
                        onSelected = { feedback(); onSelect(it) },
                        onReselect = { feedback(); onSelect(it) },
                        onExpand = { feedback(); onExpand() },
                        compactProgress = expanded,
                        compactSize = 44.dp,
                        style = barStyle,
                        modifier = Modifier.weight(1f)
                            .onGloballyPositioned { onBounds(it.boundsInRoot()) }
                    )
                }
                if (aiButtonSide != "left") {
                    Spacer(Modifier.width(8.dp))
                    aiBtn()
                }
            }
        }
    }
}

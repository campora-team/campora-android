package cn.campora.app.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal data class BottomDestination(val route:String,val label:String)
internal val destinations = listOf(
    BottomDestination("home","首页"),
    BottomDestination("schedule","日常"),
    BottomDestination("services","功能"),
    BottomDestination("my","我的")
)

private val ClassicBarHeight = 60.dp
private val ClassicActivePillColor = Color(0xFFE6F0ED)
private val ClassicActiveInk = Color(0xFF0E4F43)
private val ClassicMochiInk = Color(0xFF1C1C1E)
private val ClassicInactiveInk = Color(0xFF86868B)

@Composable
private fun Modifier.classicCeramicSurface(shape: Shape): Modifier =
    this.campusShadow(CampusElevation.Floating, corner = ClassicBarHeight / 2, strength = 1.05f)
        .clip(shape)
        .background(Color.White)
        .border(
            width = 0.6.dp,
            brush = Brush.verticalGradient(
                listOf(
                    Color.Black.copy(alpha = 0.045f),
                    Color.Black.copy(alpha = 0.085f)
                )
            ),
            shape = shape
        )

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun CampusBottomNav(
    route:String,
    style:CampusDesignTheme,
    aiButtonSide:String="right",
    onGlassBounds:(Rect)->Unit={},
    onOpenAi:()->Unit={},
    compact:Boolean=false,
    onExpand:()->Unit={},
    onSelect:(String)->Unit
) {
    if(style==CampusDesignTheme.LIQUID_GLASS) {
        CampusGlasmioBottomBar(route,aiButtonSide,onGlassBounds,onOpenAi,compact,onExpand,onSelect)
        return
    }
    val selected = route
    val bg = MaterialTheme.colorScheme.background
    val feedback = rememberCampusTapFeedback()
    Box(Modifier.fillMaxWidth()) {
        // Soft atmospheric fade beneath the floating ceramic pills without a hard opaque shelf.
        Box(
            Modifier.matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.55f to bg.copy(alpha = 0.58f),
                        1f to bg.copy(alpha = 0.90f)
                    )
                )
        )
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
            Row(
                Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                var aiHappyTrigger by remember { mutableIntStateOf(0) }
                val aiButton: @Composable () -> Unit = {
                    val aiInteraction = rememberCampusPressSource()
                    val aiPressed by aiInteraction.collectIsPressedAsState()
                    val aiScale by animateFloatAsState(
                        targetValue = if (aiPressed) 0.91f else 1f,
                        animationSpec = spring(dampingRatio = 0.68f, stiffness = 560f),
                        label = "classicAiScale"
                    )
                    val pressOverlay = if (aiPressed) Color.Black.copy(alpha = 0.035f) else Color.Transparent
                    Box(
                        Modifier.size(ClassicBarHeight)
                            .graphicsLayer {
                                scaleX = aiScale
                                scaleY = aiScale
                            }
                            .classicCeramicSurface(CircleShape)
                            .background(pressOverlay)
                            .clickable(
                                interactionSource = aiInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    feedback()
                                    aiHappyTrigger += 1
                                    onOpenAi()
                                }
                            )
                            .semantics { contentDescription = "AI 助手" },
                        contentAlignment = Alignment.Center
                    ) {
                        AiSparkleIcon(
                            color = ClassicMochiInk,
                            modifier = Modifier.size(38.dp),
                            gazeEnabled = true,
                            happyTrigger = aiHappyTrigger,
                            happy = aiPressed
                        )
                    }
                }
                if (aiButtonSide == "left") {
                    aiButton()
                }
                val pillShape = RoundedCornerShape(50)
                Box(
                    Modifier.weight(1f)
                        .height(ClassicBarHeight)
                        .classicCeramicSurface(pillShape)
                ) {
                    Row(
                        Modifier.fillMaxSize()
                            .padding(6.dp)
                            .selectableGroup(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        destinations.forEach { item ->
                            val active = selected == item.route
                            val tabWeight by animateFloatAsState(
                                targetValue = if (active) 1.72f else 1f,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
                                label = "classicTabWeight_${item.route}"
                            )
                            val interaction = rememberCampusPressSource()
                            val pressed by interaction.collectIsPressedAsState()
                            val pressScale by animateFloatAsState(
                                targetValue = if (pressed) 0.94f else 1f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 550f),
                                label = "classicTabPress_${item.route}"
                            )
                            val pillColor by animateColorAsState(
                                targetValue = if (active) ClassicActivePillColor else Color.Transparent,
                                animationSpec = tween(180),
                                label = "classicTabPill_${item.route}"
                            )
                            val pillBorderColor by animateColorAsState(
                                targetValue = if (active) Color(0xFF0E4F43).copy(alpha = 0.10f) else Color.Transparent,
                                animationSpec = tween(180),
                                label = "classicTabBorder_${item.route}"
                            )
                            val iconTint by animateColorAsState(
                                targetValue = if (active) ClassicActiveInk else ClassicInactiveInk,
                                animationSpec = tween(180),
                                label = "classicTabInk_${item.route}"
                            )
                            Box(
                                Modifier.weight(tabWeight)
                                    .fillMaxHeight()
                                    .selectable(
                                        selected = active,
                                        role = Role.Tab,
                                        interactionSource = interaction,
                                        indication = null,
                                        onClick = {
                                            feedback()
                                            onSelect(item.route)
                                        }
                                    )
                                    .semantics { contentDescription = item.label },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    Modifier.fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = pressScale
                                            scaleY = pressScale
                                        }
                                        .clip(pillShape)
                                        .background(pillColor)
                                        .border(0.5.dp, pillBorderColor, pillShape)
                                        .padding(horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BottomGlyph(
                                        route = item.route,
                                        selected = active,
                                        color = iconTint,
                                        cutout = ClassicActivePillColor,
                                        modifier = Modifier.size(24.dp),
                                        trueCutout = true
                                    )
                                    AnimatedVisibility(
                                        visible = active,
                                        enter = fadeIn(tween(170, delayMillis = 35)) +
                                            expandHorizontally(
                                                spring(dampingRatio = 0.80f, stiffness = 480f),
                                                expandFrom = Alignment.Start
                                            ),
                                        exit = fadeOut(tween(100)) +
                                            shrinkHorizontally(
                                                spring(dampingRatio = 0.86f, stiffness = 520f),
                                                shrinkTowards = Alignment.Start
                                            )
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = item.label,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                letterSpacing = (-0.1).sp,
                                                color = ClassicActiveInk,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (aiButtonSide != "left") {
                    aiButton()
                }
            }
        }
    }
}

@Composable internal fun BottomGlyph(route:String,selected:Boolean,color:Color,
    cutout:Color=MaterialTheme.colorScheme.surfaceVariant,modifier:Modifier=Modifier.size(26.dp),
    trueCutout:Boolean=false) {
    val useClear = trueCutout && selected && route == "schedule"
    Canvas(
        modifier.then(
            if (useClear) Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            else Modifier
        )
    ) {
        scale(size.width / 24f,size.height / 24f,pivot=Offset.Zero) {
            val stroke=Stroke(width=1.9f,cap=StrokeCap.Round,join=StrokeJoin.Round)
            when(route) {
                "home" -> {
                    val house=Path().apply {
                        moveTo(3f,10f); lineTo(11f,3.1f)
                        quadraticBezierTo(12f,2.3f,13f,3.1f)
                        lineTo(21f,10f); lineTo(21f,19f)
                        quadraticBezierTo(21f,21f,19f,21f)
                        lineTo(15f,21f); lineTo(15f,15f)
                        quadraticBezierTo(15f,14f,14f,14f)
                        lineTo(10f,14f); quadraticBezierTo(9f,14f,9f,15f)
                        lineTo(9f,21f); lineTo(5f,21f)
                        quadraticBezierTo(3f,21f,3f,19f); close()
                    }
                    if(selected) drawPath(house,color)
                    drawPath(house,color,style=stroke)
                }
                "schedule" -> {
                    val rect=Size(18f,17f)
                    val start=Offset(3f,4.5f)
                    if(selected) drawRoundRect(color,start,rect,CornerRadius(3f,3f))
                    drawRoundRect(color,start,rect,CornerRadius(3f,3f),style=stroke)
                    val ink=if(selected) cutout else color
                    val mode=if(useClear) BlendMode.Clear else BlendMode.SrcOver
                    val innerColor=if(useClear) Color.Black else ink
                    drawLine(color,Offset(8f,2.5f),Offset(8f,6.5f),2f,StrokeCap.Round)
                    drawLine(color,Offset(16f,2.5f),Offset(16f,6.5f),2f,StrokeCap.Round)
                    drawLine(innerColor,Offset(5f,9.5f),Offset(19f,9.5f),1.5f,StrokeCap.Round,blendMode=mode)
                    for(x in listOf(7.5f,12f,16.5f)) for(y in listOf(13f,17f))
                        drawRoundRect(innerColor,Offset(x-1.25f,y-1.1f),Size(2.5f,2.2f),CornerRadius(0.5f,0.5f),blendMode=mode)
                }
                "my" -> {
                    val head=Offset(12f,7.2f)
                    if(selected) drawCircle(color,3.8f,head)
                    drawCircle(color,3.8f,head,style=stroke)
                    val body=Path().apply {
                        moveTo(3.8f,20.2f);lineTo(3.8f,18.8f)
                        cubicTo(3.8f,12.7f,20.2f,12.7f,20.2f,18.8f)
                        lineTo(20.2f,20.2f);quadraticBezierTo(20.2f,21.2f,19.2f,21.2f)
                        lineTo(4.8f,21.2f);quadraticBezierTo(3.8f,21.2f,3.8f,20.2f);close()
                    }
                    if(selected) drawPath(body,color)
                    drawPath(body,color,style=stroke)
                }
                else -> {
                    for(x in listOf(6.8f,17.2f)) for(y in listOf(6.8f,17.2f))
                        if(selected) drawCircle(color,4.45f,Offset(x,y)) else drawCircle(color,3.5f,Offset(x,y),style=stroke)
                }
            }
        }
    }
}

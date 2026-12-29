package cn.campora.app.feature.account

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import cn.campora.app.motion.PageMotion

private fun AuthFlowStep.layerBucket(): AuthFlowStep =
    if (isGuideStep) AuthFlowStep.WELCOME else this

internal fun authStepForward(from: AuthFlowStep, to: AuthFlowStep): Boolean = when {
    from.isGuideStep && !to.isGuideStep -> true
    !from.isGuideStep && to.isGuideStep -> false
    from == AuthFlowStep.EMAIL -> true
    to == AuthFlowStep.EMAIL -> false
    from == AuthFlowStep.VERIFY_CODE && to == AuthFlowStep.SET_PASSWORD -> true
    from == AuthFlowStep.SET_PASSWORD && to == AuthFlowStep.VERIFY_CODE -> false
    from == AuthFlowStep.ENTER_PASSWORD && to == AuthFlowStep.VERIFY_CODE -> true
    from == AuthFlowStep.VERIFY_CODE && to == AuthFlowStep.ENTER_PASSWORD -> false
    else -> to.ordinal >= from.ordinal
}

@Composable
internal fun AuthStepMotionLayers(
    targetStep: AuthFlowStep,
    bg: Color,
    onWelcomeFormProgress: ((Float) -> Unit)? = null,
    content: @Composable (AuthFlowStep) -> Unit
) {
    val targetBucket = targetStep.layerBucket()
    var settledBucket by remember { mutableStateOf(targetBucket) }
    var activeLeg by remember { mutableStateOf<Pair<AuthFlowStep, AuthFlowStep>?>(null) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(targetBucket) {
        val currentLeg = activeLeg
        if (currentLeg != null && targetBucket == currentLeg.first) {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = PageMotion.scalar()
            )
            settledBucket = targetBucket
            activeLeg = null
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        val from = if (currentLeg != null) currentLeg.second else settledBucket
        if (from == targetBucket) {
            activeLeg = null
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        activeLeg = from to targetBucket
        progress.animateTo(
            targetValue = 1f,
            animationSpec = PageMotion.scalar()
        )
        settledBucket = targetBucket
        activeLeg = null
        progress.snapTo(1f)
    }

    val moving = activeLeg != null || settledBucket != targetBucket
    val from = activeLeg?.first ?: settledBucket
    val to = activeLeg?.second ?: targetBucket
    val p = if (activeLeg == null && settledBucket != targetBucket) 0f else progress.value.coerceIn(0f, 1f)
    val guideTransition = moving && (from == AuthFlowStep.WELCOME || to == AuthFlowStep.WELCOME)
    val forward = authStepForward(from, to)

    val liveWelcomeFormProgress = when {
        !moving -> if (settledBucket == AuthFlowStep.WELCOME) 0f else 1f
        from == AuthFlowStep.WELCOME -> p
        to == AuthFlowStep.WELCOME -> 1f - p
        else -> 1f
    }
    SideEffect { onWelcomeFormProgress?.invoke(liveWelcomeFormProgress) }

    val layers = remember(settledBucket, from, to, moving) {
        if (!moving || from == to) listOf(settledBucket) else listOf(from, to)
    }
    Box(Modifier.fillMaxSize().clipToBounds().background(bg)) {
        layers.forEach { bucket ->
            key(bucket) {
                val isTo = bucket == to
                val isGuide = bucket == AuthFlowStep.WELCOME
                val upper = if (guideTransition) !isGuide else if (forward) isTo else !isTo
                Box(
                    Modifier.fillMaxSize()
                        .zIndex(if (upper) 1f else 0f)
                        .graphicsLayer {
                            if (!moving || from == to) {
                                translationX = 0f
                                alpha = 1f
                            } else if (guideTransition) {
                                if (isGuide) {
                                    translationX = 0f
                                    alpha = if (forward) PageMotion.outgoingAlpha(p) else PageMotion.incomingAlpha(p)
                                } else {
                                    val otherOffset = if (forward) 1f - p else p
                                    translationX = size.width * PageMotion.distance * otherOffset
                                    alpha = if (forward) PageMotion.incomingAlpha(p) else PageMotion.outgoingAlpha(p)
                                }
                            } else {
                                val offsetFraction = if (upper) {
                                    if (forward) 1f - p else p
                                } else {
                                    if (forward) -p else p - 1f
                                }
                                translationX = size.width * PageMotion.distance * offsetFraction
                                alpha = if (isTo) PageMotion.incomingAlpha(p) else PageMotion.outgoingAlpha(p)
                            }
                        }
                        .background(bg)
                ) {
                    val renderStep = if (isGuide) {
                        if (targetStep.isGuideStep) targetStep else AuthFlowStep.ACCOUNT_CHOICE
                    } else {
                        bucket
                    }
                    content(renderStep)
                }
            }
        }
    }
}

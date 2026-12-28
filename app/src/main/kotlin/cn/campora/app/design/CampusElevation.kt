package cn.campora.app.design

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.exp

/** Semantic elevation, shared by all Campus surfaces. Distances are density-independent.
 *  Each lobe has an extent (2.5 sigma), y offset and peak alpha.
 *  Ring alpha is solved for source-over composition instead of naively summing opacity.
 */
internal enum class CampusElevation { Flat, Content, Floating, Menu, Modal }
internal data class ShadowLobe(val extent:Float,val y:Float,val alpha:Float)
internal object CampusShadows {
    const val opacityScale=.5f
    const val reachScale=1.5f
    private fun baselineLobes(level:CampusElevation):List<ShadowLobe> = when(level) {
        CampusElevation.Flat -> emptyList()
        CampusElevation.Content -> listOf(ShadowLobe(1.8f,.4f,.045f),ShadowLobe(3.5f,.6f,.035f),ShadowLobe(5f,1f,.025f))
        CampusElevation.Floating -> listOf(ShadowLobe(2.5f,.7f,.075f),ShadowLobe(6f,1f,.06f),ShadowLobe(8f,2f,.035f))
        CampusElevation.Menu -> listOf(ShadowLobe(3f,1f,.10f),ShadowLobe(8f,1.5f,.075f),ShadowLobe(11f,3f,.065f))
        CampusElevation.Modal -> listOf(ShadowLobe(4f,1.5f,.12f),ShadowLobe(13f,2f,.09f),ShadowLobe(19f,5f,.08f))
    }
    fun lobes(level:CampusElevation):List<ShadowLobe> = baselineLobes(level).map {
        ShadowLobe(it.extent*reachScale,it.y*reachScale,it.alpha*opacityScale)
    }

}
/** Draw before clip/background. No allocated full-screen bitmap or per-frame RenderEffect.
 *  Dark surfaces keep the same geometry but use lower black alpha; existing outlines
 *  and tonal surfaces supply depth on pure black.
 */
@Composable internal fun Modifier.campusShadow(
    level:CampusElevation,corner:Dp,strength:Float=1f
):Modifier {
    if(level==CampusElevation.Flat || strength<=0f) return this
    val dark=LocalCampusDark.current
    return drawWithCache {
        val r=corner.toPx().coerceAtMost(minOf(size.width,size.height)/2f)
        val lobes=CampusShadows.lobes(level).map { lobe ->
            val sigma=(lobe.extent/2.5f).dp.toPx().coerceAtLeast(0.5f)
            val alpha=(lobe.alpha*strength*(if(dark) .42f else 1f)).coerceIn(0f,1f)
            val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color=android.graphics.Color.argb((alpha*255f).toInt(),0,0,0)
                maskFilter=BlurMaskFilter(sigma*1.6f,BlurMaskFilter.Blur.NORMAL)
            }
            Triple(paint,lobe.y.dp.toPx(),sigma)
        }
        onDrawBehind {
            if(size.width<=0f || size.height<=0f) return@onDrawBehind
            drawIntoCanvas { canvas ->
                val native=canvas.nativeCanvas
                lobes.forEach { (paint,yOff,_) ->
                    native.drawRoundRect(0f,yOff,size.width,size.height+yOff,r,r,paint)
                }
            }
        }
    }
}

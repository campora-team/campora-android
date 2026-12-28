package cn.campora.app.design

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GlassBarTuningTest {
    @Test
    fun appearanceUsesGlasmioClearPresetWithoutAdaptiveColorScheme() {
        val appearance = glassBarAppearance()
        assertEquals(0f, appearance.resolvedGlassDiffusion, 1e-4f)
        assertFalse(appearance.adaptiveColorScheme)
        assertFalse("Dark glass patch should be removed", File("../gradle/glasmio-dark-glass.patch").exists())
    }

    @Test
    fun colorsUseNativeLightGlassContainerWithCamporaInk() {
        val light = glassBarColors()
        assertFalse(light.isDark)
        assertEquals(Color(0xFFF8F8FA).copy(alpha = 0.64f), light.container)
        assertEquals(CampusPalette.lightInk, light.content)
        assertEquals(CampusPalette.lightMuted, light.secondaryContent)
    }
}

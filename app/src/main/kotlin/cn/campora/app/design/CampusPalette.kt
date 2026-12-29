package cn.campora.app.design

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Campora's Editorial Campus light-only palette:
 * #F2F2F7 clean neutral cool-gray canvas + crisp #FFFFFF cards with 0.6dp hairline + #0E4F43 pine anchor. */
internal object CampusPalette {
    val lightBackground = Color(0xFFF2F2F7)
    val lightCard = Color.White
    val lightPanel = Color.White
    val lightControl = Color(0xFFE9E9EE)
    // Soft neutral pill highlight matching the cool-gray canvas
    val lightSelected = Color(0xFFEAEAF0)
    val lightInk = Color(0xFF1C1C1E)
    val lightMuted = Color(0xFF6E6E73)
    val lightInactiveGlyph = Color(0xFF86868B)
    val lightOutline = Color(0xFFE4E4EA)
    val lightOutlineStrong = Color(0xFFC8C8D0)
    val lightAccent = Color(0xFF0E4F43)
    val lightOnAccent = Color.White
    val lightAccentContainer = Color(0xFFE6F0ED)
    val lightOnAccentContainer = Color(0xFF0E4F43)

    fun background(dark: Boolean = false) = lightBackground
    fun card(dark: Boolean = false) = lightCard
    fun panel(dark: Boolean = false) = lightPanel
    fun popup(dark: Boolean = false) = lightCard
    fun control(dark: Boolean = false) = lightControl
    fun outline(dark: Boolean = false) = lightOutline
    fun outlineStrong(dark: Boolean = false) = lightOutlineStrong
    fun ink(dark: Boolean = false) = lightInk
    fun muted(dark: Boolean = false) = lightMuted
    fun accent(dark: Boolean = false) = lightAccent
    fun onAccent(dark: Boolean = false) = lightOnAccent
    fun accentContainer(dark: Boolean = false) = lightAccentContainer
    fun onAccentContainer(dark: Boolean = false) = lightOnAccentContainer

    // Shared semantic colors (consistent across all pages)
    val lightSuccess = Color(0xFF0E4F43)
    val lightWarning = Color(0xFFB7790A)
    val lightDanger = Color(0xFFC93428)

    // Brand colors reserved for app icon, Welcome screen, and brand showcases
    val brandLightBg = Color(0xFFF4F1E8)
    val brandLightPrimary = Color(0xFF0E4F43)
    val brandLightSecondary = Color(0xFF20765E) // WCAG AA on #F4F1E8

    fun success(dark: Boolean = false) = lightSuccess
    fun warning(dark: Boolean = false) = lightWarning
    fun danger(dark: Boolean = false) = lightDanger
    fun link(dark: Boolean = false) = glassNavigationAccent(false)
    fun disabled(dark: Boolean = false) = lightMuted.copy(alpha = .45f)
    fun pressed(dark: Boolean = false) = Color.Black.copy(alpha = .05f)
    fun selectedState(dark: Boolean = false) = lightSelected

    /** Crisp 0.6dp warm hairline on pure white cards against the #F5F4F0 paper canvas. */
    fun cardBorder(dark: Boolean = false): Color = Color(0xFF1C1C1E).copy(alpha = 0.055f)
    fun cardBorderBrush(dark: Boolean = false): Brush? = null
    /** Ultra-crisp inset row divider matching Campora design tokens. */
    fun divider(dark: Boolean = false): Color = Color(0xFF1C1C1E).copy(alpha = 0.07f)

    // Shared blue for links and actions. The glass tab lens uses the classic foreground.
    fun glassNavigationAccent(dark: Boolean = false): Color = Color(0xFF007AFF)

    fun tabInk(dark: Boolean = false, selected: Boolean, glass: Boolean, onSurface: Color): Color =
        if (glass) {
            if (selected) lightInk else lightInactiveGlyph
        } else onSurface

    fun selected(background: Color) = lightSelected
}

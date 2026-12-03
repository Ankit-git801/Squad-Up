package app.squadup.mobile.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val NeoYellow = Color(0xFFFFE600)
val NeoYellowLight = Color(0xFFFFF59D)
val NeoPurple = Color(0xFFA855F7)
val NeoPurpleLight = Color(0xFFE9D5FF)
val NeoCyan = Color(0xFF06B6D4)
val NeoCyanLight = Color(0xFFCFFAFE)
val NeoPink = Color(0xFFEC4899)
val NeoPinkLight = Color(0xFFFCE7F3)
val NeoGreen = Color(0xFF22C55E)
val NeoGreenLight = Color(0xFFDCFCE7)
val NeoOrange = Color(0xFFF97316)
val NeoRed = Color(0xFFEF4444)
val NeoRedLight = Color(0xFFFEE2E2)

val NeoBackground = Color(0xFFFAF8F5)
val NeoCardBackground = Color(0xFFFFFFFF)
val NeoInkBlack = Color(0xFF121212)
val NeoGray = Color(0xFFE2E8F0)
val NeoMuted = Color(0xFF52525B)
val NeoDarkBackground = Color(0xFF18181B)
val NeoDarkSurface = Color(0xFF27272A)
val NeoDarkSurfaceHigh = Color(0xFF3F3F46)
val NeoDarkInk = Color(0xFFF4F4F5)
val NeoDarkMuted = Color(0xFFA1A1AA)

/**
 * Neobrutalist tokens that change with the theme. Borders and hard shadows stay high-contrast in dark mode
 * (light outlines on dark surfaces), so the style keeps its punch instead of vanishing into the background.
 */
@Immutable
data class NeoColors(
    val border: Color,
    val shadow: Color,
    val ink: Color,
    val muted: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val background: Color,
    val isDark: Boolean,
)

val LightNeoColors = NeoColors(
    border = NeoInkBlack,
    shadow = NeoInkBlack,
    ink = NeoInkBlack,
    muted = NeoMuted,
    surface = NeoCardBackground,
    surfaceAlt = Color(0xFFF4F1EC),
    background = NeoBackground,
    isDark = false,
)

val DarkNeoColors = NeoColors(
    border = Color(0xFFE4E4E7),
    shadow = Color(0xFF000000),
    ink = NeoDarkInk,
    muted = NeoDarkMuted,
    surface = NeoDarkSurface,
    surfaceAlt = NeoDarkSurfaceHigh,
    background = NeoDarkBackground,
    isDark = true,
)

val LocalNeoColors = staticCompositionLocalOf { LightNeoColors }

/** Accent fill + its matching ink for domain tags, avatars and stat tiles. */
fun accentFor(key: String): Color {
    val palette = listOf(NeoYellow, NeoPurpleLight, NeoCyanLight, NeoPinkLight, NeoGreenLight, NeoYellowLight)
    return palette[(key.hashCode() and Int.MAX_VALUE) % palette.size]
}

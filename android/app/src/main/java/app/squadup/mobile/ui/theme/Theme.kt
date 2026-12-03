package app.squadup.mobile.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = NeoYellow,
    onPrimary = NeoInkBlack,
    primaryContainer = NeoYellow,
    onPrimaryContainer = NeoInkBlack,
    secondary = NeoPurple,
    onSecondary = NeoDarkInk,
    tertiary = NeoCyan,
    background = NeoDarkBackground,
    onBackground = NeoDarkInk,
    surface = NeoDarkSurface,
    onSurface = NeoDarkInk,
    surfaceVariant = NeoDarkSurfaceHigh,
    onSurfaceVariant = NeoDarkMuted,
    error = NeoRed,
    errorContainer = androidx.compose.ui.graphics.Color(0xFF7F1D1D),
    onErrorContainer = NeoRedLight,
    outline = DarkNeoColors.border,
)

private val LightColorScheme = lightColorScheme(
    primary = NeoYellow,
    onPrimary = NeoInkBlack,
    primaryContainer = NeoYellow,
    onPrimaryContainer = NeoInkBlack,
    secondary = NeoPurple,
    onSecondary = NeoInkBlack,
    tertiary = NeoCyan,
    background = NeoBackground,
    onBackground = NeoInkBlack,
    surface = NeoCardBackground,
    onSurface = NeoInkBlack,
    surfaceVariant = LightNeoColors.surfaceAlt,
    onSurfaceVariant = NeoMuted,
    error = androidx.compose.ui.graphics.Color(0xFFB91C1C),
    errorContainer = NeoRedLight,
    onErrorContainer = androidx.compose.ui.graphics.Color(0xFF7F1D1D),
    outline = NeoInkBlack,
)

@Composable
fun SquadUpTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            // The top bar is always yellow, so status-bar icons stay dark in both themes.
            controller.isAppearanceLightStatusBars = true
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalNeoColors provides if (darkTheme) DarkNeoColors else LightNeoColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = Typography,
            content = content
        )
    }
}

object Neo {
    val colors: NeoColors
        @Composable @ReadOnlyComposable get() = LocalNeoColors.current
}

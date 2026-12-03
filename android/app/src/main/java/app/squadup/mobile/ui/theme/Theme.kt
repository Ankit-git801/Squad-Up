package app.squadup.mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = NeoYellow,
    secondary = NeoPurple,
    tertiary = NeoCyan,
    background = NeoDarkBackground,
    surface = NeoDarkSurface,
    onPrimary = NeoInkBlack,
    onSecondary = NeoDarkInk,
    onBackground = NeoDarkInk,
    onSurface = NeoDarkInk
)

private val LightColorScheme = lightColorScheme(
    primary = NeoYellow,
    secondary = NeoPurple,
    tertiary = NeoCyan,
    background = NeoBackground,
    surface = NeoCardBackground,
    onPrimary = NeoInkBlack,
    onSecondary = NeoInkBlack,
    onBackground = NeoInkBlack,
    onSurface = NeoInkBlack
)

@Composable
fun SquadUpTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

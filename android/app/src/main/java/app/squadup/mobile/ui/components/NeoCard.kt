package app.squadup.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.squadup.mobile.ui.theme.Neo
import app.squadup.mobile.ui.theme.NeoInkBlack

/**
 * Card with a hard offset shadow. Pass a coloured [backgroundColor] for accent tiles; content on coloured
 * tiles is drawn in dark ink automatically so it stays legible in dark mode.
 */
@Composable
fun NeoCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color? = null,
    shadowOffset: Dp = 4.dp,
    cornerRadius: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val fill = backgroundColor ?: Neo.colors.surface
    val ink = if (backgroundColor == null) Neo.colors.ink else NeoInkBlack

    // propagateMinConstraints: a card given a width (e.g. weight(1f)) fills it instead of hugging its content.
    Box(modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset), propagateMinConstraints = true) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .background(Neo.colors.shadow, shape)
        )
        Box(
            modifier = Modifier
                .background(fill, shape)
                .border(2.5.dp, Neo.colors.border, shape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(contentPadding),
        ) {
            CompositionLocalProvider(LocalContentColor provides ink) {
                content()
            }
        }
    }
}

package app.squadup.mobile.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.squadup.mobile.ui.theme.Neo
import app.squadup.mobile.ui.theme.NeoInkBlack
import app.squadup.mobile.ui.theme.NeoYellow

/**
 * Neobrutalist button: a hard offset shadow that the surface "presses into" on touch.
 * Coloured fills always use dark ink so text stays readable in both themes.
 */
@Composable
fun NeoButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = NeoYellow,
    contentColor: Color = NeoInkBlack,
    enabled: Boolean = true,
    loading: Boolean = false,
    shadowOffset: Dp = 4.dp,
    cornerRadius: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 13.dp),
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val active = enabled && !loading
    val offset by animateDpAsState(if (pressed && active) 0.dp else shadowOffset, tween(80), label = "press")

    // Disabled: a neutral fill + muted label instead of fading the accent (which goes muddy on dark backgrounds).
    val fill = if (enabled) backgroundColor else Neo.colors.surfaceAlt
    val labelColor = if (enabled) contentColor else Neo.colors.muted
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .background(Neo.colors.shadow.copy(alpha = if (enabled) 1f else 0.35f), shape)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset - offset, y = shadowOffset - offset)
                .background(fill, shape)
                .border(2.5.dp, Neo.colors.border, shape)
        )
        Box(
            modifier = Modifier
                .offset(x = shadowOffset - offset, y = shadowOffset - offset)
                .defaultMinSize(minHeight = 48.dp)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = active,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(LocalContentColor provides labelColor) {
                ProvideTextStyle(MaterialTheme.typography.labelLarge.copy(color = labelColor)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        if (loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.5.dp,
                                color = labelColor,
                            )
                        }
                        content()
                    }
                }
            }
        }
    }
}

/** Convenience overload for the common "icon + label" button. */
@Composable
fun NeoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    backgroundColor: Color = NeoYellow,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    NeoButton(
        onClick = onClick,
        modifier = modifier,
        backgroundColor = backgroundColor,
        enabled = enabled,
        loading = loading,
    ) {
        if (icon != null && !loading) Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(text.uppercase())
    }
}

/** Flat, outlined secondary action (no shadow) for less important actions. */
@Composable
fun NeoOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.5f)
            .defaultMinSize(minHeight = 44.dp)
            .border(2.dp, Neo.colors.border, shape)
            .background(Neo.colors.surface, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = Neo.colors.ink, modifier = Modifier.size(18.dp))
        Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = Neo.colors.ink)
    }
}

package app.squadup.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.squadup.mobile.ui.theme.Neo
import app.squadup.mobile.ui.theme.NeoInkBlack
import app.squadup.mobile.ui.theme.NeoYellow
import app.squadup.mobile.ui.theme.accentFor

/** Selectable pill used for filters, skills and interests. */
@Composable
fun NeoChip(
    text: String,
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    selectedColor: Color = NeoYellow,
    leading: ImageVector? = null,
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (selected) selectedColor else Neo.colors.surface, shape)
            .border(2.dp, Neo.colors.border, shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Checkbox, onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val ink = if (selected) NeoInkBlack else Neo.colors.ink
        if (selected && leading == null && onClick != null) {
            Icon(Icons.Default.Check, contentDescription = null, tint = ink, modifier = Modifier.size(14.dp))
        }
        if (leading != null) Icon(leading, contentDescription = null, tint = ink, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = ink, maxLines = 1)
    }
}

/** Small status label, e.g. OPEN / FULL / JOINED. */
@Composable
fun NeoBadge(text: String, color: Color, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(6.dp)
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = NeoInkBlack,
        modifier = modifier
            .background(color, shape)
            .border(1.5.dp, Neo.colors.border, shape)
            .padding(horizontal = 6.dp, vertical = 3.dp),
    )
}

/** Initials avatar with a stable accent colour per person. */
@Composable
fun Avatar(name: String, modifier: Modifier = Modifier, size: Dp = 36.dp) {
    val initials = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.first().uppercase() }.ifEmpty { "?" }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(accentFor(name), CircleShape)
            .border(2.dp, Neo.colors.border, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initials,
            color = NeoInkBlack,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = (size.value * 0.36f).sp),
        )
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = Neo.colors.ink,
            modifier = Modifier.weight(1f),
        )
        action?.invoke()
    }
}

/** Horizontal meter for scores and team capacity. */
@Composable
fun NeoMeter(fraction: Float, modifier: Modifier = Modifier, color: Color = NeoYellow, height: Dp = 10.dp) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(Neo.colors.surfaceAlt, shape)
            .border(1.5.dp, Neo.colors.border, shape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(height)
                .background(color, shape),
        )
    }
}

@Composable
fun LoadingState(modifier: Modifier = Modifier, label: String? = null) {
    Column(
        modifier = modifier.fillMaxWidth().padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = Neo.colors.ink, strokeWidth = 3.dp)
        if (label != null) {
            Spacer(Modifier.height(12.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Neo.colors.muted)
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    NeoCard(modifier = modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(56.dp)
                    .background(NeoYellow, RoundedCornerShape(14.dp))
                    .border(2.dp, Neo.colors.border, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, contentDescription = null, tint = NeoInkBlack, modifier = Modifier.size(28.dp)) }
            Spacer(Modifier.height(14.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = Neo.colors.muted, textAlign = TextAlign.Center)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(18.dp))
                NeoButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    EmptyState(
        icon = Icons.Default.CloudOff,
        title = "Couldn't load this",
        message = message,
        actionLabel = "Try again",
        onAction = onRetry,
        modifier = modifier,
    )
}

/** Thin banner for non-blocking problems (offline cache, stale data). */
@Composable
fun InfoBanner(text: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(app.squadup.mobile.ui.theme.NeoOrange.copy(alpha = 0.18f), shape)
            .border(2.dp, Neo.colors.border, shape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.CloudOff, contentDescription = null, tint = Neo.colors.ink, modifier = Modifier.size(18.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = Neo.colors.ink,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (onRetry != null) {
            Icon(
                Icons.Default.Refresh,
                contentDescription = "Retry",
                tint = Neo.colors.ink,
                modifier = Modifier.size(20.dp).clickable(onClick = onRetry),
            )
        }
    }
}

@Composable
fun ScreenTitle(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = Neo.colors.ink)
        if (subtitle != null) {
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Neo.colors.muted)
        }
    }
}

@Composable
fun CenterBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

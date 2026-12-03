package app.squadup.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.squadup.mobile.ui.theme.NeoInkBlack
import app.squadup.mobile.ui.theme.NeoPink
import app.squadup.mobile.ui.theme.NeoYellow

@Composable
fun NeoTopBar(
    title: String,
    unreadCount: Int = 0,
    onNavigateDashboard: () -> Unit,
    onNavigateSquadSpace: () -> Unit,
    onNavigateAi: () -> Unit,
    onNavigateInbox: () -> Unit,
    onNavigateProfile: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(NeoYellow)
            .border(2.5.dp, NeoInkBlack)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Black,
                color = NeoInkBlack,
                fontSize = 18.sp
            )
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onNavigateDashboard) {
                Icon(Icons.Default.Dashboard, contentDescription = "Dashboard", tint = NeoInkBlack)
            }
            IconButton(onClick = onNavigateSquadSpace) {
                Icon(Icons.Default.Forum, contentDescription = "SquadSpace", tint = NeoInkBlack)
            }
            IconButton(onClick = onNavigateAi) {
                Icon(Icons.Default.AutoAwesome, contentDescription = "AI Concierge", tint = NeoInkBlack)
            }
            Box {
                IconButton(onClick = onNavigateInbox) {
                    Icon(Icons.Default.Notifications, contentDescription = "Inbox", tint = NeoInkBlack)
                }
                if (unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(NeoPink)
                            .align(Alignment.TopEnd),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
            IconButton(onClick = onNavigateProfile) {
                Icon(Icons.Default.Person, contentDescription = "Profile", tint = NeoInkBlack)
            }
        }
    }
}

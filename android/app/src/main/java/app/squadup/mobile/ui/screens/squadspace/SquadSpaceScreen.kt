package app.squadup.mobile.ui.screens.squadspace

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoTextField
import app.squadup.mobile.ui.theme.NeoDarkBackground
import app.squadup.mobile.ui.theme.NeoDarkInk
import app.squadup.mobile.ui.theme.NeoDarkSurface
import app.squadup.mobile.ui.theme.NeoInkBlack
import app.squadup.mobile.ui.theme.NeoPurple
import app.squadup.mobile.ui.theme.NeoYellow
import kotlinx.coroutines.launch

@Composable
fun SquadSpaceScreen(
    viewModel: SquadSpaceViewModel
) {
    val workspaces by viewModel.workspaces.collectAsState()
    val currentWorkspace by viewModel.currentWorkspace.collectAsState()
    val currentChannel by viewModel.currentChannel.collectAsState()
    val messages by viewModel.messages.collectAsState()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var messageText by remember { mutableStateOf("") }
    var newChannelName by remember { mutableStateOf("") }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = NeoDarkBackground,
                drawerContentColor = NeoDarkInk,
                modifier = Modifier.width(300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(16.dp)
                ) {
                    Text("WORKSPACES", color = NeoYellow, fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.height(12.dp))

                    workspaces.forEach { ws ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (ws.id == currentWorkspace?.id) NeoPurple else NeoDarkSurface)
                                .clickable {
                                    viewModel.selectWorkspace(ws.id)
                                    scope.launch { drawerState.close() }
                                }
                                .padding(12.dp)
                        ) {
                            Text(ws.name, color = NeoDarkInk, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    Text("CHANNELS", color = NeoYellow, fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.height(12.dp))

                    currentWorkspace?.channels?.forEach { ch ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (ch.id == currentChannel?.id) NeoDarkSurface else NeoDarkBackground)
                                .clickable {
                                    viewModel.selectChannel(ch.id)
                                    scope.launch { drawerState.close() }
                                }
                                .padding(10.dp)
                        ) {
                            Text("# ${ch.name}", color = NeoDarkInk)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    Text("CREATE CHANNEL", color = NeoYellow, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    NeoTextField(
                        value = newChannelName,
                        onValueChange = { newChannelName = it },
                        placeholder = "channel-name"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    NeoButton(
                        onClick = {
                            if (newChannelName.isNotBlank() && currentWorkspace != null) {
                                viewModel.createChannel(currentWorkspace!!.id, newChannelName, "")
                                newChannelName = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add")
                        Text(" ADD")
                    }
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NeoDarkBackground)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NeoDarkSurface)
                    .border(1.dp, NeoInkBlack)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                    Icon(Icons.Default.Menu, contentDescription = "Drawer", tint = NeoDarkInk)
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column {
                    Text(
                        text = "# ${currentChannel?.name ?: "general"}",
                        color = NeoDarkInk,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = currentWorkspace?.name ?: "Workspace",
                        color = NeoYellow,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                reverseLayout = true
            ) {
                items(messages.reversed()) { msg ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(NeoDarkSurface)
                            .padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(NeoYellow),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (msg.sender?.name?.take(1) ?: "U"),
                                    fontWeight = FontWeight.Bold,
                                    color = NeoInkBlack
                                )
                            }

                            Text(
                                text = msg.sender?.name ?: "User",
                                color = NeoYellow,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = msg.body, color = NeoDarkInk)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NeoDarkSurface)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeoTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    placeholder = "Message #${currentChannel?.name ?: "general"}...",
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = {
                        if (messageText.isNotBlank() && currentChannel != null) {
                            viewModel.sendMessage(currentChannel!!.id, messageText)
                            messageText = ""
                        }
                    }
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Send", tint = NeoYellow)
                }
            }
        }
    }
}

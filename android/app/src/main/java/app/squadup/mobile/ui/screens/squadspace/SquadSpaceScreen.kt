package app.squadup.mobile.ui.screens.squadspace

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.squadup.mobile.data.models.ChannelMessageDto
import app.squadup.mobile.data.realtime.StompClient
import app.squadup.mobile.ui.components.Avatar
import app.squadup.mobile.ui.components.EmptyState
import app.squadup.mobile.ui.components.ErrorState
import app.squadup.mobile.ui.components.LoadingState
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoTextField
import app.squadup.mobile.ui.shell.AppTopBar
import app.squadup.mobile.ui.theme.Neo
import app.squadup.mobile.ui.theme.NeoGreen
import app.squadup.mobile.ui.theme.NeoInkBlack
import app.squadup.mobile.ui.theme.NeoOrange
import app.squadup.mobile.ui.theme.NeoPink
import app.squadup.mobile.ui.theme.NeoYellow
import app.squadup.mobile.ui.theme.NeoYellowLight
import app.squadup.mobile.ui.util.clockTime
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val QUICK_REACTIONS = listOf("👍", "🔥", "😂", "🎉", "👀", "❤️")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SquadSpaceScreen(
    onBrowseProjects: () -> Unit,
    viewModel: SquadSpaceViewModel = hiltViewModel(),
) {
    val s by viewModel.state.collectAsStateWithLifecycle()
    val conn by viewModel.connection.collectAsStateWithLifecycle()
    var switcherOpen by remember { mutableStateOf(false) }
    var newChannel by remember { mutableStateOf(false) }
    var actionsFor by remember { mutableStateOf<ChannelMessageDto?>(null) }

    Column(Modifier.fillMaxSize()) {
        AppTopBar(
            title = s.workspace?.name ?: "SquadSpace",
            subtitle = s.channel?.let {
                "#${it.name} · " + when (conn) {
                    StompClient.State.CONNECTED -> "live"
                    StompClient.State.CONNECTING -> "connecting…"
                    StompClient.State.DISCONNECTED -> "offline"
                }
            },
            actions = {
                if (s.workspaces.size > 1) {
                    Box {
                        IconButton(onClick = { switcherOpen = true }) {
                            Icon(Icons.Default.SwapHoriz, "Switch squad", tint = NeoInkBlack)
                        }
                        DropdownMenu(switcherOpen, { switcherOpen = false }) {
                            s.workspaces.forEach { ws ->
                                DropdownMenuItem(
                                    text = { Text(ws.name, fontWeight = if (ws.id == s.workspace?.id) androidx.compose.ui.text.font.FontWeight.Bold else null) },
                                    onClick = { switcherOpen = false; viewModel.openWorkspace(ws.id) },
                                )
                            }
                        }
                    }
                }
                if (s.channel != null) {
                    val dot = when (conn) {
                        StompClient.State.CONNECTED -> NeoGreen
                        StompClient.State.CONNECTING -> NeoOrange
                        StompClient.State.DISCONNECTED -> NeoPink
                    }
                    Box(Modifier.padding(end = 14.dp).size(10.dp).background(dot, CircleShape).border(1.5.dp, NeoInkBlack, CircleShape))
                }
            },
        )

        when {
            s.loading && s.workspace == null -> LoadingState(label = "Opening SquadSpace…")
            s.error != null && s.workspace == null -> Column(Modifier.padding(16.dp)) { ErrorState(s.error!!, { viewModel.load() }) }
            s.workspaces.isEmpty() -> Column(Modifier.padding(16.dp)) {
                EmptyState(
                    icon = Icons.Default.Forum,
                    title = "No squad chats yet",
                    message = "Every squad gets its own chat with channels. Join or start a project to unlock one.",
                    actionLabel = "Explore projects",
                    onAction = onBrowseProjects,
                )
            }
            else -> {
                ChannelStrip(s, onSelect = viewModel::openChannel, onNew = { newChannel = true })
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    MessageList(s, onLoadOlder = viewModel::loadOlder, onLongPress = { actionsFor = it }, onReact = viewModel::react)
                }
                Composer(s, viewModel::onDraftChange, viewModel::send, viewModel::cancelEdit)
            }
        }
    }

    actionsFor?.let { m ->
        val clipboard = LocalClipboardManager.current
        ModalBottomSheet(onDismissRequest = { actionsFor = null }, containerColor = Neo.colors.surface) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    QUICK_REACTIONS.forEach { e ->
                        Text(
                            e,
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.clip(CircleShape).clickable { viewModel.react(m, e); actionsFor = null }.padding(8.dp),
                        )
                    }
                }
                SheetAction("Copy text") { clipboard.setText(AnnotatedString(m.body)); actionsFor = null }
                if (m.senderId == s.myId) {
                    SheetAction("Edit message") { viewModel.startEdit(m); actionsFor = null }
                    SheetAction("Delete message", danger = true) { viewModel.delete(m); actionsFor = null }
                }
            }
        }
    }

    if (newChannel) NewChannelDialog(onDismiss = { newChannel = false }, onCreate = viewModel::createChannel)
}

@Composable
private fun SheetAction(label: String, danger: Boolean = false, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.titleMedium,
        color = if (danger) MaterialTheme.colorScheme.error else Neo.colors.ink,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
    )
}

@Composable
private fun ChannelStrip(s: SquadSpaceState, onSelect: (String) -> Unit, onNew: () -> Unit) {
    val channels = s.workspace?.channels.orEmpty()
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().background(Neo.colors.surfaceAlt),
    ) {
        items(channels, key = { it.id }) { c ->
            val selected = c.id == s.channelId
            val shape = RoundedCornerShape(50)
            Row(
                Modifier
                    .clip(shape)
                    .background(if (selected) NeoYellow else Neo.colors.surface, shape)
                    .border(2.dp, Neo.colors.border, shape)
                    .clickable { onSelect(c.id) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("#${c.name}", style = MaterialTheme.typography.labelMedium, color = if (selected) NeoInkBlack else Neo.colors.ink)
                if (c.unreadCount > 0 && !selected) {
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.background(NeoPink, CircleShape).padding(horizontal = 6.dp, vertical = 1.dp)) {
                        Text(if (c.unreadCount > 99) "99+" else "${c.unreadCount}", style = MaterialTheme.typography.labelSmall, color = NeoInkBlack)
                    }
                }
            }
        }
        item {
            Box(
                Modifier.clip(CircleShape).border(2.dp, Neo.colors.border, CircleShape).clickable(onClick = onNew).padding(5.dp),
            ) { Icon(Icons.Default.Add, "New channel", tint = Neo.colors.ink, modifier = Modifier.size(18.dp)) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun MessageList(
    s: SquadSpaceState,
    onLoadOlder: () -> Unit,
    onLongPress: (ChannelMessageDto) -> Unit,
    onReact: (ChannelMessageDto, String) -> Unit,
) {
    val listState = rememberLazyListState()
    // New message at the bottom: keep the view pinned there if the user was already at the bottom.
    LaunchedEffect(s.messages.firstOrNull()?.id) {
        if (listState.firstVisibleItemIndex <= 1) listState.animateScrollToItem(0)
    }
    val nearTop by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= listState.layoutInfo.totalItemsCount - 5
        }
    }
    LaunchedEffect(nearTop, s.messages.size) { if (nearTop && s.messages.isNotEmpty()) onLoadOlder() }

    when {
        s.loadingMessages -> LoadingState()
        s.messages.isEmpty() -> Column(
            Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("👋", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(8.dp))
            Text("Say hi to your squad", style = MaterialTheme.typography.titleLarge)
            Text(
                "This is the start of #${s.channel?.name.orEmpty()}.",
                style = MaterialTheme.typography.bodyMedium,
                color = Neo.colors.muted,
            )
        }
        else -> LazyColumn(
            state = listState,
            reverseLayout = true,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(s.messages, key = { _, m -> m.id }) { i, m ->
                // List is newest-first; "previous" in reading order is i + 1.
                val prev = s.messages.getOrNull(i + 1)
                val grouped = prev != null && prev.senderId == m.senderId && sameDay(prev.createdAt, m.createdAt) &&
                    minutesBetween(prev.createdAt, m.createdAt) < 5
                Column {
                    if (prev == null || !sameDay(prev.createdAt, m.createdAt)) DayDivider(m.createdAt)
                    MessageBubble(
                        m = m,
                        mine = m.senderId == s.myId,
                        showHeader = !grouped,
                        myId = s.myId,
                        onLongPress = { onLongPress(m) },
                        onReact = { e -> onReact(m, e) },
                    )
                }
            }
            if (s.loadingOlder) item { LoadingState() }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun MessageBubble(
    m: ChannelMessageDto,
    mine: Boolean,
    showHeader: Boolean,
    myId: String,
    onLongPress: () -> Unit,
    onReact: (String) -> Unit,
) {
    val name = m.sender?.name ?: "Member"
    Row(
        Modifier.fillMaxWidth().padding(top = if (showHeader) 8.dp else 0.dp),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!mine) {
            if (showHeader) Avatar(name, size = 32.dp) else Spacer(Modifier.width(32.dp))
            Spacer(Modifier.width(8.dp))
        }
        Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start, modifier = Modifier.widthIn(max = 290.dp)) {
            if (showHeader) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!mine) {
                        Text(name, style = MaterialTheme.typography.titleSmall, color = Neo.colors.ink)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(clockTime(m.createdAt), style = MaterialTheme.typography.labelSmall, color = Neo.colors.muted)
                }
                Spacer(Modifier.height(3.dp))
            }
            val shape = RoundedCornerShape(
                topStart = if (!mine && showHeader) 4.dp else 14.dp,
                topEnd = if (mine && showHeader) 4.dp else 14.dp,
                bottomStart = 14.dp, bottomEnd = 14.dp,
            )
            Column(
                Modifier
                    .clip(shape)
                    .background(if (mine) NeoYellow else Neo.colors.surface, shape)
                    .border(2.dp, Neo.colors.border, shape)
                    .combinedClickable(onClick = {}, onLongClick = onLongPress)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(m.body, style = MaterialTheme.typography.bodyLarge, color = if (mine) NeoInkBlack else Neo.colors.ink)
                if (m.editedAt != null) {
                    Text("edited", style = MaterialTheme.typography.labelSmall, color = if (mine) NeoInkBlack.copy(alpha = 0.6f) else Neo.colors.muted)
                }
            }
            val reactions = m.reactions.filterValues { it.isNotEmpty() }
            if (reactions.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    reactions.forEach { (emoji, users) ->
                        val reacted = myId in users
                        val pill = RoundedCornerShape(50)
                        Row(
                            Modifier
                                .clip(pill)
                                .background(if (reacted) NeoYellowLight else Neo.colors.surfaceAlt, pill)
                                .border(1.5.dp, Neo.colors.border, pill)
                                .clickable { onReact(emoji) }
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(emoji, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.width(3.dp))
                            Text("${users.size}", style = MaterialTheme.typography.labelSmall, color = if (reacted) NeoInkBlack else Neo.colors.ink)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayDivider(iso: String) {
    val label = runCatching {
        val d = Instant.parse(iso).atZone(ZoneId.systemDefault()).toLocalDate()
        when (d) {
            LocalDate.now() -> "Today"
            LocalDate.now().minusDays(1) -> "Yesterday"
            else -> DateTimeFormatter.ofPattern("EEE, d MMM").format(d)
        }
    }.getOrDefault("")
    Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = Neo.colors.muted,
            modifier = Modifier
                .background(Neo.colors.surfaceAlt, RoundedCornerShape(50))
                .border(1.5.dp, Neo.colors.border, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun Composer(
    s: SquadSpaceState,
    onChange: (String) -> Unit,
    onSend: () -> Unit,
    onCancelEdit: () -> Unit,
) {
    val border = Neo.colors.border
    Column(
        Modifier
            .fillMaxWidth()
            .background(Neo.colors.surface)
            .border(width = 0.dp, color = border)
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        s.editing?.let {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
                Icon(Icons.Default.Edit, null, tint = Neo.colors.muted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Editing message", style = MaterialTheme.typography.labelMedium, color = Neo.colors.muted, modifier = Modifier.weight(1f))
                Icon(Icons.Default.Close, "Cancel edit", tint = Neo.colors.muted, modifier = Modifier.size(20.dp).clickable(onClick = onCancelEdit))
            }
        }
        s.sendError?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 6.dp))
        }
        // Starting an edit puts the cursor straight into the message box.
        val focus = remember { FocusRequester() }
        LaunchedEffect(s.editing?.id) { if (s.editing != null) focus.requestFocus() }
        Row(verticalAlignment = Alignment.Bottom) {
            NeoTextField(
                value = s.draft,
                onValueChange = onChange,
                placeholder = "Message #${s.channel?.name.orEmpty()}",
                singleLine = false,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.weight(1f).focusRequester(focus),
            )
            Spacer(Modifier.width(8.dp))
            NeoButton(
                onClick = onSend,
                enabled = s.draft.isNotBlank() && s.channelId != null,
                loading = s.sending,
                contentPadding = PaddingValues(14.dp),
                shadowOffset = 3.dp,
            ) {
                if (!s.sending) Icon(Icons.AutoMirrored.Filled.Send, contentDescription = if (s.editing != null) "Save edit" else "Send")
            }
        }
    }
}

@Composable
private fun NewChannelDialog(onDismiss: () -> Unit, onCreate: (String, (String?) -> Unit) -> Unit) {
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Neo.colors.surface,
        title = { Text("New channel") },
        text = {
            NeoTextField(
                value = name,
                onValueChange = { name = it.take(32); error = null },
                placeholder = "e.g. design",
                leadingIcon = null,
                error = error,
                helper = "Lowercase, no spaces — we'll fix it up for you",
            )
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && !busy,
                onClick = {
                    busy = true
                    onCreate(name) { err -> busy = false; if (err == null) onDismiss() else error = err }
                },
            ) { Text("Create", color = Neo.colors.ink) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Neo.colors.muted) } },
    )
}

private fun sameDay(a: String, b: String): Boolean = runCatching {
    val z = ZoneId.systemDefault()
    Instant.parse(a).atZone(z).toLocalDate() == Instant.parse(b).atZone(z).toLocalDate()
}.getOrDefault(false)

private fun minutesBetween(a: String, b: String): Long = runCatching {
    kotlin.math.abs(java.time.Duration.between(Instant.parse(a), Instant.parse(b)).toMinutes())
}.getOrDefault(Long.MAX_VALUE)

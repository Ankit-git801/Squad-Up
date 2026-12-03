package app.squadup.mobile.ui.screens.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.squadup.mobile.data.models.ProjectDto
import app.squadup.mobile.ui.components.EmptyState
import app.squadup.mobile.ui.components.ErrorState
import app.squadup.mobile.ui.components.InfoBanner
import app.squadup.mobile.ui.components.LoadingState
import app.squadup.mobile.ui.components.NeoBadge
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.NeoChip
import app.squadup.mobile.ui.components.NeoMeter
import app.squadup.mobile.ui.components.NeoTextField
import app.squadup.mobile.ui.theme.Neo
import app.squadup.mobile.ui.theme.NeoCyan
import app.squadup.mobile.ui.theme.NeoGreen
import app.squadup.mobile.ui.theme.NeoGreenLight
import app.squadup.mobile.ui.theme.NeoGray
import app.squadup.mobile.ui.theme.NeoOrange
import app.squadup.mobile.ui.theme.NeoYellow
import app.squadup.mobile.ui.theme.accentFor
import app.squadup.mobile.ui.util.DOMAINS
import app.squadup.mobile.ui.util.prettyDomain
import app.squadup.mobile.ui.util.relativeTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsFeedScreen(
    onProjectClick: (String) -> Unit,
    onNewProjectClick: () -> Unit,
    onQrScanClick: () -> Unit,
    viewModel: ProjectsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    // Infinite scroll: ask for the next page when the last few cards come into view.
    val nearEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= listState.layoutInfo.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd, state.projects.size) { if (nearEnd) viewModel.loadMore() }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NeoTextField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    placeholder = "Search ideas, roles, skills",
                    leadingIcon = Icons.Default.Search,
                    trailing = if (state.query.isNotEmpty()) {
                        { IconButton(onClick = { viewModel.onQueryChange("") }) { Icon(Icons.Default.Clear, "Clear search") } }
                    } else null,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                NeoButton(
                    onClick = onQrScanClick,
                    contentPadding = PaddingValues(12.dp),
                    shadowOffset = 3.dp,
                ) { Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan a join QR code") }
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { NeoChip("Open only", state.openOnly, viewModel::onOpenOnlyToggled, selectedColor = NeoGreenLight) }
            item { NeoChip("All", state.domain == null, { viewModel.onDomainSelected(null) }) }
            items(DOMAINS) { d ->
                NeoChip(prettyDomain(d), state.domain == d, { viewModel.onDomainSelected(if (state.domain == d) null else d) })
            }
        }

        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                state.loading && state.projects.isEmpty() -> LoadingState(label = "Finding projects…")
                state.error != null && state.projects.isEmpty() -> Column(Modifier.padding(16.dp)) {
                    ErrorState(state.error!!, onRetry = { viewModel.reload() })
                }
                else -> LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (state.offline) {
                        item { InfoBanner("Offline — showing saved projects.", onRetry = { viewModel.reload() }) }
                    }
                    if (state.projects.isEmpty()) {
                        item {
                            val filtered = state.query.isNotBlank() || state.domain != null || state.openOnly
                            EmptyState(
                                icon = if (filtered) Icons.Default.SearchOff else Icons.Default.Groups,
                                title = if (filtered) "No matches" else "No projects yet",
                                message = if (filtered) "Try a different search or clear the filters."
                                else "Be the first — post an idea and the roles you need.",
                                actionLabel = "Start a project",
                                onAction = onNewProjectClick,
                            )
                        }
                    }
                    items(state.projects, key = { it.id }) { p ->
                        ProjectItemCard(project = p, onClick = { onProjectClick(p.id) }, viewerId = state.viewerId)
                    }
                    if (state.loadingMore) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(24.dp), color = Neo.colors.ink, strokeWidth = 2.5.dp)
                            }
                        }
                    }
                }
            }

            NeoButton(
                onClick = onNewProjectClick,
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Text("NEW PROJECT")
            }
        }
    }
}

/** Project summary card shared by the feed and the dashboard. */
@Composable
fun ProjectItemCard(project: ProjectDto, onClick: () -> Unit, modifier: Modifier = Modifier, viewerId: String? = null) {
    NeoCard(modifier.fillMaxWidth(), onClick = onClick) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NeoBadge(prettyDomain(project.domain), accentFor(project.domain))
                Spacer(Modifier.width(6.dp))
                StatusBadge(project, viewerId)
                Spacer(Modifier.weight(1f))
                Text(relativeTime(project.createdAt), style = MaterialTheme.typography.labelSmall, color = Neo.colors.muted)
            }
            Spacer(Modifier.height(10.dp))
            Text(project.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (project.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    project.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neo.colors.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val openRoles = project.roles.filter { !it.filled }
            if (openRoles.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Needs: " + openRoles.joinToString(" · ") { it.role },
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                NeoMeter(
                    fraction = project.memberCount.toFloat() / project.teamSize.coerceAtLeast(1),
                    color = if (project.status == "full") NeoOrange else NeoCyan,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "${project.memberCount}/${project.teamSize}",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            project.owner?.name?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(6.dp))
                Text(if (project.ownerId == viewerId) "by you" else "by $it", style = MaterialTheme.typography.bodySmall, color = Neo.colors.muted)
            }
        }
    }
}

@Composable
fun StatusBadge(project: ProjectDto, viewerId: String? = null) {
    when {
        viewerId != null && project.ownerId == viewerId -> NeoBadge("Yours", NeoYellow)
        project.viewerIsMember -> NeoBadge("Joined", NeoGreen)
        project.status == "open" -> NeoBadge("Open", NeoGreenLight)
        project.status == "full" -> NeoBadge("Full", NeoOrange)
        else -> NeoBadge(project.status, NeoGray)
    }
}

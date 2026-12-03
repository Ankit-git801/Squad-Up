package app.squadup.mobile.ui.screens.teams

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.models.TeamDto
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import kotlinx.coroutines.launch

@Composable
fun MyTeamsScreen(
    apiService: ApiService,
    onNavigateToWorkspace: (String) -> Unit
) {
    var teams by remember { mutableStateOf<List<TeamDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        scope.launch {
            runCatching {
                val res = apiService.getMyTeams()
                if (res.isSuccessful && res.body() != null) {
                    teams = res.body()!!
                }
            }
            isLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Text("MY SQUAD TEAMS", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
            }
        } else if (teams.isEmpty()) {
            NeoCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("No active teams found", fontWeight = FontWeight.Bold)
                    Text("Join a project team or create one to start collaborating in real-time on SquadSpace.")
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(teams) { team ->
                    NeoCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = team.project?.title ?: "Squad Team",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Members count: ${team.members.size}", style = MaterialTheme.typography.bodyMedium)

                            Spacer(modifier = Modifier.height(12.dp))

                            team.workspaceId?.let { wsId ->
                                NeoButton(
                                    onClick = { onNavigateToWorkspace(wsId) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("OPEN SQUADSPACE CHAT")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

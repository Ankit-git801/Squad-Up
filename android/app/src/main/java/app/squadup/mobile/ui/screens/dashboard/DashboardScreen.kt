package app.squadup.mobile.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import app.squadup.mobile.data.models.DashboardSummaryDto
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.theme.NeoCyan
import app.squadup.mobile.ui.theme.NeoPurple
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(
    apiService: ApiService,
    onNavigateProjects: () -> Unit,
    onNavigateTeams: () -> Unit,
    onNavigateAi: () -> Unit
) {
    var summary by remember { mutableStateOf<DashboardSummaryDto?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        scope.launch {
            runCatching {
                val res = apiService.getDashboard()
                if (res.isSuccessful) {
                    summary = res.body()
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
            .verticalScroll(rememberScrollState())
    ) {
        Text("DASHBOARD", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
            }
        } else {
            summary?.let { data ->
                NeoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("WELCOME BACK, ${data.profile.name.uppercase()}", fontWeight = FontWeight.Black)
                        Text(data.profile.headline, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NeoCard(
                        modifier = Modifier.weight(1f),
                        backgroundColor = NeoPurple
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("MY PROJECTS", fontWeight = FontWeight.Bold)
                            Text("${data.myProjects.size}", style = MaterialTheme.typography.headlineLarge)
                        }
                    }

                    NeoCard(
                        modifier = Modifier.weight(1f),
                        backgroundColor = NeoCyan
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("ACTIVE TEAMS", fontWeight = FontWeight.Bold)
                            Text("${data.myTeams.size}", style = MaterialTheme.typography.headlineLarge)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                NeoButton(
                    onClick = onNavigateProjects,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("EXPLORE PROJECTS FEED")
                }

                Spacer(modifier = Modifier.height(12.dp))

                NeoButton(
                    onClick = onNavigateAi,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("LAUNCH AI CONCIERGE SQUAD MATCHING")
                }
            }
        }
    }
}

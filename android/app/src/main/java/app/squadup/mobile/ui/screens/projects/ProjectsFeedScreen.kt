package app.squadup.mobile.ui.screens.projects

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.squadup.mobile.data.models.ProjectDto
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.NeoTextField

@Composable
fun ProjectsFeedScreen(
    viewModel: ProjectsViewModel,
    onProjectClick: (String) -> Unit,
    onNewProjectClick: () -> Unit,
    onQrScanClick: () -> Unit,
) {
    val projects by viewModel.projects.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var searchQuery by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PROJECTS FEED",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black
            )

            Row {
                IconButton(onClick = onQrScanClick) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR Code")
                }
                IconButton(onClick = onNewProjectClick) {
                    Icon(Icons.Default.Add, contentDescription = "New Project")
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        NeoTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                viewModel.loadProjects(query = it)
            },
            placeholder = "Search projects by title, domain, or skills..."
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            BoxLoader()
        } else if (projects.isEmpty()) {
            NeoCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("No projects found", fontWeight = FontWeight.Bold)
                    Text("Be the first to create a project or scan a QR code to join an existing team.")
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(projects) { project ->
                    ProjectItemCard(project = project, onClick = { onProjectClick(project.id) })
                }
            }
        }
    }
}

@Composable
fun ProjectItemCard(project: ProjectDto, onClick: () -> Unit) {
    NeoCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = project.domain.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = project.description,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Owner: ${project.owner?.name ?: "Unknown"}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Team Size: ${project.teamSize}",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
fun BoxLoader() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator()
    }
}

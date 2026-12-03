package app.squadup.mobile.ui.screens.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.QRGeneratorView

@Composable
fun ProjectDetailScreen(
    projectId: String,
    viewModel: ProjectsViewModel,
    onNavigateBack: () -> Unit
) {
    val project by viewModel.selectedProject.collectAsState()
    val joinStatus by viewModel.joinStatusMessage.collectAsState()

    LaunchedEffect(projectId) {
        viewModel.loadProjectDetail(projectId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        project?.let { proj ->
            Text(proj.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            Text("Domain: ${proj.domain.uppercase()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)

            Spacer(modifier = Modifier.height(16.dp))

            NeoCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("ABOUT PROJECT", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(proj.description)

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("REQUIRED ROLES", fontWeight = FontWeight.Bold)
                    proj.roles.forEach { role ->
                        Row(modifier = Modifier.padding(vertical = 4.dp)) {
                            Text("• ${role.role}: ", fontWeight = FontWeight.Bold)
                            Text(role.skills.joinToString(", "))
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    proj.joinCode?.let { code ->
                        Text("SQUAD JOIN QR CODE", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            QRGeneratorView(content = "squadup://join/$code", size = 180.dp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Join Code: $code", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    joinStatus?.let {
                        Text(it, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    NeoButton(
                        onClick = { viewModel.joinProject(proj.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("JOIN PROJECT SQUAD")
                    }
                }
            }
        } ?: BoxLoader()
    }
}

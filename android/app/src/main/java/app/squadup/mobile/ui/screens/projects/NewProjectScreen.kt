package app.squadup.mobile.ui.screens.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.squadup.mobile.data.models.CreateProjectRequest
import app.squadup.mobile.data.models.RoleInput
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.NeoTextField

@Composable
fun NewProjectScreen(
    viewModel: ProjectsViewModel,
    onProjectCreated: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var domain by remember { mutableStateOf("ai") }
    var description by remember { mutableStateOf("") }
    var teamSizeText by remember { mutableStateOf("4") }
    var roleName by remember { mutableStateOf("Developer") }
    var skillsText by remember { mutableStateOf("Kotlin, Android") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("NEW PROJECT", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)

        Spacer(modifier = Modifier.height(16.dp))

        NeoCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                NeoTextField(value = title, onValueChange = { title = it }, label = "Project Title")
                Spacer(modifier = Modifier.height(12.dp))
                NeoTextField(value = domain, onValueChange = { domain = it }, label = "Domain (ai, fintech, healthtech, gaming)")
                Spacer(modifier = Modifier.height(12.dp))
                NeoTextField(value = description, onValueChange = { description = it }, label = "Description", singleLine = false)
                Spacer(modifier = Modifier.height(12.dp))
                NeoTextField(value = teamSizeText, onValueChange = { teamSizeText = it }, label = "Team Size (2-10)")

                Spacer(modifier = Modifier.height(16.dp))
                Text("ROLE REQUIREMENT", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                NeoTextField(value = roleName, onValueChange = { roleName = it }, label = "Role Name")
                Spacer(modifier = Modifier.height(12.dp))
                NeoTextField(value = skillsText, onValueChange = { skillsText = it }, label = "Required Skills (comma separated)")

                Spacer(modifier = Modifier.height(24.dp))

                NeoButton(
                    onClick = {
                        val req = CreateProjectRequest(
                            title = title.trim(),
                            domain = domain.trim(),
                            description = description.trim(),
                            teamSize = teamSizeText.toIntOrNull() ?: 4,
                            roles = listOf(
                                RoleInput(
                                    role = roleName.ifBlank { "Member" },
                                    skills = skillsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                )
                            )
                        )
                        viewModel.createProject(req) { created ->
                            onProjectCreated(created.id)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("CREATE PROJECT & WORKSPACE")
                }
            }
        }
    }
}

package app.squadup.mobile.ui.screens.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.NeoTextField
import app.squadup.mobile.ui.theme.Neo

@Composable
fun RegisterScreen(
    onSignedIn: () -> Unit,
    onNavigateToLogin: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var githubUrl by rememberSaveable { mutableStateOf("") }
    var linkedinUrl by rememberSaveable { mutableStateOf("") }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val errors by viewModel.registerErrors.collectAsStateWithLifecycle()

    LaunchedEffect(state) { if (state is AuthUiState.Success) onSignedIn() }

    val next = KeyboardOptions(imeAction = ImeAction.Next)
    AuthScaffold {
        BrandMark()
        Spacer(Modifier.height(24.dp))
        NeoCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Text("Create your account", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Add your profiles so squads can see your work.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neo.colors.muted,
                )
                Spacer(Modifier.height(18.dp))
                NeoTextField(
                    value = name, onValueChange = { name = it }, label = "Full name",
                    leadingIcon = Icons.Default.Person, error = errors.name,
                    keyboardOptions = next.copy(capitalization = KeyboardCapitalization.Words),
                )
                Spacer(Modifier.height(12.dp))
                NeoTextField(
                    value = email, onValueChange = { email = it }, label = "Email",
                    leadingIcon = Icons.Default.Email, error = errors.email,
                    keyboardOptions = next.copy(keyboardType = KeyboardType.Email),
                )
                Spacer(Modifier.height(12.dp))
                NeoTextField(
                    value = password, onValueChange = { password = it }, label = "Password",
                    leadingIcon = Icons.Default.Lock, isPassword = true, error = errors.password,
                    helper = "At least 6 characters", keyboardOptions = next,
                )
                Spacer(Modifier.height(12.dp))
                NeoTextField(
                    value = githubUrl, onValueChange = { githubUrl = it }, label = "GitHub (optional)",
                    placeholder = "https://github.com/you", leadingIcon = Icons.Default.Code, error = errors.github,
                    keyboardOptions = next.copy(keyboardType = KeyboardType.Uri),
                )
                Spacer(Modifier.height(12.dp))
                NeoTextField(
                    value = linkedinUrl, onValueChange = { linkedinUrl = it }, label = "LinkedIn (optional)",
                    placeholder = "https://www.linkedin.com/in/you", leadingIcon = Icons.Default.Work,
                    error = errors.linkedin,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                )

                (state as? AuthUiState.Error)?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(it.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(20.dp))
                NeoButton(
                    text = "Create account",
                    icon = Icons.Default.PersonAdd,
                    loading = state is AuthUiState.Loading,
                    onClick = { viewModel.register(name, email, password, githubUrl, linkedinUrl) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onNavigateToLogin) {
            Text("Already have an account? Sign in", color = Neo.colors.ink, style = MaterialTheme.typography.titleSmall)
        }
    }
}

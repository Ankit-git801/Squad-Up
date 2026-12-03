package app.squadup.mobile.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.datastore.UserPreferences
import app.squadup.mobile.data.models.RegisterRequest
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.NeoTextField
import kotlinx.coroutines.launch

@Composable
fun RegisterScreen(
    apiService: ApiService,
    userPreferences: UserPreferences,
    onRegisterSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var githubUrl by remember { mutableStateOf("") }
    var linkedinUrl by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        NeoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "CREATE ACCOUNT", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                Text(text = "Join developer squads on Squad-Up", style = MaterialTheme.typography.bodyMedium)

                Spacer(modifier = Modifier.height(20.dp))

                NeoTextField(value = name, onValueChange = { name = it }, label = "Full Name")
                Spacer(modifier = Modifier.height(12.dp))
                NeoTextField(value = email, onValueChange = { email = it }, label = "Email")
                Spacer(modifier = Modifier.height(12.dp))
                NeoTextField(value = password, onValueChange = { password = it }, label = "Password", visualTransformation = PasswordVisualTransformation())
                Spacer(modifier = Modifier.height(12.dp))
                NeoTextField(value = githubUrl, onValueChange = { githubUrl = it }, label = "GitHub URL (Optional)")
                Spacer(modifier = Modifier.height(12.dp))
                NeoTextField(value = linkedinUrl, onValueChange = { linkedinUrl = it }, label = "LinkedIn URL (Optional)")

                Spacer(modifier = Modifier.height(20.dp))

                errorMessage?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (isLoading) {
                    CircularProgressIndicator()
                } else {
                    NeoButton(
                        onClick = {
                            if (name.isBlank() || email.isBlank() || password.isBlank()) {
                                errorMessage = "Please fill in all required fields"
                                return@NeoButton
                            }
                            scope.launch {
                                isLoading = true
                                errorMessage = null
                                runCatching {
                                    val res = apiService.register(
                                        RegisterRequest(name.trim(), email.trim(), password, githubUrl.trim(), linkedinUrl.trim())
                                    )
                                    if (res.isSuccessful && res.body() != null) {
                                        userPreferences.saveToken(res.body()!!.token)
                                        onRegisterSuccess()
                                    } else {
                                        errorMessage = res.errorBody()?.string() ?: "Registration failed"
                                    }
                                }.onFailure { ex ->
                                    errorMessage = ex.message ?: "Network error"
                                }
                                isLoading = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("REGISTER")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                TextButton(onClick = onNavigateToLogin) {
                    Text("Already have an account? Sign In")
                }
            }
        }
    }
}

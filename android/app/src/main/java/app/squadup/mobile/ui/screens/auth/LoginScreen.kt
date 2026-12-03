package app.squadup.mobile.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.NeoOutlineButton
import app.squadup.mobile.ui.components.NeoTextField
import app.squadup.mobile.ui.theme.Neo
import app.squadup.mobile.ui.theme.NeoCyan
import app.squadup.mobile.ui.theme.NeoInkBlack
import app.squadup.mobile.ui.theme.NeoPink
import app.squadup.mobile.ui.theme.NeoPurple

@Composable
fun LoginScreen(
    onSignedIn: () -> Unit,
    onNavigateToRegister: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel()
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current

    LaunchedEffect(state) { if (state is AuthUiState.Success) onSignedIn() }

    AuthScaffold {
        BrandMark()
        Spacer(Modifier.height(28.dp))

        NeoCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Text("Welcome back", style = MaterialTheme.typography.headlineSmall)
                Text("Sign in to find your squad.", style = MaterialTheme.typography.bodyMedium, color = Neo.colors.muted)
                Spacer(Modifier.height(20.dp))

                NeoTextField(
                    value = email,
                    onValueChange = { email = it; viewModel.clearError() },
                    label = "Email",
                    leadingIcon = Icons.Default.Email,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                )
                Spacer(Modifier.height(12.dp))
                NeoTextField(
                    value = password,
                    onValueChange = { password = it; viewModel.clearError() },
                    label = "Password",
                    leadingIcon = Icons.Default.Lock,
                    isPassword = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus(); viewModel.login(email, password) }),
                )

                (state as? AuthUiState.Error)?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(it.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }

                Spacer(Modifier.height(20.dp))
                NeoButton(
                    text = "Sign in",
                    icon = Icons.AutoMirrored.Filled.Login,
                    loading = state is AuthUiState.Loading,
                    onClick = { focus.clearFocus(); viewModel.login(email, password) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                NeoOutlineButton(
                    text = "Try the demo account",
                    icon = Icons.Default.PlayArrow,
                    onClick = {
                        email = DEMO_EMAIL
                        password = DEMO_PASSWORD
                        viewModel.login(DEMO_EMAIL, DEMO_PASSWORD)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onNavigateToRegister) {
            Text("New here? Create an account", color = Neo.colors.ink, style = MaterialTheme.typography.titleSmall)
        }
    }
}

private const val DEMO_EMAIL = "demo@squadup.app"
private const val DEMO_PASSWORD = "demo1234"

@Composable
internal fun AuthScaffold(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { content() }
    }
}

@Composable
internal fun BrandMark() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(NeoPurple, NeoCyan, NeoPink).forEachIndexed { i, c ->
                Box(
                    Modifier
                        .offset(y = if (i == 1) (-6).dp else 0.dp)
                        .size(30.dp)
                        .background(c, RoundedCornerShape(8.dp))
                        .border(2.5.dp, NeoInkBlack, RoundedCornerShape(8.dp))
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("SQUAD-UP", style = MaterialTheme.typography.displaySmall, color = Neo.colors.ink)
        Text("Match. Build. Launch.", style = MaterialTheme.typography.labelLarge, color = Neo.colors.muted)
    }
}

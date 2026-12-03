package app.squadup.mobile.ui.screens.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import app.squadup.mobile.data.security.BiometricAuthManager
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.NeoOutlineButton
import app.squadup.mobile.ui.theme.Neo

@Composable
fun LockScreen(
    biometricAuthManager: BiometricAuthManager,
    onUnlocked: () -> Unit,
    onSignOut: () -> Unit,
) {
    val activity = LocalContext.current as? FragmentActivity
    val available = remember { biometricAuthManager.isBiometricAvailable() }
    var error by remember { mutableStateOf<String?>(null) }

    fun prompt() {
        if (activity == null) return
        error = null
        biometricAuthManager.promptBiometricAuth(
            activity = activity,
            onSuccess = onUnlocked,
            onError = { error = it },
        )
    }

    LaunchedEffect(Unit) { if (available) prompt() }

    AuthScaffold {
        BrandMark()
        Spacer(Modifier.height(28.dp))
        NeoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SquadUp is locked", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (available) "Confirm it's you to continue."
                    else "Biometric unlock isn't set up on this device anymore. Sign out and sign back in to continue.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neo.colors.muted,
                    textAlign = TextAlign.Center,
                )
                error?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(20.dp))
                if (available) {
                    NeoButton(text = "Unlock", icon = Icons.Default.Fingerprint, onClick = ::prompt, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                }
                NeoOutlineButton(
                    text = "Sign out",
                    icon = Icons.AutoMirrored.Filled.Logout,
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

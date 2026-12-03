package app.squadup.mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.squadup.mobile.data.datastore.UserPreferences
import app.squadup.mobile.data.security.BiometricAuthManager
import app.squadup.mobile.ui.navigation.AppRoot
import app.squadup.mobile.ui.theme.SquadUpTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var userPreferences: UserPreferences

    @Inject
    lateinit var biometricAuthManager: BiometricAuthManager

    /** Join code from a `squadup://join/{code}` link, consumed once the user is signed in. */
    private val pendingJoinCode = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)

        setContent {
            val darkPref by userPreferences.darkModeFlow.collectAsStateWithLifecycle(initialValue = null)
            SquadUpTheme(darkTheme = darkPref ?: isSystemInDarkTheme()) {
                AppRoot(
                    biometricAuthManager = biometricAuthManager,
                    pendingJoinCode = pendingJoinCode.value,
                    onJoinCodeConsumed = { pendingJoinCode.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "squadup" && data.host == "join") {
            data.lastPathSegment?.trim()?.takeIf { it.isNotEmpty() }?.let { pendingJoinCode.value = it.uppercase() }
        }
    }
}

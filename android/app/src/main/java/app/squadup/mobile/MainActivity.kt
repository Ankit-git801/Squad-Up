package app.squadup.mobile

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.datastore.UserPreferences
import app.squadup.mobile.data.security.BiometricAuthManager
import app.squadup.mobile.ui.navigation.AppNavigation
import app.squadup.mobile.ui.theme.SquadUpTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var apiService: ApiService

    @Inject
    lateinit var userPreferences: UserPreferences

    @Inject
    lateinit var biometricAuthManager: BiometricAuthManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val darkMode by userPreferences.darkModeFlow.collectAsState(initial = false)

            SquadUpTheme(darkTheme = darkMode) {
                AppNavigation(
                    apiService = apiService,
                    userPreferences = userPreferences,
                    biometricAuthManager = biometricAuthManager
                )
            }
        }
    }
}

package app.squadup.mobile.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore("squadup_user_prefs")

/** Snapshot of everything the app shell needs before deciding the first screen. */
data class AppPrefs(
    val token: String?,
    val biometricEnabled: Boolean,
    val darkMode: Boolean?,
)

@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val tokenKey = stringPreferencesKey("jwt_token")
    private val biometricKey = booleanPreferencesKey("biometric_enabled")
    private val darkModeKey = booleanPreferencesKey("dark_mode")

    val prefsFlow: Flow<AppPrefs> = context.dataStore.data.map { prefs ->
        AppPrefs(
            token = prefs[tokenKey],
            biometricEnabled = prefs[biometricKey] ?: false,
            darkMode = prefs[darkModeKey],
        )
    }

    val tokenFlow: Flow<String?> = context.dataStore.data.map { it[tokenKey] }

    val biometricEnabledFlow: Flow<Boolean> = context.dataStore.data.map { it[biometricKey] ?: false }

    /** null = follow the system setting. */
    val darkModeFlow: Flow<Boolean?> = context.dataStore.data.map { it[darkModeKey] }

    suspend fun saveToken(token: String) {
        context.dataStore.edit { it[tokenKey] = token }
    }

    suspend fun clearToken() {
        context.dataStore.edit { it.remove(tokenKey) }
    }

    /** Signing out also turns off the app lock so the next user isn't prompted for someone else's biometrics. */
    suspend fun signOut() {
        context.dataStore.edit {
            it.remove(tokenKey)
            it.remove(biometricKey)
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[biometricKey] = enabled }
    }

    suspend fun setDarkMode(enabled: Boolean?) {
        context.dataStore.edit {
            if (enabled == null) it.remove(darkModeKey) else it[darkModeKey] = enabled
        }
    }
}

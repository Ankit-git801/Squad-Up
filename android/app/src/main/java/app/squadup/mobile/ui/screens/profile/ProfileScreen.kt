package app.squadup.mobile.ui.screens.profile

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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.datastore.UserPreferences
import app.squadup.mobile.data.models.AvailabilitySlotDto
import app.squadup.mobile.data.models.UpdateProfileRequest
import app.squadup.mobile.data.models.UserProfileDto
import app.squadup.mobile.ui.components.AvailabilityGrid7x3
import app.squadup.mobile.ui.components.AvailabilitySlot
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.NeoTextField
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    apiService: ApiService,
    userPreferences: UserPreferences,
    onSignOut: () -> Unit
) {
    var profile by remember { mutableStateOf<UserProfileDto?>(null) }
    val scope = rememberCoroutineScope()

    val darkMode by userPreferences.darkModeFlow.collectAsState(initial = false)
    val biometricEnabled by userPreferences.biometricEnabledFlow.collectAsState(initial = false)

    var headlineInput by remember { mutableStateOf("") }
    var bioInput by remember { mutableStateOf("") }
    var selectedSlots by remember { mutableStateOf<List<AvailabilitySlot>>(emptyList()) }

    LaunchedEffect(Unit) {
        scope.launch {
            runCatching {
                val res = apiService.getMe()
                if (res.isSuccessful && res.body() != null) {
                    val p = res.body()!!
                    profile = p
                    headlineInput = p.headline
                    bioInput = p.bio
                    selectedSlots = p.availability.map { AvailabilitySlot(it.day, it.slot) }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("MY PROFILE", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)

        Spacer(modifier = Modifier.height(16.dp))

        profile?.let { p ->
            NeoCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(p.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(p.email ?: "", style = MaterialTheme.typography.bodySmall)

                    Spacer(modifier = Modifier.height(16.dp))

                    NeoTextField(value = headlineInput, onValueChange = { headlineInput = it }, label = "Headline")
                    Spacer(modifier = Modifier.height(12.dp))
                    NeoTextField(value = bioInput, onValueChange = { bioInput = it }, label = "Bio", singleLine = false)

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("WEEKLY AVAILABILITY (7x3 GRID)", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    AvailabilityGrid7x3(
                        selectedSlots = selectedSlots,
                        onSlotToggle = { day, slot ->
                            val slotObj = AvailabilitySlot(day, slot)
                            selectedSlots = if (selectedSlots.contains(slotObj)) {
                                selectedSlots - slotObj
                            } else {
                                selectedSlots + slotObj
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    NeoButton(
                        onClick = {
                            scope.launch {
                                runCatching {
                                    val req = UpdateProfileRequest(
                                        headline = headlineInput,
                                        bio = bioInput,
                                        availability = selectedSlots.map { AvailabilitySlotDto(it.day, it.slot) }
                                    )
                                    apiService.updateMe(req)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("SAVE PROFILE & AVAILABILITY")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            NeoCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("APP SETTINGS", fontWeight = FontWeight.Bold)

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Dark Mode", modifier = Modifier.weight(1f))
                        Switch(
                            checked = darkMode,
                            onCheckedChange = { scope.launch { userPreferences.setDarkMode(it) } }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Biometric Prompt App Lock", modifier = Modifier.weight(1f))
                        Switch(
                            checked = biometricEnabled,
                            onCheckedChange = { scope.launch { userPreferences.setBiometricEnabled(it) } }
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    NeoButton(
                        onClick = {
                            scope.launch {
                                userPreferences.clearToken()
                                onSignOut()
                            }
                        },
                        backgroundColor = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("SIGN OUT")
                    }
                }
            }
        }
    }
}

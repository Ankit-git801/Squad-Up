package app.squadup.mobile.ui.screens.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.squadup.mobile.data.api.ApiResult
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.api.apiCall
import app.squadup.mobile.data.datastore.UserPreferences
import app.squadup.mobile.data.models.AvailabilitySlotDto
import app.squadup.mobile.data.models.SkillDto
import app.squadup.mobile.data.models.SkillInput
import app.squadup.mobile.data.models.UpdateProfileRequest
import app.squadup.mobile.data.models.UserProfileDto
import app.squadup.mobile.data.security.BiometricAuthManager
import app.squadup.mobile.ui.components.Avatar
import app.squadup.mobile.ui.components.AvailabilityGrid7x3
import app.squadup.mobile.ui.components.AvailabilitySlot
import app.squadup.mobile.ui.components.ErrorState
import app.squadup.mobile.ui.components.LoadingState
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.NeoChip
import app.squadup.mobile.ui.components.NeoOutlineButton
import app.squadup.mobile.ui.components.NeoTextField
import app.squadup.mobile.ui.components.SectionHeader
import app.squadup.mobile.ui.theme.Neo
import app.squadup.mobile.ui.theme.NeoGreenLight
import app.squadup.mobile.ui.theme.NeoInkBlack
import app.squadup.mobile.ui.theme.NeoYellow
import app.squadup.mobile.ui.util.DOMAINS
import app.squadup.mobile.ui.util.prettyDomain
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private val LEVELS = listOf("Beginner", "Junior", "Intermediate", "Senior", "Expert")

data class ProfileState(
    val original: UserProfileDto? = null,
    val draft: UserProfileDto = UserProfileDto(),
    val allSkills: List<SkillDto> = emptyList(),
    val skillQuery: String = "",
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false,
) {
    val dirty get() = original != null && original != draft
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val api: ApiService,
    private val prefs: UserPreferences,
    val biometric: BiometricAuthManager,
) : ViewModel() {
    private val _state = MutableStateFlow(ProfileState())
    val state = _state.asStateFlow()
    val appPrefs = prefs.prefsFlow.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init { load() }

    fun load() {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            val skills = async { apiCall { api.getSkills() } }
            when (val res = apiCall { api.getMe() }) {
                is ApiResult.Ok -> _state.value = _state.value.copy(
                    original = res.value, draft = res.value, loading = false,
                    allSkills = (skills.await() as? ApiResult.Ok)?.value.orEmpty(),
                )
                is ApiResult.Err -> _state.value = _state.value.copy(loading = false, error = res.message)
            }
        }
    }

    fun edit(t: UserProfileDto.() -> UserProfileDto) {
        _state.value = _state.value.copy(draft = _state.value.draft.t(), saved = false, error = null)
    }

    fun onSkillQuery(q: String) { _state.value = _state.value.copy(skillQuery = q) }

    fun addSkill(name: String) {
        val d = _state.value.draft
        if (d.skills.any { it.name.equals(name, true) }) return
        val cat = _state.value.allSkills.firstOrNull { it.name == name }?.category.orEmpty()
        edit { copy(skills = skills + app.squadup.mobile.data.models.UserSkillDto(name, cat, 3)) }
        _state.value = _state.value.copy(skillQuery = "")
    }

    fun save() {
        val d = _state.value.draft
        if (d.name.isBlank()) { _state.value = _state.value.copy(error = "Name can't be empty"); return }
        _state.value = _state.value.copy(saving = true, error = null)
        viewModelScope.launch {
            val req = UpdateProfileRequest(
                name = d.name.trim(), headline = d.headline.trim(), bio = d.bio.trim(),
                githubUrl = d.githubUrl.trim(), linkedinUrl = d.linkedinUrl.trim(),
                interests = d.interests, experienceLevel = d.experienceLevel,
                skills = d.skills.map { SkillInput(it.name, it.level) },
                availability = d.availability,
            )
            _state.value = when (val res = apiCall { api.updateMe(req) }) {
                is ApiResult.Ok -> _state.value.copy(saving = false, original = res.value, draft = res.value, saved = true)
                is ApiResult.Err -> _state.value.copy(saving = false, error = res.message)
            }
        }
    }

    fun setDarkMode(v: Boolean?) = viewModelScope.launch { prefs.setDarkMode(v) }
    fun setBiometric(v: Boolean) = viewModelScope.launch { prefs.setBiometricEnabled(v) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(onSignOut: () -> Unit, viewModel: ProfileViewModel = hiltViewModel()) {
    val s by viewModel.state.collectAsStateWithLifecycle()
    val prefs by viewModel.appPrefs.collectAsStateWithLifecycle()
    val activity = LocalContext.current as? FragmentActivity
    val bioAvailable = remember { viewModel.biometric.isBiometricAvailable() }
    var bioError by remember { mutableStateOf<String?>(null) }
    val d = s.draft

    if (s.loading) { LoadingState(label = "Loading profile…"); return }
    if (s.original == null) { Column(Modifier.padding(16.dp)) { ErrorState(s.error ?: "Error", viewModel::load) }; return }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        NeoCard(Modifier.fillMaxWidth(), backgroundColor = NeoYellow) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(d.name, size = 60.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(d.name.ifBlank { "Your name" }, style = MaterialTheme.typography.headlineSmall)
                    d.email?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }

        SectionHeader("About you")
        val words = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
        val sentences = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
        NeoTextField(d.name, { v -> viewModel.edit { copy(name = v.take(60)) } }, label = "Name", keyboardOptions = words)
        NeoTextField(d.headline, { v -> viewModel.edit { copy(headline = v.take(80)) } }, label = "Headline", placeholder = "e.g. Android dev · CS '27", keyboardOptions = sentences)
        NeoTextField(d.bio, { v -> viewModel.edit { copy(bio = v.take(500)) } }, label = "Bio", singleLine = false, minLines = 3, helper = "${d.bio.length}/500", keyboardOptions = sentences)
        NeoTextField(d.githubUrl, { v -> viewModel.edit { copy(githubUrl = v) } }, label = "GitHub URL", leadingIcon = Icons.Default.Code, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
        NeoTextField(d.linkedinUrl, { v -> viewModel.edit { copy(linkedinUrl = v) } }, label = "LinkedIn URL", leadingIcon = Icons.Default.Link, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))

        SectionHeader("Experience")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LEVELS.forEachIndexed { i, l -> NeoChip(l, d.experienceLevel == i + 1, { viewModel.edit { copy(experienceLevel = i + 1) } }) }
        }

        SectionHeader("Skills")
        if (d.skills.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                d.skills.forEach { sk ->
                    NeoChip(sk.name, true, { viewModel.edit { copy(skills = skills.filterNot { it.name == sk.name }) } }, leading = Icons.Default.Close)
                }
            }
        }
        NeoTextField(s.skillQuery, viewModel::onSkillQuery, placeholder = "Add a skill")
        val q = s.skillQuery.trim()
        if (q.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                s.allSkills.filter { it.name.contains(q, true) && d.skills.none { x -> x.name == it.name } }.take(12)
                    .forEach { NeoChip(it.name, false, { viewModel.addSkill(it.name) }) }
                if (s.allSkills.none { it.name.equals(q, true) }) NeoChip("Add \"$q\"", false, { viewModel.addSkill(q) })
            }
        }

        SectionHeader("Interests")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DOMAINS.forEach { dom ->
                val on = dom in d.interests
                NeoChip(prettyDomain(dom), on, { viewModel.edit { copy(interests = if (on) interests - dom else interests + dom) } })
            }
        }

        SectionHeader("When you're free")
        AvailabilityGrid7x3(
            selectedSlots = d.availability.map { AvailabilitySlot(it.day, it.slot) },
            onSlotToggle = { day, slot ->
                viewModel.edit {
                    val has = availability.any { it.day == day && it.slot == slot }
                    copy(availability = if (has) availability.filterNot { it.day == day && it.slot == slot } else availability + AvailabilitySlotDto(day, slot))
                }
            },
        )

        s.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (s.saved && !s.dirty) {
            NeoCard(Modifier.fillMaxWidth(), backgroundColor = NeoGreenLight, shadowOffset = 3.dp) { Text("Profile saved.") }
        }
        NeoButton(
            text = if (s.dirty) "Save changes" else "Saved",
            icon = Icons.Default.Save,
            enabled = s.dirty,
            loading = s.saving,
            onClick = viewModel::save,
            modifier = Modifier.fillMaxWidth(),
        )

        SectionHeader("App settings")
        NeoCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Theme", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeoChip("System", prefs?.darkMode == null, { viewModel.setDarkMode(null) })
                    NeoChip("Light", prefs?.darkMode == false, { viewModel.setDarkMode(false) })
                    NeoChip("Dark", prefs?.darkMode == true, { viewModel.setDarkMode(true) })
                }
                if (bioAvailable) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("App lock", style = MaterialTheme.typography.titleSmall)
                            Text("Ask for fingerprint or PIN when opening SquadUp", style = MaterialTheme.typography.bodySmall, color = Neo.colors.muted)
                        }
                        Switch(
                            checked = prefs?.biometricEnabled == true,
                            onCheckedChange = { on ->
                                bioError = null
                                if (!on) viewModel.setBiometric(false)
                                else if (activity != null) {
                                    // Confirm once before enabling so nobody locks themselves out.
                                    viewModel.biometric.promptBiometricAuth(
                                        activity, title = "Turn on app lock",
                                        onSuccess = { viewModel.setBiometric(true) },
                                        onError = { bioError = it },
                                    )
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = NeoInkBlack, checkedTrackColor = NeoYellow),
                        )
                    }
                    bioError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                }
            }
        }

        NeoOutlineButton("Sign out", onSignOut, Modifier.fillMaxWidth(), Icons.AutoMirrored.Filled.Logout)
        Spacer(Modifier.height(24.dp))
    }
}

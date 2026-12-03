package app.squadup.mobile.ui.screens.ai

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.squadup.mobile.data.models.AgentProposalDto
import app.squadup.mobile.data.models.CandidateScoreDto
import app.squadup.mobile.ui.components.Avatar
import app.squadup.mobile.ui.components.LoadingState
import app.squadup.mobile.ui.components.NeoBadge
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.NeoChip
import app.squadup.mobile.ui.components.NeoMeter
import app.squadup.mobile.ui.components.NeoOutlineButton
import app.squadup.mobile.ui.components.NeoTextField
import app.squadup.mobile.ui.components.SectionHeader
import app.squadup.mobile.ui.theme.Neo
import app.squadup.mobile.ui.theme.NeoCyan
import app.squadup.mobile.ui.theme.NeoGray
import app.squadup.mobile.ui.theme.NeoGreen
import app.squadup.mobile.ui.theme.NeoGreenLight
import app.squadup.mobile.ui.theme.NeoOrange
import app.squadup.mobile.ui.theme.NeoPink
import app.squadup.mobile.ui.theme.NeoPurple
import app.squadup.mobile.ui.theme.NeoPurpleLight
import app.squadup.mobile.ui.theme.NeoRedLight
import app.squadup.mobile.ui.theme.NeoYellow
import app.squadup.mobile.ui.util.relativeTime
import kotlin.math.roundToInt

@Composable
fun AiConciergeScreen(viewModel: AiConciergeViewModel = hiltViewModel()) {
    val s by viewModel.state.collectAsStateWithLifecycle()
    val current = s.current

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        s.error?.let {
            NeoCard(Modifier.fillMaxWidth(), backgroundColor = NeoRedLight, shadowOffset = 3.dp) { Text(it) }
        }
        when {
            s.generating -> NeoCard(Modifier.fillMaxWidth(), backgroundColor = NeoPurpleLight) {
                LoadingState(label = "Scoring candidates on skills, experience, availability and interests…")
            }
            current != null -> ProposalView(s, current, viewModel)
            else -> {
                Composer(s, viewModel)
                History(s.history, viewModel::open)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Composer(s: ConciergeState, vm: AiConciergeViewModel) {
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let(vm::onGoal)
        }
    }
    var micUnavailable by rememberSaveable { mutableStateOf(false) }

    NeoCard(Modifier.fillMaxWidth(), backgroundColor = NeoYellow) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AutoAwesome, null, Modifier.size(30.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Who do you need?", style = MaterialTheme.typography.titleLarge)
                Text("Describe the gap — the Concierge ranks real SquadUp members and explains why.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    if (s.myProjects.isNotEmpty()) {
        SectionHeader("For project")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NeoChip("No project", s.projectId == null, { vm.selectProject(null) })
            s.myProjects.forEach { p -> NeoChip(p.title, s.projectId == p.id, { vm.selectProject(p) }, selectedColor = NeoPurpleLight) }
        }
        if (s.projectId != null) {
            Text(
                "Approving will invite the top matches (score ≥ 50%) to this squad.",
                style = MaterialTheme.typography.bodySmall,
                color = Neo.colors.muted,
            )
        }
    }

    NeoTextField(
        value = s.goal,
        onValueChange = vm::onGoal,
        label = "Goal",
        placeholder = "e.g. A backend dev who knows Postgres, free weekday evenings",
        singleLine = false,
        minLines = 3,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        trailing = if (!micUnavailable) {
            {
                IconButton(onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_PROMPT, "Who are you looking for?")
                    try { speech.launch(intent) } catch (_: ActivityNotFoundException) { micUnavailable = true }
                }) { Icon(Icons.Default.Mic, "Speak your goal", tint = Neo.colors.ink) }
            }
        } else null,
    )

    SectionHeader("Must-have skills")
    if (s.targetSkills.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            s.targetSkills.forEach { NeoChip(it, true, { vm.toggleSkill(it) }, leading = Icons.Default.Close) }
        }
    }
    NeoTextField(value = s.skillQuery, onValueChange = vm::onSkillQuery, placeholder = "Search skills to add")
    val q = s.skillQuery.trim()
    val suggestions = s.allSkills
        .filter { it.name !in s.targetSkills && (q.isEmpty() || it.name.contains(q, ignoreCase = true)) }
        .take(if (q.isEmpty()) 10 else 14)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        suggestions.forEach { NeoChip(it.name, false, { vm.toggleSkill(it.name) }) }
        if (q.isNotEmpty() && s.allSkills.none { it.name.equals(q, ignoreCase = true) }) {
            NeoChip("Add \"$q\"", false, { vm.toggleSkill(q) })
        }
    }

    NeoButton(
        text = "Find my squad",
        icon = Icons.Default.AutoAwesome,
        onClick = vm::generate,
        enabled = s.goal.isNotBlank(),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun History(history: List<AgentProposalDto>, onOpen: (AgentProposalDto) -> Unit) {
    if (history.isEmpty()) return
    SectionHeader("Recent runs")
    history.take(10).forEach { p ->
        NeoCard(Modifier.fillMaxWidth(), shadowOffset = 3.dp, contentPadding = PaddingValues(12.dp), onClick = { onOpen(p) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.History, null, tint = Neo.colors.muted, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.goal, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${p.result.candidateScores.size} matches · ${relativeTime(p.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Neo.colors.muted,
                    )
                }
                ProposalStatus(p.status)
            }
        }
    }
}

@Composable
private fun ProposalStatus(status: String) = when (status) {
    "approved" -> NeoBadge("Approved", NeoGreenLight)
    "rejected" -> NeoBadge("Dismissed", NeoGray)
    else -> NeoBadge("Pending", NeoYellow)
}

@Composable
private fun ProposalView(s: ConciergeState, p: AgentProposalDto, vm: AiConciergeViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        NeoOutlineButton("New search", vm::closeProposal, icon = Icons.AutoMirrored.Filled.ArrowBack)
        Spacer(Modifier.weight(1f))
        ProposalStatus(p.status)
    }

    NeoCard(Modifier.fillMaxWidth(), backgroundColor = NeoPurpleLight) {
        Column {
            Text("GOAL", style = MaterialTheme.typography.labelSmall)
            Text(p.goal, style = MaterialTheme.typography.titleMedium)
            if (p.result.summary.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(p.result.summary, style = MaterialTheme.typography.bodyMedium)
            }
            if (p.result.targetSkills.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Looking for: " + p.result.targetSkills.joinToString(", "), style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    s.notice?.let {
        NeoCard(Modifier.fillMaxWidth(), backgroundColor = NeoGreenLight, shadowOffset = 3.dp) { Text(it) }
    }

    SectionHeader("Ranked matches (${p.result.candidateScores.size})")
    if (p.result.candidateScores.isEmpty()) {
        Text(
            "No one matched yet. Try broader skills or a different goal.",
            style = MaterialTheme.typography.bodyMedium,
            color = Neo.colors.muted,
        )
    }
    p.result.candidateScores.forEachIndexed { i, c -> CandidateCard(i + 1, c) }

    if (p.status == "pending") {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NeoButton(
                text = if (p.projectId != null) "Approve & invite" else "Approve",
                icon = Icons.Default.Check,
                loading = s.deciding,
                onClick = { vm.decide(true) },
                modifier = Modifier.weight(1f),
            )
            NeoOutlineButton("Dismiss", { vm.decide(false) }, icon = Icons.Default.Close, enabled = !s.deciding)
        }
        SectionHeader("Not quite right?")
        NeoTextField(
            value = s.feedback,
            onValueChange = vm::onFeedback,
            placeholder = "e.g. Prefer people with shipped apps, ignore weekends",
            singleLine = false,
            minLines = 2,
        )
        NeoOutlineButton("Redraft with feedback", vm::redraft, Modifier.fillMaxWidth(), Icons.Default.Refresh, enabled = s.feedback.isNotBlank())
    }

    if (p.result.traceSteps.isNotEmpty()) Trace(p)
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun CandidateCard(rank: Int, c: CandidateScoreDto) {
    var expanded by rememberSaveable(c.candidate.id) { mutableStateOf(rank == 1) }
    val pct = (c.totalScore * 100).roundToInt().coerceIn(0, 100)
    NeoCard(Modifier.fillMaxWidth(), onClick = { expanded = !expanded }) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("#$rank", style = MaterialTheme.typography.labelLarge, color = Neo.colors.muted)
                Spacer(Modifier.width(8.dp))
                Avatar(c.candidate.name, size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.candidate.name, style = MaterialTheme.typography.titleMedium)
                    if (c.candidate.headline.isNotBlank()) {
                        Text(c.candidate.headline, style = MaterialTheme.typography.bodySmall, color = Neo.colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("$pct%", style = MaterialTheme.typography.headlineSmall)
                    Text("MATCH", style = MaterialTheme.typography.labelSmall, color = Neo.colors.muted)
                }
            }
            Spacer(Modifier.height(10.dp))
            NeoMeter(c.totalScore.toFloat(), color = when {
                c.totalScore >= 0.7 -> NeoGreen
                c.totalScore >= 0.5 -> NeoYellow
                else -> NeoOrange
            })
            AnimatedVisibility(expanded) {
                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (c.reasoning.isNotBlank()) Text(c.reasoning, style = MaterialTheme.typography.bodyMedium)
                    ScoreRow("Skills", c.skillOverlapScore, NeoPurple)
                    ScoreRow("Experience", c.experienceMatchScore, NeoCyan)
                    ScoreRow("Availability", c.availabilityScore, NeoGreen)
                    ScoreRow("Interests", c.interestsScore, NeoPink)
                    if (c.candidate.skills.isNotEmpty()) {
                        Text(
                            c.candidate.skills.joinToString(" · ") { it.name },
                            style = MaterialTheme.typography.labelSmall,
                            color = Neo.colors.muted,
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, if (expanded) "Less" else "Why this match", tint = Neo.colors.muted)
            }
        }
    }
}

@Composable
private fun ScoreRow(label: String, value: Double, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(96.dp))
        NeoMeter(value.toFloat(), color = color, height = 8.dp, modifier = Modifier.weight(1f))
        Text("${(value * 100).roundToInt()}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(34.dp).padding(start = 8.dp))
    }
}

@Composable
private fun Trace(p: AgentProposalDto) {
    var open by rememberSaveable(p.id) { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SectionHeader("How it decided", Modifier.weight(1f))
        Icon(if (open) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null, tint = Neo.colors.ink)
    }
    AnimatedVisibility(open) {
        NeoCard(Modifier.fillMaxWidth(), shadowOffset = 3.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                p.result.traceSteps.forEach { t ->
                    Row {
                        Text("${t.stepNumber}.", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(26.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.name, style = MaterialTheme.typography.titleSmall)
                            Text(t.detail, style = MaterialTheme.typography.bodySmall, color = Neo.colors.muted)
                        }
                        Text("${t.durationMs}ms", style = MaterialTheme.typography.labelSmall, color = Neo.colors.muted)
                    }
                }
                if (p.result.llmProviderUsed.isNotBlank()) {
                    Text("Model: ${p.result.llmProviderUsed}", style = MaterialTheme.typography.labelSmall, color = Neo.colors.muted)
                }
            }
        }
    }
}

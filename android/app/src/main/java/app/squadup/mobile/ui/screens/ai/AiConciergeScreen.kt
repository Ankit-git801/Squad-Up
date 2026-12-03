package app.squadup.mobile.ui.screens.ai

import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.NeoTextField
import app.squadup.mobile.ui.theme.NeoInkBlack
import app.squadup.mobile.ui.theme.NeoPurple
import app.squadup.mobile.ui.theme.NeoYellow

@Composable
fun AiConciergeScreen(
    viewModel: AiConciergeViewModel
) {
    val context = LocalContext.current
    val proposal by viewModel.currentProposal.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var goalInput by remember { mutableStateOf("Build Kotlin & Android AI Squad") }
    var feedbackInput by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }

    // Speech Recognizer
    val speechRecognizer = remember { SpeechRecognizer.createSpeechRecognizer(context) }
    DisposableEffect(Unit) {
        onDispose {
            speechRecognizer.destroy()
        }
    }

    fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        }
        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) { isListening = false }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    goalInput = matches[0]
                }
                isListening = false
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        speechRecognizer.startListening(intent)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("AI CONCIERGE", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = NeoPurple)
        }

        Spacer(modifier = Modifier.height(16.dp))

        NeoCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("MATCHING GOAL", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeoTextField(
                        value = goalInput,
                        onValueChange = { goalInput = it },
                        placeholder = "Describe squad needs or speak...",
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = { startListening() },
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice Input",
                            tint = if (isListening) NeoPurple else NeoInkBlack
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Scoring Sliders Preview (0.5, 0.2, 0.2, 0.1)
                Text("SCORING PIPELINE WEIGHTS", style = MaterialTheme.typography.labelSmall)
                var skillWeight by remember { mutableFloatStateOf(0.5f) }
                Slider(value = skillWeight, onValueChange = { skillWeight = it })
                Text("Skill Overlap: ${(skillWeight * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)

                Spacer(modifier = Modifier.height(16.dp))

                NeoButton(
                    onClick = {
                        viewModel.generateProposal(
                            goal = goalInput.trim(),
                            targetSkills = listOf("Kotlin", "Android", "Spring Boot", "UI/UX Design")
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("RUN 5-STEP MATCH TRACE")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
            }
        } else {
            proposal?.let { prop ->
                NeoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("PROPOSAL STATUS: ${prop.status.uppercase()}", fontWeight = FontWeight.Black)
                            Text("LLM: ${prop.result.llmProviderUsed}", style = MaterialTheme.typography.labelSmall)
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(prop.result.summary)

                        Spacer(modifier = Modifier.height(16.dp))
                        Text("5-STEP TRACE ENGINE LOGS", fontWeight = FontWeight.Bold)
                        prop.result.traceSteps.forEach { step ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .border(1.dp, NeoInkBlack, RoundedCornerShape(4.dp))
                                    .background(NeoYellow.copy(alpha = 0.3f))
                                    .padding(8.dp)
                            ) {
                                Text("#${step.stepNumber} ${step.name}: ", fontWeight = FontWeight.Bold)
                                Text(step.detail, style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text("CANDIDATE RECOMMENDATIONS", fontWeight = FontWeight.Bold)

                        prop.result.candidateScores.forEach { score ->
                            NeoCard(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                backgroundColor = MaterialTheme.colorScheme.surface
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(score.candidate.name, fontWeight = FontWeight.Bold)
                                        Text("Score: ${(score.totalScore * 100).toInt()}%", fontWeight = FontWeight.Black, color = NeoPurple)
                                    }
                                    Text(score.candidate.headline, style = MaterialTheme.typography.bodySmall)
                                    Text(score.reasoning, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        if (prop.status == "pending") {
                            Text("APPROVAL GATE REQUIRED", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                NeoButton(
                                    onClick = { viewModel.decideProposal(prop.id, true) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = "Approve")
                                    Text(" APPROVE")
                                }

                                NeoButton(
                                    onClick = { viewModel.decideProposal(prop.id, false) },
                                    backgroundColor = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Reject")
                                    Text(" REJECT")
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text("REDRAFT PROPOSAL", fontWeight = FontWeight.Bold)
                        NeoTextField(
                            value = feedbackInput,
                            onValueChange = { feedbackInput = it },
                            placeholder = "Provide feedback to refine proposal..."
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        NeoButton(
                            onClick = {
                                if (feedbackInput.isNotBlank()) {
                                    viewModel.redraftProposal(prop.id, feedbackInput)
                                    feedbackInput = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("REDRAFT & RESCORE")
                        }
                    }
                }
            }
        }
    }
}

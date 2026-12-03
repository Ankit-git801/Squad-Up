package app.squadup.modules.ai

import app.squadup.config.AppProperties
import app.squadup.modules.users.UserProfileDto
import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.models.messages.MessageCreateParams
import com.anthropic.models.messages.OutputConfig
import com.anthropic.models.messages.StopReason
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.stereotype.Service
import org.springframework.web.client.RestTemplate
import java.time.Duration
import java.util.UUID

/**
 * Scores candidates for a squad goal.
 *
 * The numeric score always comes from the deterministic, explainable heuristic below (skill overlap 0.5,
 * experience 0.2, availability 0.2, interests 0.1) so rankings are stable and testable. When an LLM key is
 * configured, the LLM receives the goal plus a compact profile of each candidate and writes a short,
 * candidate-specific justification; any LLM failure silently falls back to heuristic reasoning.
 */
@Service
class AiLlmClient(
    private val properties: AppProperties,
    private val mapper: ObjectMapper,
) {
    private val log = LoggerFactory.getLogger(AiLlmClient::class.java)

    private val restTemplate: RestTemplate by lazy {
        val factory = SimpleClientHttpRequestFactory().apply {
            setConnectTimeout(properties.llm.timeoutMs.toInt())
            setReadTimeout(properties.llm.timeoutMs.toInt())
        }
        RestTemplate(factory)
    }

    private val anthropic: AnthropicClient? by lazy {
        val key = properties.llm.anthropicApiKey
        if (key.isBlank()) {
            null
        } else {
            AnthropicOkHttpClient.builder()
                .apiKey(key)
                .timeout(Duration.ofMillis(properties.llm.timeoutMs))
                .maxRetries(1)
                .build()
        }
    }

    fun evaluateCandidates(
        goal: String,
        targetSkills: List<String>,
        candidates: List<UserProfileDto>,
    ): Pair<String, List<CandidateScoreDto>> {
        val (_, scored) = computeDeterministicScoring(goal, targetSkills, candidates)
        if (scored.isEmpty()) return Pair(HEURISTIC, scored)

        // Only the top candidates are sent to the LLM to keep prompts small and fast.
        val top = scored.take(MAX_LLM_CANDIDATES)
        val prompt = buildPrompt(goal, targetSkills, top)

        val available = buildList {
            if (properties.llm.geminiApiKey.isNotBlank()) add("gemini")
            if (properties.llm.groqApiKey.isNotBlank()) add("groq")
            if (properties.llm.xaiApiKey.isNotBlank()) add("xai")
            if (anthropic != null) add("anthropic")
        }
        // The configured provider goes first; the others act as fallbacks.
        val preferred = properties.llm.provider.lowercase()
        val providers = available.sortedBy { if (it == preferred) 0 else 1 }

        // Each provider gets two attempts: free tiers (e.g. Gemini) intermittently return 429/503 "overloaded".
        for (provider in providers.flatMap { listOf(it, it) }) {
            val raw = runCatching {
                when (provider) {
                    "gemini" -> callGemini(prompt)
                    "groq" -> callOpenAiCompatible(
                        "https://api.groq.com/openai/v1/chat/completions",
                        properties.llm.groqApiKey,
                        properties.llm.model.ifBlank { "llama-3.3-70b-versatile" },
                        prompt,
                    )
                    "xai" -> callOpenAiCompatible(
                        "https://api.x.ai/v1/chat/completions",
                        properties.llm.xaiApiKey,
                        properties.llm.xaiModel.ifBlank { "grok-3-mini" },
                        prompt,
                    )
                    else -> callAnthropic(prompt)
                }
            }.onFailure { log.warn("LLM provider {} failed: {}", provider, it.message) }.getOrNull()

            val reasons = raw?.let { parseReasons(it) }.orEmpty()
            if (reasons.isNotEmpty()) {
                val merged = scored.map { s ->
                    reasons[s.candidate.id]?.let { s.copy(reasoning = it) } ?: s
                }
                return Pair(provider, merged)
            }
        }

        if (providers.isEmpty()) log.debug("No LLM key configured; using heuristic reasoning")
        return Pair(HEURISTIC, scored)
    }

    private fun buildPrompt(goal: String, targetSkills: List<String>, top: List<CandidateScoreDto>): String {
        val profiles = top.joinToString("\n") { s ->
            val c = s.candidate
            val skills = c.skills.joinToString(", ") { "${it.name} (${it.level}/5)" }.ifBlank { "none listed" }
            "- id=${c.id} | ${c.name} | ${c.headline.ifBlank { "no headline" }} | experience ${c.experienceLevel}/5 | " +
                "skills: $skills | interests: ${c.interests.joinToString(", ").ifBlank { "none" }} | " +
                "free slots/week: ${c.availability.size} | score ${s.totalScore}"
        }
        return """
            A student is assembling a project squad.
            Goal: ${goal.take(500)}
            Skills needed: ${targetSkills.joinToString(", ").ifBlank { "not specified" }}

            Candidates (already ranked by a scoring model):
            $profiles

            For every candidate, write one or two sentences (max 40 words) explaining concretely why they would or
            would not fit this goal, referring to their actual skills, experience and availability.
            Reply with only a JSON object of the form {"reasons":[{"id":"<candidate id>","reason":"<text>"}]}.
        """.trimIndent()
    }

    private fun callGemini(prompt: String): String {
        val headers = HttpHeaders().apply {
            contentType = MediaType.APPLICATION_JSON
            set("x-goog-api-key", properties.llm.geminiApiKey)
        }
        val body = mapOf(
            "systemInstruction" to mapOf("parts" to listOf(mapOf("text" to SYSTEM_PROMPT))),
            "contents" to listOf(mapOf("role" to "user", "parts" to listOf(mapOf("text" to prompt)))),
            "generationConfig" to mapOf("temperature" to 0.2, "responseMimeType" to "application/json"),
        )
        val model = properties.llm.geminiModel.ifBlank { "gemini-flash-lite-latest" }
        val res = restTemplate.postForObject(
            "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent",
            HttpEntity(body, headers),
            JsonNode::class.java,
        )
        return res?.path("candidates")?.path(0)?.path("content")?.path("parts")
            ?.joinToString("") { it.path("text").asText() }.orEmpty()
    }

    /** Groq and xAI (Grok) both expose the OpenAI chat-completions API. */
    private fun callOpenAiCompatible(url: String, apiKey: String, model: String, prompt: String): String {
        val headers = HttpHeaders().apply {
            contentType = MediaType.APPLICATION_JSON
            setBearerAuth(apiKey)
        }
        val body = mapOf(
            "model" to model,
            "messages" to listOf(
                mapOf("role" to "system", "content" to SYSTEM_PROMPT),
                mapOf("role" to "user", "content" to prompt),
            ),
            "temperature" to 0.2,
            "response_format" to mapOf("type" to "json_object"),
        )
        val res = restTemplate.postForObject(url, HttpEntity(body, headers), JsonNode::class.java)
        return res?.path("choices")?.path(0)?.path("message")?.path("content")?.asText().orEmpty()
    }

    private fun callAnthropic(prompt: String): String {
        val client = anthropic ?: return ""
        val params = MessageCreateParams.builder()
            .model(properties.llm.anthropicModel.ifBlank { "claude-opus-5-5" })
            .maxTokens(4000L)
            .system(SYSTEM_PROMPT)
            // Short, well-specified writing task: low effort keeps latency and cost down.
            .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build())
            .addUserMessage(prompt)
            .build()
        val response = client.messages().create(params)
        if (response.stopReason().orElse(null) == StopReason.REFUSAL) {
            log.warn("Anthropic declined the concierge request; using heuristic reasoning")
            return ""
        }
        return response.content().mapNotNull { block -> block.text().orElse(null)?.text() }.joinToString("")
    }

    /** Extracts `{id -> reason}` from the model output, tolerating surrounding prose or code fences. */
    internal fun parseReasons(raw: String): Map<UUID, String> {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) return emptyMap()
        return runCatching {
            val root = mapper.readTree(raw.substring(start, end + 1))
            root.path("reasons").mapNotNull { node ->
                val id = runCatching { UUID.fromString(node.path("id").asText()) }.getOrNull()
                val reason = node.path("reason").asText().trim().take(400)
                if (id != null && reason.isNotEmpty()) id to reason else null
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    fun computeDeterministicScoring(
        goal: String,
        targetSkills: List<String>,
        candidates: List<UserProfileDto>,
    ): Pair<String, List<CandidateScoreDto>> {
        val wantedSkills = targetSkills.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()

        val scoredCandidates = candidates.map { candidate ->
            val userSkills = candidate.skills.associateBy { it.name.lowercase() }
            val matched = wantedSkills.mapNotNull { userSkills[it] }

            // 1. Skill overlap (weight 0.5) — coverage of the requested skills, nudged by proficiency.
            val skillScore = if (wantedSkills.isEmpty()) {
                0.6
            } else {
                val coverage = matched.size.toDouble() / wantedSkills.size
                val proficiency = if (matched.isEmpty()) 0.0 else matched.map { it.level }.average() / 5.0
                (coverage * 0.8 + proficiency * 0.2 * coverage).coerceIn(0.0, 1.0)
            }

            // 2. Experience (weight 0.2)
            val expScore = (candidate.experienceLevel.toDouble() / 5.0).coerceIn(0.2, 1.0)

            // 3. Availability (weight 0.2) — 10+ free slots a week counts as fully available.
            val availScore = (candidate.availability.size.toDouble() / 10.0).coerceIn(0.1, 1.0)

            // 4. Interests (weight 0.1)
            val interestScore = if (candidate.interests.isNotEmpty()) 0.9 else 0.5

            val total = (skillScore * 0.5) + (expScore * 0.2) + (availScore * 0.2) + (interestScore * 0.1)

            val missing = wantedSkills.filter { it !in userSkills }
            val reasoning = buildString {
                append("Matches ${matched.size}/${wantedSkills.size} requested skills")
                if (matched.isNotEmpty()) append(" (${matched.joinToString(", ") { it.name }})")
                append(", experience ${candidate.experienceLevel}/5, ${candidate.availability.size} free slots a week.")
                if (missing.isNotEmpty() && missing.size < wantedSkills.size) {
                    append(" Missing: ${missing.joinToString(", ")}.")
                }
            }

            CandidateScoreDto(
                candidate = candidate,
                totalScore = round2(total),
                skillOverlapScore = round2(skillScore),
                experienceMatchScore = round2(expScore),
                availabilityScore = round2(availScore),
                interestsScore = round2(interestScore),
                reasoning = reasoning,
            )
        }.sortedByDescending { it.totalScore }

        return Pair(HEURISTIC, scoredCandidates)
    }

    private fun round2(v: Double): Double = Math.round(v * 100) / 100.0

    companion object {
        const val HEURISTIC = "heuristic-fallback"
        private const val MAX_LLM_CANDIDATES = 8
        private const val SYSTEM_PROMPT =
            "You are the AI Concierge for Squad-Up, an app where students form project teams. " +
                "You explain candidate fit honestly and specifically. Output valid JSON only."
    }
}

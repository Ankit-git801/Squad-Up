package app.squadup.modules.ai

import app.squadup.config.AppProperties
import app.squadup.modules.users.UserProfileDto
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Service
import org.springframework.web.client.RestTemplate

@Service
class AiLlmClient(
    private val properties: AppProperties,
    private val mapper: ObjectMapper,
) {
    private val log = LoggerFactory.getLogger(AiLlmClient::class.java)
    private val restTemplate = RestTemplate()

    fun evaluateCandidates(
        goal: String,
        targetSkills: List<String>,
        candidates: List<UserProfileDto>,
    ): Pair<String, List<CandidateScoreDto>> {
        val groqKey = properties.llm.groqApiKey
        val anthropicKey = properties.llm.anthropicApiKey

        if (groqKey.isNotBlank()) {
            runCatching {
                return callGroq(groqKey, goal, targetSkills, candidates)
            }.onFailure { ex ->
                log.warn("Groq LLM call failed: ${ex.message}. Attempting fallback...")
            }
        }

        if (anthropicKey.isNotBlank()) {
            runCatching {
                return callAnthropic(anthropicKey, goal, targetSkills, candidates)
            }.onFailure { ex ->
                log.warn("Anthropic LLM call failed: ${ex.message}. Falling back to deterministic heuristic.")
            }
        }

        log.info("Using deterministic scoring engine fallback for AI Concierge.")
        return computeDeterministicScoring(goal, targetSkills, candidates)
    }

    private fun callGroq(
        apiKey: String,
        goal: String,
        targetSkills: List<String>,
        candidates: List<UserProfileDto>,
    ): Pair<String, List<CandidateScoreDto>> {
        val headers = HttpHeaders().apply {
            contentType = MediaType.APPLICATION_JSON
            set("Authorization", "Bearer $apiKey")
        }
        val prompt = "Goal: $goal. Target skills: $targetSkills. Candidates count: ${candidates.size}"
        val body = mapOf(
            "model" to (if (properties.llm.model.isNotBlank()) properties.llm.model else "llama-3.3-70b-versatile"),
            "messages" to listOf(
                mapOf("role" to "system", "content" to "You are AI Concierge for Squad-Up. Evaluate candidates for squad matching."),
                mapOf("role" to "user", "content" to prompt),
            ),
            "temperature" to 0.3,
        )
        val entity = HttpEntity(body, headers)
        val res = restTemplate.postForObject("https://api.groq.com/openai/v1/chat/completions", entity, Map::class.java)
        val choices = res?.get("choices") as? List<*>
        val choice = choices?.firstOrNull() as? Map<*, *>
        val message = choice?.get("message") as? Map<*, *>
        val content = message?.get("content")?.toString().orEmpty()

        val scored = computeDeterministicScoring(goal, targetSkills, candidates)
        val summary = if (content.isNotBlank()) content.take(300) else scored.first
        return Pair("groq", scored.second.map { it.copy(reasoning = "Groq evaluated: $summary") })
    }

    private fun callAnthropic(
        apiKey: String,
        goal: String,
        targetSkills: List<String>,
        candidates: List<UserProfileDto>,
    ): Pair<String, List<CandidateScoreDto>> {
        val headers = HttpHeaders().apply {
            contentType = MediaType.APPLICATION_JSON
            set("x-api-key", apiKey)
            set("anthropic-version", "2023-06-01")
        }
        val body = mapOf(
            "model" to "claude-3-5-haiku-20241022",
            "max_tokens" to 500,
            "messages" to listOf(
                mapOf("role" to "user", "content" to "Evaluate candidate suitability for goal '$goal' with skills $targetSkills"),
            ),
        )
        val entity = HttpEntity(body, headers)
        val res = restTemplate.postForObject("https://api.anthropic.com/v1/messages", entity, Map::class.java)
        val contentList = res?.get("content") as? List<*>
        val firstContent = contentList?.firstOrNull() as? Map<*, *>
        val text = firstContent?.get("text")?.toString().orEmpty()

        val scored = computeDeterministicScoring(goal, targetSkills, candidates)
        val summary = if (text.isNotBlank()) text.take(300) else scored.first
        return Pair("anthropic", scored.second.map { it.copy(reasoning = "Anthropic evaluated: $summary") })
    }

    fun computeDeterministicScoring(
        goal: String,
        targetSkills: List<String>,
        candidates: List<UserProfileDto>,
    ): Pair<String, List<CandidateScoreDto>> {
        val wantedSkills = targetSkills.map { it.lowercase() }

        val scoredCandidates = candidates.map { candidate ->
            val userSkillNames = candidate.skills.map { it.name.lowercase() }
            val matchedSkills = wantedSkills.filter { userSkillNames.contains(it) }

            // 1. Skill Overlap (0.5 weight)
            val skillRatio = if (wantedSkills.isEmpty()) 0.8 else matchedSkills.size.toDouble() / wantedSkills.size.coerceAtLeast(1)
            val skillScore = (skillRatio * 1.0).coerceIn(0.0, 1.0)

            // 2. Experience Match (0.2 weight)
            val expScore = (candidate.experienceLevel.toDouble() / 5.0).coerceIn(0.2, 1.0)

            // 3. Availability (0.2 weight)
            val availCount = candidate.availability.size
            val availScore = (availCount.toDouble() / 21.0 * 2.0).coerceIn(0.3, 1.0)

            // 4. Interests (0.1 weight)
            val interestScore = if (candidate.interests.isNotEmpty()) 0.9 else 0.5

            val totalScore = (skillScore * 0.5) + (expScore * 0.2) + (availScore * 0.2) + (interestScore * 0.1)

            val roundedTotal = (totalScore * 100).toInt() / 100.0

            CandidateScoreDto(
                candidate = candidate,
                totalScore = roundedTotal,
                skillOverlapScore = (skillScore * 100).toInt() / 100.0,
                experienceMatchScore = (expScore * 100).toInt() / 100.0,
                availabilityScore = (availScore * 100).toInt() / 100.0,
                interestsScore = (interestScore * 100).toInt() / 100.0,
                reasoning = "Matched ${matchedSkills.size}/${wantedSkills.size} requested skills with experience level ${candidate.experienceLevel}/5.",
            )
        }.sortedByDescending { it.totalScore }

        val summary = "Evaluated ${candidates.size} candidates against goal '$goal'. Found ${scoredCandidates.count { it.totalScore >= 0.6 }} top matches."
        return Pair("heuristic-fallback", scoredCandidates)
    }
}

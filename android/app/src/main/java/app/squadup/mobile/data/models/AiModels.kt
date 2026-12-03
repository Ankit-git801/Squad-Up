package app.squadup.mobile.data.models

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

@JsonIgnoreProperties(ignoreUnknown = true)
data class TraceStep(
    val stepNumber: Int = 1,
    val name: String = "",
    val detail: String = "",
    val durationMs: Long = 0,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class CandidateScoreDto(
    val candidate: UserProfileDto = UserProfileDto(),
    val totalScore: Double = 0.0,
    val skillOverlapScore: Double = 0.0,
    val experienceMatchScore: Double = 0.0,
    val availabilityScore: Double = 0.0,
    val interestsScore: Double = 0.0,
    val reasoning: String = "",
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class ProposalResult(
    val summary: String = "",
    val candidateScores: List<CandidateScoreDto> = emptyList(),
    val traceSteps: List<TraceStep> = emptyList(),
    val llmProviderUsed: String = "",
    val targetSkills: List<String> = emptyList(),
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class AgentProposalDto(
    val id: String = "",
    val userId: String = "",
    val projectId: String? = null,
    val goal: String = "",
    val result: ProposalResult = ProposalResult(),
    val status: String = "pending", // pending, approved, rejected
    val createdAt: String = "",
    val decidedAt: String? = null,
)

data class GenerateProposalRequest(
    val goal: String,
    val projectId: String? = null,
    val targetSkills: List<String> = emptyList(),
)

data class ProposalDecisionRequest(
    val approve: Boolean,
)

data class RedraftProposalRequest(
    val feedback: String,
)

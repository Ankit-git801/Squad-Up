package app.squadup.modules.ai

import app.squadup.modules.users.UserProfileDto
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class TraceStep(
    val stepNumber: Int,
    val name: String,
    val detail: String,
    val durationMs: Long,
)

data class CandidateScoreDto(
    val candidate: UserProfileDto,
    val totalScore: Double,
    val skillOverlapScore: Double, // weight 0.5
    val experienceMatchScore: Double, // weight 0.2
    val availabilityScore: Double, // weight 0.2
    val interestsScore: Double, // weight 0.1
    val reasoning: String,
)

data class ProposalResult(
    val summary: String,
    val candidateScores: List<CandidateScoreDto>,
    val traceSteps: List<TraceStep>,
    val llmProviderUsed: String,
    val targetSkills: List<String> = emptyList(),
)

data class AgentProposalDto(
    val id: UUID,
    val userId: UUID,
    val projectId: UUID?,
    val goal: String,
    val result: ProposalResult,
    val status: String, // pending, approved, rejected
    val createdAt: Instant,
    val decidedAt: Instant?,
)

data class GenerateProposalRequest(
    @field:NotBlank @field:Size(max = 500)
    val goal: String,
    val projectId: UUID? = null,
    @field:Size(max = 15)
    val targetSkills: List<String> = emptyList(),
)

data class ProposalDecisionRequest(
    val approve: Boolean,
)

data class RedraftProposalRequest(
    @field:NotBlank @field:Size(max = 300)
    val feedback: String,
)

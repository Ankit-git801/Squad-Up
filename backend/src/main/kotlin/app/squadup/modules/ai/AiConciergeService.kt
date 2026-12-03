package app.squadup.modules.ai

import app.squadup.config.AppException
import app.squadup.config.RateLimitService
import app.squadup.modules.notifications.CreateNotificationInput
import app.squadup.modules.notifications.NotificationsService
import app.squadup.modules.projects.ProjectsRepository
import app.squadup.modules.users.UsersRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class AiConciergeService(
    private val aiRepo: AiConciergeRepository,
    private val usersRepo: UsersRepository,
    private val projectsRepo: ProjectsRepository,
    private val llmClient: AiLlmClient,
    private val notificationsService: NotificationsService,
    private val rateLimit: RateLimitService,
) {

    /**
     * Runs the 5-step matching pipeline. Intentionally NOT @Transactional: the LLM call can take seconds and
     * must not hold a database connection open. The single insert at the end is atomic on its own.
     */
    fun generateProposal(userId: UUID, input: GenerateProposalRequest): AgentProposalDto {
        rateLimit.checkAgent(userId.toString())
        requireOwnedProject(userId, input.projectId)

        val result = runPipeline(userId, input.goal.trim(), input.projectId, input.targetSkills)
        val proposalId = aiRepo.createProposal(
            userId = userId,
            projectId = input.projectId,
            goal = input.goal.trim(),
            result = result,
        )
        return aiRepo.findProposalById(proposalId)!!
    }

    private fun runPipeline(
        userId: UUID,
        goal: String,
        projectId: UUID?,
        requestedSkills: List<String>,
    ): ProposalResult {
        val traceSteps = mutableListOf<TraceStep>()

        // Step 1: Parse goal & criteria
        val t1 = System.currentTimeMillis()
        val skillsToSearch = requestedSkills.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
            .ifEmpty {
                if (projectId != null) {
                    projectsRepo.findRolesForProject(projectId).filter { !it.filled }.flatMap { it.skills }
                        .distinctBy { it.lowercase() }
                } else {
                    emptyList()
                }
            }
        traceSteps += TraceStep(
            stepNumber = 1,
            name = "Parse Goal & Criteria",
            detail = "Goal: '$goal'. Target skills: ${skillsToSearch.ifEmpty { listOf("any") }.joinToString(", ")}",
            durationMs = System.currentTimeMillis() - t1,
        )

        // Step 2: Query candidate pool (excluding the requester and anyone already on the project team)
        val t2 = System.currentTimeMillis()
        val excluded = buildList {
            add(userId)
            if (projectId != null) {
                projectsRepo.findTeamIdByProjectId(projectId)?.let { addAll(projectsRepo.findActiveMemberIds(it)) }
            }
        }
        val candidates = if (skillsToSearch.isNotEmpty()) {
            usersRepo.findCandidatesBySkills(skillsToSearch, excludeIds = excluded, limit = 20)
        } else {
            usersRepo.search(q = null, skill = null, limit = 30, offset = 0).filter { it.id !in excluded }.take(20)
        }
        traceSteps += TraceStep(
            stepNumber = 2,
            name = "Search Candidate Pool",
            detail = "Found ${candidates.size} candidate profiles (excluded ${excluded.size} existing members)",
            durationMs = System.currentTimeMillis() - t2,
        )

        // Step 3: Scoring + LLM reasoning
        val t3 = System.currentTimeMillis()
        val (providerUsed, candidateScores) = llmClient.evaluateCandidates(goal, skillsToSearch, candidates)
        traceSteps += TraceStep(
            stepNumber = 3,
            name = "Score Candidates ($providerUsed)",
            detail = "Weighted skill overlap 0.5, experience 0.2, availability 0.2, interests 0.1",
            durationMs = System.currentTimeMillis() - t3,
        )

        // Step 4: Rank & summarise
        val t4 = System.currentTimeMillis()
        val qualified = candidateScores.count { it.totalScore >= QUALIFY_THRESHOLD }
        val summary = when {
            candidates.isEmpty() -> "No candidates matched yet. Try fewer or different skills."
            qualified == 0 -> "Analyzed ${candidates.size} candidates; none cleared the ${(QUALIFY_THRESHOLD * 100).toInt()}% fit bar yet."
            else -> "Analyzed ${candidates.size} candidates and found $qualified strong ${if (qualified == 1) "match" else "matches"} for '$goal'."
        }
        traceSteps += TraceStep(
            stepNumber = 4,
            name = "Rank & Summarise",
            detail = "Ranked ${candidateScores.size} candidates; $qualified above threshold",
            durationMs = System.currentTimeMillis() - t4,
        )

        // Step 5: Approval gate
        traceSteps += TraceStep(
            stepNumber = 5,
            name = "Approval Gate",
            detail = if (projectId != null) {
                "Pending your approval. Approving invites the top $MAX_INVITES qualified candidates to the team."
            } else {
                "Pending your approval. Link a project to send team invitations."
            },
            durationMs = 0,
        )

        return ProposalResult(
            summary = summary,
            candidateScores = candidateScores,
            traceSteps = traceSteps,
            llmProviderUsed = providerUsed,
            targetSkills = skillsToSearch,
        )
    }

    @Transactional
    fun decideProposal(userId: UUID, proposalId: UUID, approve: Boolean): AgentProposalDto {
        val proposal = aiRepo.findProposalById(proposalId) ?: throw AppException.notFound("Proposal")
        if (proposal.userId != userId) {
            throw AppException.forbidden("Only the proposal creator can decide it")
        }
        if (proposal.status != "pending") {
            throw AppException.conflict("This proposal was already ${proposal.status}")
        }

        aiRepo.updateProposalStatus(proposalId, if (approve) "approved" else "rejected")

        if (approve && proposal.projectId != null) {
            val project = projectsRepo.findById(proposal.projectId)
            val teamId = projectsRepo.findTeamIdByProjectId(proposal.projectId)
            if (project != null && teamId != null && project.ownerId == userId) {
                proposal.result.candidateScores
                    .filter { it.totalScore >= QUALIFY_THRESHOLD }
                    .filter { projectsRepo.memberStatus(teamId, it.candidate.id) != "active" }
                    .take(MAX_INVITES)
                    .forEach { score ->
                        projectsRepo.addTeamMember(teamId, score.candidate.id, role = "Member", status = "invited")
                        notificationsService.sendNotification(
                            CreateNotificationInput(
                                userId = score.candidate.id,
                                type = "team_invite",
                                title = "You're invited to join ${project.title}",
                                body = "The AI Concierge recommended you for this squad. Open SquadUp to accept or decline.",
                                data = mapOf(
                                    "teamId" to teamId.toString(),
                                    "projectId" to project.id.toString(),
                                    "proposalId" to proposalId.toString(),
                                ),
                            )
                        )
                    }
            }
        }

        return aiRepo.findProposalById(proposalId)!!
    }

    fun redraftProposal(userId: UUID, proposalId: UUID, feedback: String): AgentProposalDto {
        val proposal = aiRepo.findProposalById(proposalId) ?: throw AppException.notFound("Proposal")
        if (proposal.userId != userId) {
            throw AppException.forbidden("Only the proposal creator can redraft it")
        }
        if (proposal.status != "pending") {
            throw AppException.conflict("Only pending proposals can be redrafted")
        }
        rateLimit.checkAgent(userId.toString())

        val baseGoal = proposal.goal.substringBefore(REFINE_MARKER).trim()
        val newGoal = "$baseGoal$REFINE_MARKER${feedback.trim()})"
        val result = runPipeline(userId, newGoal, proposal.projectId, proposal.result.targetSkills)
        aiRepo.updateProposalResult(proposalId, newGoal, result)
        return aiRepo.findProposalById(proposalId)!!
    }

    fun getProposals(userId: UUID): List<AgentProposalDto> =
        aiRepo.findProposalsForUser(userId)

    fun getProposal(userId: UUID, proposalId: UUID): AgentProposalDto {
        val p = aiRepo.findProposalById(proposalId) ?: throw AppException.notFound("Proposal")
        if (p.userId != userId) throw AppException.notFound("Proposal")
        return p
    }

    private fun requireOwnedProject(userId: UUID, projectId: UUID?) {
        if (projectId == null) return
        val project = projectsRepo.findById(projectId) ?: throw AppException.notFound("Project")
        if (project.ownerId != userId) {
            throw AppException.forbidden("You can only run the concierge for projects you own")
        }
    }

    companion object {
        const val QUALIFY_THRESHOLD = 0.5
        const val MAX_INVITES = 3
        private const val REFINE_MARKER = " (refined: "
    }
}

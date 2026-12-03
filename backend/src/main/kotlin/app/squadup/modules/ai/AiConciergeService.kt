package app.squadup.modules.ai

import app.squadup.config.AppException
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
) {

    @Transactional
    fun generateProposal(userId: UUID, input: GenerateProposalRequest): AgentProposalDto {
        val traceSteps = mutableListOf<TraceStep>()

        // Step 1: Parse request goal
        val t1 = System.currentTimeMillis()
        val skillsToSearch = if (input.targetSkills.isNotEmpty()) {
            input.targetSkills
        } else {
            if (input.projectId != null) {
                projectsRepo.findRolesForProject(input.projectId).flatMap { it.skills }
            } else emptyList()
        }
        traceSteps += TraceStep(
            stepNumber = 1,
            name = "Parse Goal & Criteria",
            detail = "Goal: '${input.goal}'. Target skills identified: ${skillsToSearch.ifEmpty { listOf("general") }}",
            durationMs = System.currentTimeMillis() - t1,
        )

        // Step 2: Query candidate pool
        val t2 = System.currentTimeMillis()
        val candidates = if (skillsToSearch.isNotEmpty()) {
            usersRepo.findCandidatesBySkills(skillsToSearch, excludeIds = listOf(userId), limit = 20)
        } else {
            usersRepo.search(q = null, skill = null, limit = 20, offset = 0).filter { it.id != userId }
        }
        traceSteps += TraceStep(
            stepNumber = 2,
            name = "Search Candidate Pool",
            detail = "Found ${candidates.size} potential candidate profiles matching skill criteria",
            durationMs = System.currentTimeMillis() - t2,
        )

        // Step 3: LLM Evaluation & Scoring
        val t3 = System.currentTimeMillis()
        val (providerUsed, candidateScores) = llmClient.evaluateCandidates(
            goal = input.goal,
            targetSkills = skillsToSearch,
            candidates = candidates,
        )
        traceSteps += TraceStep(
            stepNumber = 3,
            name = "LLM Evaluation ($providerUsed)",
            detail = "Processed scoring across skill overlap (0.5), experience (0.2), availability (0.2), interests (0.1)",
            durationMs = System.currentTimeMillis() - t3,
        )

        // Step 4: Generate Proposal Result
        val t4 = System.currentTimeMillis()
        val topCount = candidateScores.count { it.totalScore >= 0.5 }
        val summary = "AI Concierge analyzed ${candidates.size} candidates and identified $topCount qualified squad matches for goal '${input.goal}'."
        traceSteps += TraceStep(
            stepNumber = 4,
            name = "Generate Match Proposal",
            detail = "Ranked ${candidateScores.size} candidate scores with reasoning",
            durationMs = System.currentTimeMillis() - t4,
        )

        // Step 5: Enforce Approval Gate
        val t5 = System.currentTimeMillis()
        traceSteps += TraceStep(
            stepNumber = 5,
            name = "Approval Gate",
            detail = "Proposal created with status 'pending'. User approval required before sending invitations.",
            durationMs = System.currentTimeMillis() - t5,
        )

        val result = ProposalResult(
            summary = summary,
            candidateScores = candidateScores,
            traceSteps = traceSteps,
            llmProviderUsed = providerUsed,
        )

        val proposalId = aiRepo.createProposal(
            userId = userId,
            projectId = input.projectId,
            goal = input.goal.trim(),
            result = result,
        )

        return aiRepo.findProposalById(proposalId)!!
    }

    @Transactional
    fun decideProposal(userId: UUID, proposalId: UUID, approve: Boolean): AgentProposalDto {
        val proposal = aiRepo.findProposalById(proposalId) ?: throw AppException.notFound("Proposal")
        if (proposal.userId != userId) {
            throw AppException.forbidden("Only proposal creator can decide proposal")
        }

        val newStatus = if (approve) "approved" else "rejected"
        aiRepo.updateProposalStatus(proposalId, newStatus)

        if (approve && proposal.projectId != null) {
            val teamId = projectsRepo.findTeamIdByProjectId(proposal.projectId)
            if (teamId != null) {
                proposal.result.candidateScores.take(3).forEach { score ->
                    projectsRepo.addTeamMember(teamId, score.candidate.id, role = "Member", status = "invited")
                    notificationsService.sendNotification(
                        CreateNotificationInput(
                            userId = score.candidate.id,
                            type = "team_invite",
                            title = "Invited to join Squad!",
                            body = "You were recommended by AI Concierge for project team '${proposal.goal}'",
                            data = mapOf("teamId" to teamId.toString(), "proposalId" to proposalId.toString()),
                        )
                    )
                }
            }
        }

        return aiRepo.findProposalById(proposalId)!!
    }

    @Transactional
    fun redraftProposal(userId: UUID, proposalId: UUID, feedback: String): AgentProposalDto {
        val proposal = aiRepo.findProposalById(proposalId) ?: throw AppException.notFound("Proposal")
        if (proposal.userId != userId) {
            throw AppException.forbidden("Only proposal creator can redraft proposal")
        }

        val newGoal = "${proposal.goal} [Refined with feedback: ${feedback.trim()}]"
        val regenerated = generateProposal(
            userId = userId,
            input = GenerateProposalRequest(
                goal = newGoal,
                projectId = proposal.projectId,
            )
        )

        aiRepo.updateProposalResult(proposalId, newGoal, regenerated.result)
        return aiRepo.findProposalById(proposalId)!!
    }

    fun getProposals(userId: UUID): List<AgentProposalDto> =
        aiRepo.findProposalsForUser(userId)

    fun getProposal(userId: UUID, proposalId: UUID): AgentProposalDto {
        val p = aiRepo.findProposalById(proposalId) ?: throw AppException.notFound("Proposal")
        if (p.userId != userId) throw AppException.forbidden("Not owner of proposal")
        return p
    }
}

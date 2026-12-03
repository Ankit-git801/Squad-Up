package app.squadup.modules.teams

import app.squadup.config.AppException
import app.squadup.modules.projects.ProjectsRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class TeamsService(
    private val teamsRepo: TeamsRepository,
    private val projectsRepo: ProjectsRepository,
) {

    fun getMyTeams(userId: UUID): List<TeamDto> =
        teamsRepo.findTeamsForUser(userId)

    fun getTeam(userId: UUID, teamId: UUID): TeamDto {
        val team = teamsRepo.findTeamById(teamId) ?: throw AppException.notFound("Team")
        if (!projectsRepo.isMember(teamId, userId) && !teamsRepo.isTeamOwner(teamId, userId)) {
            throw AppException.forbidden("Not a member of this team")
        }
        return team
    }

    @Transactional
    fun inviteMember(currentUserId: UUID, teamId: UUID, input: InviteMemberRequest): TeamDto {
        if (!teamsRepo.isTeamOwner(teamId, currentUserId)) {
            throw AppException.forbidden("Only team owner can invite members")
        }
        projectsRepo.addTeamMember(teamId, input.userId, role = input.role, status = "invited")
        return teamsRepo.findTeamById(teamId)!!
    }

    @Transactional
    fun respondInvite(currentUserId: UUID, teamId: UUID, accept: Boolean): TeamDto {
        val newStatus = if (accept) "active" else "declined"
        teamsRepo.updateMemberStatus(teamId, currentUserId, newStatus)
        return teamsRepo.findTeamById(teamId)!!
    }

    @Transactional
    fun removeMember(currentUserId: UUID, teamId: UUID, targetUserId: UUID) {
        if (currentUserId != targetUserId && !teamsRepo.isTeamOwner(teamId, currentUserId)) {
            throw AppException.forbidden("Only team owner can remove members")
        }
        teamsRepo.removeMember(teamId, targetUserId)
    }
}

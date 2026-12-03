package app.squadup.modules.teams

import app.squadup.config.AppException
import app.squadup.modules.projects.ProjectsRepository
import app.squadup.modules.users.UsersRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class TeamsService(
    private val teamsRepo: TeamsRepository,
    private val projectsRepo: ProjectsRepository,
    private val usersRepo: UsersRepository,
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
        if (input.userId == currentUserId) {
            throw AppException.badRequest("You are already on this team")
        }
        if (usersRepo.findById(input.userId) == null) {
            throw AppException.notFound("User")
        }
        if (projectsRepo.memberStatus(teamId, input.userId) == "active") {
            throw AppException.conflict("That user is already on this team")
        }
        projectsRepo.addTeamMember(teamId, input.userId, role = input.role, status = "invited")
        return teamsRepo.findTeamById(teamId)!!
    }

    @Transactional
    fun respondInvite(currentUserId: UUID, teamId: UUID, accept: Boolean): TeamDto {
        // Only a pending invitation can be answered; otherwise anyone could flip a declined/removed row to active.
        if (projectsRepo.memberStatus(teamId, currentUserId) != "invited") {
            throw AppException.notFound("Invitation")
        }
        if (accept) {
            val team = teamsRepo.findTeamById(teamId) ?: throw AppException.notFound("Team")
            projectsRepo.lockProjectForUpdate(team.projectId)
            val project = team.project ?: throw AppException.notFound("Project")
            if (project.status == "closed") throw AppException.badRequest("This project is closed")
            if (projectsRepo.countActiveMembers(teamId) >= project.teamSize) {
                throw AppException.conflict("This squad is already full")
            }
        }
        teamsRepo.updateMemberStatus(teamId, currentUserId, if (accept) "active" else "declined")
        if (accept) {
            val team = teamsRepo.findTeamById(teamId)!!
            val project = team.project!!
            if (projectsRepo.countActiveMembers(teamId) >= project.teamSize) {
                projectsRepo.updateProject(project.id, null, null, "full")
            }
        }
        return teamsRepo.findTeamById(teamId)!!
    }

    @Transactional
    fun removeMember(currentUserId: UUID, teamId: UUID, targetUserId: UUID) {
        if (currentUserId != targetUserId && !teamsRepo.isTeamOwner(teamId, currentUserId)) {
            throw AppException.forbidden("Only team owner can remove members")
        }
        if (teamsRepo.isTeamOwner(teamId, targetUserId)) {
            throw AppException.badRequest("The project owner can't leave their own team; delete the project instead")
        }
        teamsRepo.removeMember(teamId, targetUserId)
        // Freeing a seat re-opens a project that was marked full.
        teamsRepo.findTeamById(teamId)?.project?.let { p ->
            if (p.status == "full" && projectsRepo.countActiveMembers(teamId) < p.teamSize) {
                projectsRepo.updateProject(p.id, null, null, "open")
            }
        }
    }
}

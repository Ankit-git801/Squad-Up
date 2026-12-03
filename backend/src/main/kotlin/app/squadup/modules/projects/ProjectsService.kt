package app.squadup.modules.projects

import app.squadup.config.AppException
import app.squadup.lib.Domains
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.SecureRandom
import java.util.UUID

@Service
class ProjectsService(
    private val projectsRepo: ProjectsRepository,
) {
    private val charPool = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val random = SecureRandom()

    private fun generateJoinCode(): String {
        return (1..8)
            .map { random.nextInt(charPool.length) }
            .map(charPool::get)
            .joinToString("")
    }

    @Transactional
    fun createProject(ownerId: UUID, input: CreateProjectRequest): ProjectDto {
        Domains.requireValid(input.domain)
        var joinCode = generateJoinCode()
        while (projectsRepo.findByJoinCode(joinCode) != null) {
            joinCode = generateJoinCode()
        }

        val id = projectsRepo.createProject(
            ownerId = ownerId,
            title = input.title.trim(),
            domain = input.domain,
            description = input.description.trim(),
            teamSize = input.teamSize,
            roles = input.roles,
            joinCode = joinCode,
        )

        return projectsRepo.findById(id)!!
    }

    fun getProject(id: UUID): ProjectDto =
        projectsRepo.findById(id) ?: throw AppException.notFound("Project")

    fun searchProjects(
        domain: String?,
        status: String?,
        q: String?,
        page: Int,
        limit: Int,
    ): List<ProjectDto> = projectsRepo.searchProjects(domain, status, q, limit, (page - 1) * limit)

    @Transactional
    fun updateProject(userId: UUID, projectId: UUID, input: UpdateProjectRequest): ProjectDto {
        val proj = projectsRepo.findById(projectId) ?: throw AppException.notFound("Project")
        if (proj.ownerId != userId) {
            throw AppException.forbidden("Only project owner can edit project")
        }
        if (!projectsRepo.lockProjectForUpdate(projectId)) {
            throw AppException.notFound("Project")
        }
        projectsRepo.updateProject(projectId, input.title, input.description, input.status)
        return projectsRepo.findById(projectId)!!
    }

    @Transactional
    fun deleteProject(userId: UUID, projectId: UUID) {
        val proj = projectsRepo.findById(projectId) ?: throw AppException.notFound("Project")
        if (proj.ownerId != userId) {
            throw AppException.forbidden("Only project owner can delete project")
        }
        projectsRepo.deleteProject(projectId)
    }

    @Transactional
    fun joinProject(userId: UUID, projectId: UUID): JoinProjectResponse {
        if (!projectsRepo.lockProjectForUpdate(projectId)) {
            throw AppException.notFound("Project")
        }
        val proj = projectsRepo.findById(projectId) ?: throw AppException.notFound("Project")
        if (proj.status == "closed") {
            throw AppException.badRequest("This project is closed for new members")
        }

        val teamId = projectsRepo.findTeamIdByProjectId(projectId)
            ?: throw AppException.notFound("Team for project")

        if (projectsRepo.isMember(teamId, userId)) {
            return JoinProjectResponse(
                projectId = projectId,
                teamId = teamId,
                status = "active",
                message = "You are already a member of this project team",
            )
        }

        projectsRepo.addTeamMember(teamId, userId, role = "Member", status = "active")

        return JoinProjectResponse(
            projectId = projectId,
            teamId = teamId,
            status = "active",
            message = "Successfully joined project team",
        )
    }

    @Transactional
    fun joinByCode(userId: UUID, code: String): JoinProjectResponse {
        val proj = projectsRepo.findByJoinCode(code)
            ?: throw AppException.notFound("Project with code $code")
        return joinProject(userId, proj.id)
    }
}

package app.squadup.modules.projects

import app.squadup.config.AppException
import app.squadup.lib.Domains
import app.squadup.modules.notifications.CreateNotificationInput
import app.squadup.modules.notifications.NotificationsService
import app.squadup.modules.users.UsersRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.SecureRandom
import java.util.UUID

@Service
class ProjectsService(
    private val projectsRepo: ProjectsRepository,
    private val usersRepo: UsersRepository,
    private val notificationsService: NotificationsService,
) {
    private val charPool = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val random = SecureRandom()

    private fun generateJoinCode(): String =
        (1..8).map { charPool[random.nextInt(charPool.length)] }.joinToString("")

    /**
     * The join code acts as an invite secret, so only members of the team see it.
     * Also marks whether the viewer is already on the team so clients can render "Joined" vs "Join".
     */
    private fun forViewer(viewerId: UUID, projects: List<ProjectDto>): List<ProjectDto> {
        val memberOf = projectsRepo.memberProjectIds(viewerId, projects.map { it.id })
        return projects.map { p ->
            val member = p.ownerId == viewerId || p.id in memberOf
            p.copy(joinCode = if (member) p.joinCode else null, viewerIsMember = member)
        }
    }

    private fun forViewer(viewerId: UUID, project: ProjectDto): ProjectDto = forViewer(viewerId, listOf(project)).first()

    @Transactional
    fun createProject(ownerId: UUID, input: CreateProjectRequest): ProjectDto {
        Domains.requireValid(input.domain)
        val roles = input.roles.map { r ->
            RoleInput(
                role = r.role.trim(),
                skills = r.skills.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() },
            )
        }
        if (roles.any { it.role.isBlank() || it.skills.isEmpty() }) {
            throw AppException.badRequest("Every role needs a name and at least one skill")
        }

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
            roles = roles,
            joinCode = joinCode,
        )

        return forViewer(ownerId, projectsRepo.findById(id)!!)
    }

    fun getProject(viewerId: UUID, id: UUID): ProjectDto =
        forViewer(viewerId, projectsRepo.findById(id) ?: throw AppException.notFound("Project"))

    fun searchProjects(
        viewerId: UUID,
        domain: String?,
        status: String?,
        q: String?,
        page: Int,
        limit: Int,
    ): List<ProjectDto> {
        val safePage = page.coerceAtLeast(1)
        val safeLimit = limit.coerceIn(1, MAX_PAGE_SIZE)
        val rows = projectsRepo.searchProjects(domain, status, q, safeLimit, (safePage - 1) * safeLimit)
        return forViewer(viewerId, rows)
    }

    fun projectsOwnedBy(userId: UUID): List<ProjectDto> = forViewer(userId, projectsRepo.findByOwner(userId))

    @Transactional
    fun updateProject(userId: UUID, projectId: UUID, input: UpdateProjectRequest): ProjectDto {
        if (!projectsRepo.lockProjectForUpdate(projectId)) {
            throw AppException.notFound("Project")
        }
        val proj = projectsRepo.findById(projectId) ?: throw AppException.notFound("Project")
        if (proj.ownerId != userId) {
            throw AppException.forbidden("Only the project owner can edit this project")
        }
        if (input.title != null && input.title.isBlank()) {
            throw AppException.badRequest("Title cannot be blank")
        }
        projectsRepo.updateProject(projectId, input.title, input.description, input.status)
        return forViewer(userId, projectsRepo.findById(projectId)!!)
    }

    @Transactional
    fun deleteProject(userId: UUID, projectId: UUID) {
        val proj = projectsRepo.findById(projectId) ?: throw AppException.notFound("Project")
        if (proj.ownerId != userId) {
            throw AppException.forbidden("Only the project owner can delete this project")
        }
        projectsRepo.deleteProject(projectId)
    }

    @Transactional
    fun joinProject(userId: UUID, projectId: UUID): JoinProjectResponse {
        // Row lock serialises concurrent joins so team capacity can't be exceeded.
        if (!projectsRepo.lockProjectForUpdate(projectId)) {
            throw AppException.notFound("Project")
        }
        val proj = projectsRepo.findById(projectId) ?: throw AppException.notFound("Project")
        val teamId = projectsRepo.findTeamIdByProjectId(projectId)
            ?: throw AppException.notFound("Team for project")

        if (projectsRepo.isMember(teamId, userId)) {
            return JoinProjectResponse(
                projectId = projectId,
                teamId = teamId,
                status = "active",
                message = "You're already on this squad",
            )
        }
        if (proj.status == "closed") {
            throw AppException.badRequest("This project is closed to new members")
        }
        val activeCount = projectsRepo.countActiveMembers(teamId)
        if (proj.status == "full" || activeCount >= proj.teamSize) {
            throw AppException.conflict("This squad is already full")
        }

        projectsRepo.addTeamMember(teamId, userId, role = "Member", status = "active")
        if (activeCount + 1 >= proj.teamSize) {
            projectsRepo.updateProject(projectId, null, null, "full")
        }

        val joiner = usersRepo.findById(userId)
        if (proj.ownerId != userId) {
            notificationsService.sendNotification(
                CreateNotificationInput(
                    userId = proj.ownerId,
                    type = "member_joined",
                    title = "${joiner?.name ?: "Someone"} joined ${proj.title}",
                    body = "Your squad now has ${activeCount + 1}/${proj.teamSize} members.",
                    data = mapOf("projectId" to projectId.toString(), "teamId" to teamId.toString()),
                )
            )
        }

        return JoinProjectResponse(
            projectId = projectId,
            teamId = teamId,
            status = "active",
            message = "Welcome to the squad! You've joined ${proj.title}.",
        )
    }

    @Transactional
    fun joinByCode(userId: UUID, code: String): JoinProjectResponse {
        val normalized = code.trim().uppercase()
        if (normalized.length !in 4..16) throw AppException.badRequest("That join code doesn't look right")
        val proj = projectsRepo.findByJoinCode(normalized)
            ?: throw AppException.notFound("Project with that join code")
        return joinProject(userId, proj.id)
    }

    companion object {
        const val MAX_PAGE_SIZE = 50
    }
}

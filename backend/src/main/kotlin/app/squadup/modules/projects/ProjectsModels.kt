package app.squadup.modules.projects

import app.squadup.modules.users.UserProfileDto
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class ProjectRoleDto(
    val id: UUID,
    val role: String,
    val skills: List<String>,
    val filled: Boolean,
)

data class ProjectDto(
    val id: UUID,
    val ownerId: UUID,
    val title: String,
    val domain: String,
    val description: String,
    val status: String, // open, full, closed
    val teamSize: Int,
    val roles: List<ProjectRoleDto>,
    val owner: UserProfileDto? = null,
    val joinCode: String? = null,
    val createdAt: Instant,
    /** Number of active team members (including the owner). */
    val memberCount: Int = 0,
    /** Whether the requesting user is an active member of this project's team. */
    val viewerIsMember: Boolean = false,
)

data class RoleInput(
    @field:NotBlank @field:Size(max = 60)
    val role: String,
    @field:NotEmpty @field:Size(max = 15)
    val skills: List<String>,
)

data class CreateProjectRequest(
    @field:NotBlank @field:Size(min = 3, max = 100)
    val title: String,
    @field:NotBlank
    val domain: String,
    @field:Size(max = 2000)
    val description: String = "",
    @field:Min(2) @field:Max(10)
    val teamSize: Int = 4,
    @field:Valid @field:NotEmpty @field:Size(max = 10)
    val roles: List<RoleInput>,
)

data class UpdateProjectRequest(
    @field:Size(min = 3, max = 100)
    val title: String? = null,
    @field:Size(max = 2000)
    val description: String? = null,
    @field:Pattern(regexp = "open|full|closed", message = "must be open, full or closed")
    val status: String? = null,
)

data class JoinProjectResponse(
    val projectId: UUID,
    val teamId: UUID,
    val status: String,
    val message: String,
)

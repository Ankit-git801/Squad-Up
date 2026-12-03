package app.squadup.modules.teams

import app.squadup.modules.projects.ProjectDto
import app.squadup.modules.users.UserProfileDto
import jakarta.validation.constraints.NotBlank
import java.time.Instant
import java.util.UUID

data class TeamMemberDto(
    val userId: UUID,
    val role: String,
    val status: String, // active, invited, requested, declined
    val user: UserProfileDto? = null,
    val createdAt: Instant,
)

data class TeamDto(
    val id: UUID,
    val projectId: UUID,
    val joinCode: String,
    val project: ProjectDto? = null,
    val workspaceId: UUID? = null,
    val members: List<TeamMemberDto>,
    val createdAt: Instant,
)

data class InviteMemberRequest(
    val userId: UUID,
    @field:NotBlank
    val role: String = "Member",
)

data class RespondInviteRequest(
    val accept: Boolean,
)

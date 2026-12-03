package app.squadup.mobile.data.models

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

@JsonIgnoreProperties(ignoreUnknown = true)
data class TeamMemberDto(
    val userId: String = "",
    val role: String = "Member",
    val status: String = "active",
    val user: UserProfileDto? = null,
    val createdAt: String = "",
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class TeamDto(
    val id: String = "",
    val projectId: String = "",
    val joinCode: String = "",
    val project: ProjectDto? = null,
    val workspaceId: String? = null,
    val members: List<TeamMemberDto> = emptyList(),
    val createdAt: String = "",
)

data class RespondInviteRequest(
    val accept: Boolean,
)

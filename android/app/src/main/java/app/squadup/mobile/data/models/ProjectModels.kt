package app.squadup.mobile.data.models

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

@JsonIgnoreProperties(ignoreUnknown = true)
data class ProjectRoleDto(
    val id: String = "",
    val role: String = "",
    val skills: List<String> = emptyList(),
    val filled: Boolean = false,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class ProjectDto(
    val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val domain: String = "",
    val description: String = "",
    val status: String = "open",
    val teamSize: Int = 4,
    val roles: List<ProjectRoleDto> = emptyList(),
    val owner: UserProfileDto? = null,
    val joinCode: String? = null,
    val createdAt: String = "",
    val memberCount: Int = 0,
    val viewerIsMember: Boolean = false,
)

data class UpdateProjectRequest(
    val title: String? = null,
    val description: String? = null,
    val status: String? = null,
)

data class RoleInput(
    val role: String,
    val skills: List<String>,
)

data class CreateProjectRequest(
    val title: String,
    val domain: String,
    val description: String = "",
    val teamSize: Int = 4,
    val roles: List<RoleInput>,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class JoinProjectResponse(
    val projectId: String = "",
    val teamId: String = "",
    val status: String = "",
    val message: String = "",
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class PagedProjectsResponse(
    val items: List<ProjectDto> = emptyList(),
    val page: Int = 1,
    val limit: Int = 20,
    val hasMore: Boolean = false,
)

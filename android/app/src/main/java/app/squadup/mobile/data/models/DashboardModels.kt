package app.squadup.mobile.data.models

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

@JsonIgnoreProperties(ignoreUnknown = true)
data class DashboardSummaryDto(
    val profile: UserProfileDto = UserProfileDto(),
    val myProjects: List<ProjectDto> = emptyList(),
    val myTeams: List<TeamDto> = emptyList(),
    val recentNotifications: List<NotificationDto> = emptyList(),
    val unreadNotificationsCount: Int = 0,
)

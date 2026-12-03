package app.squadup.modules.dashboard

import app.squadup.modules.notifications.NotificationDto
import app.squadup.modules.projects.ProjectDto
import app.squadup.modules.teams.TeamDto
import app.squadup.modules.users.UserProfileDto

data class DashboardSummaryDto(
    val profile: UserProfileDto,
    val myProjects: List<ProjectDto>,
    val myTeams: List<TeamDto>,
    val recentNotifications: List<NotificationDto>,
    val unreadNotificationsCount: Int,
)

package app.squadup.modules.dashboard

import app.squadup.modules.notifications.NotificationsService
import app.squadup.modules.projects.ProjectsService
import app.squadup.modules.teams.TeamsService
import app.squadup.modules.users.UsersService
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class DashboardService(
    private val usersService: UsersService,
    private val projectsService: ProjectsService,
    private val teamsService: TeamsService,
    private val notificationsService: NotificationsService,
) {

    fun getDashboard(userId: UUID): DashboardSummaryDto {
        val profile = usersService.getSelf(userId)
        val myProjects = projectsService.searchProjects(domain = null, status = null, q = null, page = 1, limit = 50)
            .filter { it.ownerId == userId }
        val myTeams = teamsService.getMyTeams(userId)
        val notifications = notificationsService.getNotifications(userId, since = null, limit = 5)
        val unreadCount = notificationsService.getUnreadCount(userId)

        return DashboardSummaryDto(
            profile = profile,
            myProjects = myProjects,
            myTeams = myTeams,
            recentNotifications = notifications,
            unreadNotificationsCount = unreadCount,
        )
    }
}

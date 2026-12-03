package app.squadup.modules.dashboard

import app.squadup.config.currentUserId
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class DashboardController(
    private val dashboardService: DashboardService,
) {

    @GetMapping("/dashboard")
    fun getDashboard(): DashboardSummaryDto =
        dashboardService.getDashboard(currentUserId())
}

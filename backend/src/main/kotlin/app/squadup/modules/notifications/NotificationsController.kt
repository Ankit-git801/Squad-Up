package app.squadup.modules.notifications

import app.squadup.config.currentUserId
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.Instant
import java.util.UUID

@RestController
class NotificationsController(
    private val notificationsService: NotificationsService,
) {

    @GetMapping("/notifications")
    fun getNotifications(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) since: Instant?,
        @RequestParam(defaultValue = "20") limit: Int,
    ): List<NotificationDto> =
        notificationsService.getNotifications(currentUserId(), since, limit.coerceIn(1, 100))

    @GetMapping("/notifications/unread-count")
    fun getUnreadCount(): Map<String, Int> =
        mapOf("unreadCount" to notificationsService.getUnreadCount(currentUserId()))

    @PostMapping("/notifications/{id}/read")
    fun markRead(@PathVariable id: UUID) {
        notificationsService.markRead(currentUserId(), id)
    }

    @PostMapping("/notifications/read-all")
    fun markAllRead() {
        notificationsService.markAllRead(currentUserId())
    }
}

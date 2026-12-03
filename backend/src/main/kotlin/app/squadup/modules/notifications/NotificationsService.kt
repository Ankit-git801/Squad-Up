package app.squadup.modules.notifications

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class NotificationsService(
    private val notificationsRepo: NotificationsRepository,
    private val pushService: PushService,
) {

    fun getNotifications(userId: UUID, since: Instant?, limit: Int): List<NotificationDto> =
        notificationsRepo.findForUser(userId, since, limit)

    fun getUnreadCount(userId: UUID): Int =
        notificationsRepo.countUnread(userId)

    @Transactional
    fun markRead(userId: UUID, notificationId: UUID) =
        notificationsRepo.markAsRead(userId, notificationId)

    @Transactional
    fun markAllRead(userId: UUID) =
        notificationsRepo.markAllAsRead(userId)

    @Transactional
    fun sendNotification(input: CreateNotificationInput): NotificationDto {
        val id = notificationsRepo.createNotification(input)
        pushService.sendPushNotification(
            userIds = listOf(input.userId),
            title = input.title,
            body = input.body,
        )
        return notificationsRepo.findForUser(input.userId, null, 1).first { it.id == id }
    }
}

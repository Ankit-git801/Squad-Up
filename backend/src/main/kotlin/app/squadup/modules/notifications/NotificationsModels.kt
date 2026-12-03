package app.squadup.modules.notifications

import java.time.Instant
import java.util.UUID

data class NotificationDto(
    val id: UUID,
    val userId: UUID,
    val type: String,
    val title: String,
    val body: String,
    val data: Map<String, Any>,
    val read: Boolean,
    val createdAt: Instant,
)

data class CreateNotificationInput(
    val userId: UUID,
    val type: String,
    val title: String,
    val body: String,
    val data: Map<String, Any> = emptyMap(),
)

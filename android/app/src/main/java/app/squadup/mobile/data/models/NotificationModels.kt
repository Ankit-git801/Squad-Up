package app.squadup.mobile.data.models

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

@JsonIgnoreProperties(ignoreUnknown = true)
data class NotificationDto(
    val id: String = "",
    val userId: String = "",
    val type: String = "",
    val title: String = "",
    val body: String = "",
    val data: Map<String, Any> = emptyMap(),
    val read: Boolean = false,
    val createdAt: String = "",
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class UnreadCountResponse(
    val unreadCount: Int = 0,
)

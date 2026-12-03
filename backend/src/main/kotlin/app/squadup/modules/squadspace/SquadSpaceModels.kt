package app.squadup.modules.squadspace

import app.squadup.modules.users.UserProfileDto
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class ChannelDto(
    val id: UUID,
    val workspaceId: UUID,
    val name: String,
    val description: String,
    val isDefault: Boolean,
    val createdBy: UUID?,
    val unreadCount: Int = 0,
    val createdAt: Instant,
)

data class WorkspaceDto(
    val id: UUID,
    val teamId: UUID,
    val name: String,
    val description: String,
    val channels: List<ChannelDto>,
    val createdAt: Instant,
)

data class ChannelMessageDto(
    val id: UUID,
    val channelId: UUID,
    val senderId: UUID,
    val sender: UserProfileDto? = null,
    val replyToId: UUID? = null,
    val body: String,
    val mentions: List<UUID> = emptyList(),
    val attachments: List<Map<String, Any>> = emptyList(),
    val reactions: Map<String, List<UUID>> = emptyMap(), // emoji -> list of userIds
    val editedAt: Instant? = null,
    val deletedAt: Instant? = null,
    val createdAt: Instant,
)

data class CreateChannelRequest(
    @field:NotBlank @field:Size(min = 2, max = 50)
    val name: String,
    @field:Size(max = 250)
    val description: String = "",
)

data class SendChannelMessageRequest(
    @field:NotBlank
    val body: String,
    val replyToId: UUID? = null,
    val mentions: List<UUID> = emptyList(),
    val attachments: List<Map<String, Any>> = emptyList(),
)

data class EditChannelMessageRequest(
    @field:NotBlank
    val body: String,
)

data class AddReactionRequest(
    @field:NotBlank
    val emoji: String,
)

data class RealtimeMessagePayload(
    val type: String, // "CHAT", "EDIT", "DELETE", "REACTION", "TYPING", "PRESENCE"
    val workspaceId: UUID,
    val channelId: UUID? = null,
    val message: ChannelMessageDto? = null,
    val userId: UUID? = null,
    val isTyping: Boolean? = null,
    val isOnline: Boolean? = null,
)

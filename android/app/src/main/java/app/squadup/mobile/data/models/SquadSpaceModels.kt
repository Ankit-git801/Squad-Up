package app.squadup.mobile.data.models

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

@JsonIgnoreProperties(ignoreUnknown = true)
data class ChannelDto(
    val id: String = "",
    val workspaceId: String = "",
    val name: String = "",
    val description: String = "",
    val isDefault: Boolean = false,
    val createdBy: String? = null,
    val unreadCount: Int = 0,
    val createdAt: String = "",
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class WorkspaceDto(
    val id: String = "",
    val teamId: String = "",
    val name: String = "",
    val description: String = "",
    val channels: List<ChannelDto> = emptyList(),
    val createdAt: String = "",
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class ChannelMessageDto(
    val id: String = "",
    val channelId: String = "",
    val senderId: String = "",
    val sender: UserProfileDto? = null,
    val replyToId: String? = null,
    val body: String = "",
    val mentions: List<String> = emptyList(),
    val reactions: Map<String, List<String>> = emptyMap(),
    val editedAt: String? = null,
    val deletedAt: String? = null,
    val createdAt: String = "",
)

data class CreateChannelRequest(
    val name: String,
    val description: String = "",
)

data class SendChannelMessageRequest(
    val body: String,
    val replyToId: String? = null,
)

data class AddReactionRequest(
    val emoji: String,
)

data class EditChannelMessageRequest(
    val body: String,
)

/** Payload broadcast by the backend on /topic/workspace.{id} and /topic/channel.{id}. */
@JsonIgnoreProperties(ignoreUnknown = true)
data class RealtimePayload(
    val type: String = "",
    val workspaceId: String = "",
    val channelId: String? = null,
    val message: ChannelMessageDto? = null,
    val userId: String? = null,
)

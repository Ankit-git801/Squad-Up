package app.squadup.modules.messages

import app.squadup.modules.users.UserProfileDto
import jakarta.validation.constraints.NotBlank
import java.time.Instant
import java.util.UUID

data class DirectMessageDto(
    val id: UUID,
    val proposalId: UUID?,
    val fromId: UUID,
    val toId: UUID,
    val body: String,
    val aiDrafted: Boolean,
    val fromUser: UserProfileDto? = null,
    val toUser: UserProfileDto? = null,
    val createdAt: Instant,
)

data class SendMessageRequest(
    val toId: UUID,
    @field:NotBlank
    val body: String,
    val proposalId: UUID? = null,
    val aiDrafted: Boolean = false,
)

data class ConversationSummaryDto(
    val otherUser: UserProfileDto,
    val lastMessage: DirectMessageDto,
)

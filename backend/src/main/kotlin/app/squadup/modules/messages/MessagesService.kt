package app.squadup.modules.messages

import app.squadup.config.AppException
import app.squadup.config.RateLimitService
import app.squadup.modules.notifications.CreateNotificationInput
import app.squadup.modules.notifications.NotificationsService
import app.squadup.modules.users.UsersRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class MessagesService(
    private val messagesRepo: MessagesRepository,
    private val usersRepo: UsersRepository,
    private val notificationsService: NotificationsService,
    private val rateLimit: RateLimitService,
) {

    @Transactional
    fun sendMessage(fromUserId: UUID, input: SendMessageRequest): DirectMessageDto {
        if (input.toId == fromUserId) throw AppException.badRequest("You can't message yourself")
        rateLimit.checkOutreach(fromUserId.toString())
        val recipient = usersRepo.findById(input.toId)
            ?: throw AppException.notFound("Recipient user")

        val sender = usersRepo.findById(fromUserId)
            ?: throw AppException.notFound("Sender user")

        val id = messagesRepo.createMessage(
            fromId = fromUserId,
            toId = input.toId,
            body = input.body.trim(),
            proposalId = input.proposalId,
            aiDrafted = input.aiDrafted,
        )

        notificationsService.sendNotification(
            CreateNotificationInput(
                userId = input.toId,
                type = "direct_message",
                title = "New message from ${sender.name}",
                body = input.body.take(100),
                data = mapOf("fromUserId" to fromUserId.toString(), "messageId" to id.toString()),
            )
        )

        return messagesRepo.findMessageById(id)!!
    }

    fun getThread(userId: UUID, partnerId: UUID, limit: Int = 50): List<DirectMessageDto> =
        messagesRepo.findThread(userId, partnerId, limit.coerceIn(1, 100)).reversed()

    fun getConversations(userId: UUID): List<ConversationSummaryDto> =
        messagesRepo.findConversations(userId)
}

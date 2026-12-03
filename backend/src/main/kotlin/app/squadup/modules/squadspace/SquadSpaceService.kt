package app.squadup.modules.squadspace

import app.squadup.config.AppException
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.messaging.simp.SimpMessagingTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class SquadSpaceService(
    private val squadSpaceRepo: SquadSpaceRepository,
    private val messagingTemplate: SimpMessagingTemplate,
    private val mapper: ObjectMapper,
) {

    fun getWorkspaces(userId: UUID): List<WorkspaceDto> =
        squadSpaceRepo.findWorkspacesForUser(userId)

    fun getWorkspace(workspaceId: UUID, userId: UUID): WorkspaceDto {
        if (!squadSpaceRepo.isUserInWorkspace(workspaceId, userId)) {
            throw AppException.forbidden("Not a member of this workspace")
        }
        return squadSpaceRepo.findWorkspaceById(workspaceId, userId)
            ?: throw AppException.notFound("Workspace")
    }

    @Transactional
    fun createChannel(workspaceId: UUID, userId: UUID, input: CreateChannelRequest): ChannelDto {
        if (!squadSpaceRepo.isUserInWorkspace(workspaceId, userId)) {
            throw AppException.forbidden("Not a member of this workspace")
        }
        val channelId = squadSpaceRepo.createChannel(workspaceId, input.name, input.description, userId)
        return squadSpaceRepo.findChannelById(channelId)!!
    }

    fun getChannelMessages(channelId: UUID, userId: UUID, before: Instant?, limit: Int): List<ChannelMessageDto> {
        val channel = squadSpaceRepo.findChannelById(channelId) ?: throw AppException.notFound("Channel")
        if (!squadSpaceRepo.isUserInWorkspace(channel.workspaceId, userId)) {
            throw AppException.forbidden("Not a member of this workspace")
        }
        return squadSpaceRepo.findMessagesForChannel(channelId, before, limit)
    }

    @Transactional
    fun sendMessage(channelId: UUID, userId: UUID, input: SendChannelMessageRequest): ChannelMessageDto {
        val channel = squadSpaceRepo.findChannelById(channelId) ?: throw AppException.notFound("Channel")
        if (!squadSpaceRepo.isUserInWorkspace(channel.workspaceId, userId)) {
            throw AppException.forbidden("Not a member of this workspace")
        }
        val attachmentsJson = mapper.writeValueAsString(input.attachments)
        val msgId = squadSpaceRepo.createChannelMessage(
            channelId = channelId,
            senderId = userId,
            body = input.body.trim(),
            replyToId = input.replyToId,
            mentions = input.mentions,
            attachmentsJson = attachmentsJson,
        )

        val message = squadSpaceRepo.findMessageById(msgId)!!

        val payload = RealtimeMessagePayload(
            type = "CHAT",
            workspaceId = channel.workspaceId,
            channelId = channelId,
            message = message,
            userId = userId,
        )

        messagingTemplate.convertAndSend("/topic/workspace.${channel.workspaceId}", payload)
        messagingTemplate.convertAndSend("/topic/channel.$channelId", payload)

        return message
    }

    @Transactional
    fun editMessage(messageId: UUID, userId: UUID, input: EditChannelMessageRequest): ChannelMessageDto {
        val msg = squadSpaceRepo.findMessageById(messageId) ?: throw AppException.notFound("Message")
        if (msg.senderId != userId) {
            throw AppException.forbidden("Only message sender can edit message")
        }
        squadSpaceRepo.updateMessageBody(messageId, input.body.trim())
        val updated = squadSpaceRepo.findMessageById(messageId)!!

        val channel = squadSpaceRepo.findChannelById(msg.channelId)
            ?: throw AppException.notFound("Channel")

        val payload = RealtimeMessagePayload(
            type = "EDIT",
            workspaceId = channel.workspaceId,
            channelId = msg.channelId,
            message = updated,
            userId = userId,
        )
        messagingTemplate.convertAndSend("/topic/workspace.${channel.workspaceId}", payload)

        return updated
    }

    @Transactional
    fun deleteMessage(messageId: UUID, userId: UUID) {
        val msg = squadSpaceRepo.findMessageById(messageId) ?: throw AppException.notFound("Message")
        if (msg.senderId != userId) {
            throw AppException.forbidden("Only message sender can delete message")
        }
        squadSpaceRepo.deleteMessage(messageId)
        val deleted = squadSpaceRepo.findMessageById(messageId)!!

        val channel = squadSpaceRepo.findChannelById(msg.channelId)
            ?: throw AppException.notFound("Channel")

        val payload = RealtimeMessagePayload(
            type = "DELETE",
            workspaceId = channel.workspaceId,
            channelId = msg.channelId,
            message = deleted,
            userId = userId,
        )
        messagingTemplate.convertAndSend("/topic/workspace.${channel.workspaceId}", payload)
    }

    @Transactional
    fun toggleReaction(messageId: UUID, userId: UUID, emoji: String): ChannelMessageDto {
        val msg = squadSpaceRepo.findMessageById(messageId) ?: throw AppException.notFound("Message")
        val current = msg.reactions.toMutableMap()
        val usersForEmoji = current[emoji]?.toMutableList() ?: mutableListOf()

        if (usersForEmoji.contains(userId)) {
            usersForEmoji.remove(userId)
        } else {
            usersForEmoji.add(userId)
        }

        if (usersForEmoji.isEmpty()) {
            current.remove(emoji)
        } else {
            current[emoji] = usersForEmoji
        }

        val json = mapper.writeValueAsString(current.mapValues { it.value.map { u -> u.toString() } })
        squadSpaceRepo.updateReactions(messageId, json)

        val updated = squadSpaceRepo.findMessageById(messageId)!!
        val channel = squadSpaceRepo.findChannelById(msg.channelId)
            ?: throw AppException.notFound("Channel")

        val payload = RealtimeMessagePayload(
            type = "REACTION",
            workspaceId = channel.workspaceId,
            channelId = msg.channelId,
            message = updated,
            userId = userId,
        )
        messagingTemplate.convertAndSend("/topic/workspace.${channel.workspaceId}", payload)

        return updated
    }

    @Transactional
    fun markChannelRead(channelId: UUID, userId: UUID) {
        squadSpaceRepo.updateReadStatus(channelId, userId)
    }

    fun broadcastTyping(workspaceId: UUID, channelId: UUID, userId: UUID, isTyping: Boolean) {
        val payload = RealtimeMessagePayload(
            type = "TYPING",
            workspaceId = workspaceId,
            channelId = channelId,
            userId = userId,
            isTyping = isTyping,
        )
        messagingTemplate.convertAndSend("/topic/workspace.$workspaceId", payload)
    }

    fun broadcastPresence(workspaceId: UUID, userId: UUID, isOnline: Boolean) {
        val payload = RealtimeMessagePayload(
            type = "PRESENCE",
            workspaceId = workspaceId,
            userId = userId,
            isOnline = isOnline,
        )
        messagingTemplate.convertAndSend("/topic/workspace.$workspaceId", payload)
    }
}

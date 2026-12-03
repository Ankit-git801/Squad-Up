package app.squadup.modules.messages

import app.squadup.config.currentUserId
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
class MessagesController(
    private val messagesService: MessagesService,
) {

    @PostMapping("/messages")
    fun sendMessage(@Valid @RequestBody body: SendMessageRequest): DirectMessageDto =
        messagesService.sendMessage(currentUserId(), body)

    @GetMapping("/messages/conversations")
    fun getConversations(): List<ConversationSummaryDto> =
        messagesService.getConversations(currentUserId())

    @GetMapping("/messages/thread/{partnerId}")
    fun getThread(
        @PathVariable partnerId: UUID,
        @RequestParam(defaultValue = "50") limit: Int,
    ): List<DirectMessageDto> =
        messagesService.getThread(currentUserId(), partnerId, limit)
}

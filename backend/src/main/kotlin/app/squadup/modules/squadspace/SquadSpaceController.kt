package app.squadup.modules.squadspace

import app.squadup.config.currentUserId
import jakarta.validation.Valid
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.Instant
import java.util.UUID

@RestController
class SquadSpaceController(
    private val squadSpaceService: SquadSpaceService,
) {

    @GetMapping("/squadspace/workspaces")
    fun getWorkspaces(): List<WorkspaceDto> =
        squadSpaceService.getWorkspaces(currentUserId())

    @GetMapping("/squadspace/workspaces/{workspaceId}")
    fun getWorkspace(@PathVariable workspaceId: UUID): WorkspaceDto =
        squadSpaceService.getWorkspace(workspaceId, currentUserId())

    @PostMapping("/squadspace/workspaces/{workspaceId}/channels")
    fun createChannel(
        @PathVariable workspaceId: UUID,
        @Valid @RequestBody body: CreateChannelRequest,
    ): ChannelDto = squadSpaceService.createChannel(workspaceId, currentUserId(), body)

    @GetMapping("/squadspace/channels/{channelId}/messages")
    fun getChannelMessages(
        @PathVariable channelId: UUID,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) before: Instant?,
        @RequestParam(defaultValue = "50") limit: Int,
    ): List<ChannelMessageDto> =
        squadSpaceService.getChannelMessages(channelId, currentUserId(), before, limit)

    @PostMapping("/squadspace/channels/{channelId}/messages")
    fun sendMessage(
        @PathVariable channelId: UUID,
        @Valid @RequestBody body: SendChannelMessageRequest,
    ): ChannelMessageDto = squadSpaceService.sendMessage(channelId, currentUserId(), body)

    @PutMapping("/squadspace/messages/{messageId}")
    fun editMessage(
        @PathVariable messageId: UUID,
        @Valid @RequestBody body: EditChannelMessageRequest,
    ): ChannelMessageDto = squadSpaceService.editMessage(messageId, currentUserId(), body)

    @DeleteMapping("/squadspace/messages/{messageId}")
    fun deleteMessage(@PathVariable messageId: UUID) {
        squadSpaceService.deleteMessage(messageId, currentUserId())
    }

    @PostMapping("/squadspace/messages/{messageId}/reactions")
    fun toggleReaction(
        @PathVariable messageId: UUID,
        @Valid @RequestBody body: AddReactionRequest,
    ): ChannelMessageDto = squadSpaceService.toggleReaction(messageId, currentUserId(), body.emoji)

    @PostMapping("/squadspace/channels/{channelId}/read")
    fun markChannelRead(@PathVariable channelId: UUID) {
        squadSpaceService.markChannelRead(channelId, currentUserId())
    }
}

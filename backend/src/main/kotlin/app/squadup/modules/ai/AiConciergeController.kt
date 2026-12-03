package app.squadup.modules.ai

import app.squadup.config.currentUserId
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
class AiConciergeController(
    private val aiService: AiConciergeService,
) {

    @PostMapping("/ai/proposals")
    fun generateProposal(@Valid @RequestBody body: GenerateProposalRequest): AgentProposalDto =
        aiService.generateProposal(currentUserId(), body)

    @GetMapping("/ai/proposals")
    fun getProposals(): List<AgentProposalDto> =
        aiService.getProposals(currentUserId())

    @GetMapping("/ai/proposals/{id}")
    fun getProposal(@PathVariable id: UUID): AgentProposalDto =
        aiService.getProposal(currentUserId(), id)

    @PostMapping("/ai/proposals/{id}/decide")
    fun decideProposal(
        @PathVariable id: UUID,
        @Valid @RequestBody body: ProposalDecisionRequest,
    ): AgentProposalDto = aiService.decideProposal(currentUserId(), id, body.approve)

    @PostMapping("/ai/proposals/{id}/redraft")
    fun redraftProposal(
        @PathVariable id: UUID,
        @Valid @RequestBody body: RedraftProposalRequest,
    ): AgentProposalDto = aiService.redraftProposal(currentUserId(), id, body.feedback)
}

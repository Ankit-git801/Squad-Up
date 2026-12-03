package app.squadup.modules.teams

import app.squadup.config.currentUserId
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
class TeamsController(
    private val teamsService: TeamsService,
) {

    @GetMapping("/teams")
    fun getMyTeams(): List<TeamDto> =
        teamsService.getMyTeams(currentUserId())

    @GetMapping("/teams/{id}")
    fun getTeam(@PathVariable id: UUID): TeamDto =
        teamsService.getTeam(currentUserId(), id)

    @PostMapping("/teams/{id}/members/invite")
    fun inviteMember(
        @PathVariable id: UUID,
        @Valid @RequestBody body: InviteMemberRequest,
    ): TeamDto = teamsService.inviteMember(currentUserId(), id, body)

    @PostMapping("/teams/{id}/members/respond")
    fun respondInvite(
        @PathVariable id: UUID,
        @Valid @RequestBody body: RespondInviteRequest,
    ): TeamDto = teamsService.respondInvite(currentUserId(), id, body.accept)

    @DeleteMapping("/teams/{id}/members/{userId}")
    fun removeMember(
        @PathVariable id: UUID,
        @PathVariable userId: UUID,
    ) {
        teamsService.removeMember(currentUserId(), id, userId)
    }
}

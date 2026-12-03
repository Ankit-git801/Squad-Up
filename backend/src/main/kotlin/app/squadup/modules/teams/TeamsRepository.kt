package app.squadup.modules.teams

import app.squadup.db.getUuid
import app.squadup.modules.projects.ProjectsRepository
import app.squadup.modules.users.UsersRepository
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class TeamsRepository(
    private val jdbc: JdbcTemplate,
    private val projectsRepo: ProjectsRepository,
    private val usersRepo: UsersRepository,
) {

    fun findTeamMembers(teamId: UUID): List<TeamMemberDto> = jdbc.query(
        """
        SELECT tm.user_id, tm.role, tm.status, tm.created_at
        FROM team_members tm
        WHERE tm.team_id = ?
        ORDER BY tm.created_at ASC
        """.trimIndent(),
        { rs, _ ->
            val uId = rs.getUuid("user_id")
            TeamMemberDto(
                userId = uId,
                role = rs.getString("role"),
                status = rs.getString("status"),
                user = usersRepo.findById(uId),
                createdAt = rs.getTimestamp("created_at").toInstant(),
            )
        },
        teamId,
    )

    fun findTeamById(teamId: UUID): TeamDto? = jdbc.query(
        """
        SELECT t.id, t.project_id, t.join_code, t.created_at, w.id AS workspace_id
        FROM teams t
        LEFT JOIN workspaces w ON w.team_id = t.id
        WHERE t.id = ?
        """.trimIndent(),
        { rs, _ ->
            val pId = rs.getUuid("project_id")
            val members = findTeamMembers(teamId)
            TeamDto(
                id = rs.getUuid("id"),
                projectId = pId,
                joinCode = rs.getString("join_code"),
                project = projectsRepo.findById(pId),
                workspaceId = rs.getUuid("workspace_id"),
                members = members,
                createdAt = rs.getTimestamp("created_at").toInstant(),
            )
        },
        teamId,
    ).firstOrNull()

    fun findTeamsForUser(userId: UUID): List<TeamDto> {
        val teamIds = jdbc.query(
            "SELECT team_id FROM team_members WHERE user_id = ? AND status = 'active'",
            { rs, _ -> rs.getUuid("team_id") },
            userId,
        )
        return teamIds.mapNotNull { findTeamById(it) }
    }

    fun isTeamOwner(teamId: UUID, userId: UUID): Boolean {
        val ownerId = jdbc.query(
            "SELECT p.owner_id FROM teams t JOIN projects p ON p.id = t.project_id WHERE t.id = ?",
            { rs, _ -> rs.getUuid("owner_id") },
            teamId,
        ).firstOrNull()
        return ownerId == userId
    }

    fun updateMemberStatus(teamId: UUID, userId: UUID, status: String) {
        jdbc.update(
            "UPDATE team_members SET status = ? WHERE team_id = ? AND user_id = ?",
            status,
            teamId,
            userId,
        )
    }

    fun removeMember(teamId: UUID, userId: UUID) {
        jdbc.update("DELETE FROM team_members WHERE team_id = ? AND user_id = ?", teamId, userId)
    }
}

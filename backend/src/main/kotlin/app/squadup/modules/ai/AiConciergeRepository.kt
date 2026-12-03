package app.squadup.modules.ai

import app.squadup.db.getUuid
import app.squadup.db.getUuidOrNull
import app.squadup.db.readJson
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class AiConciergeRepository(
    private val jdbc: JdbcTemplate,
    private val mapper: ObjectMapper,
) {

    fun createProposal(
        userId: UUID,
        projectId: UUID?,
        goal: String,
        result: ProposalResult,
    ): UUID {
        val jsonResult = mapper.writeValueAsString(result)
        return jdbc.queryForObject(
            """
            INSERT INTO agent_proposals (user_id, project_id, goal, result, status)
            VALUES (?, ?, ?, ?::jsonb, 'pending') RETURNING id
            """.trimIndent(),
            UUID::class.java,
            userId,
            projectId,
            goal,
            jsonResult,
        )!!
    }

    fun findProposalById(id: UUID): AgentProposalDto? = jdbc.query(
        """
        SELECT id, user_id, project_id, goal, result::text AS result_json, status, created_at, decided_at
        FROM agent_proposals WHERE id = ?
        """.trimIndent(),
        { rs, _ ->
            AgentProposalDto(
                id = rs.getUuid("id"),
                userId = rs.getUuid("user_id"),
                projectId = rs.getUuidOrNull("project_id"),
                goal = rs.getString("goal"),
                result = mapper.readJson(rs.getString("result_json")),
                status = rs.getString("status"),
                createdAt = rs.getTimestamp("created_at").toInstant(),
                decidedAt = rs.getTimestamp("decided_at")?.toInstant(),
            )
        },
        id,
    ).firstOrNull()

    fun updateProposalStatus(id: UUID, status: String) {
        jdbc.update(
            "UPDATE agent_proposals SET status = ?, decided_at = now() WHERE id = ?",
            status,
            id,
        )
    }

    fun updateProposalResult(id: UUID, goal: String, result: ProposalResult) {
        val jsonResult = mapper.writeValueAsString(result)
        jdbc.update(
            "UPDATE agent_proposals SET goal = ?, result = ?::jsonb, status = 'pending', decided_at = NULL WHERE id = ?",
            goal,
            jsonResult,
            id,
        )
    }

    fun findProposalsForUser(userId: UUID, limit: Int = 20): List<AgentProposalDto> = jdbc.query(
        """
        SELECT id, user_id, project_id, goal, result::text AS result_json, status, created_at, decided_at
        FROM agent_proposals
        WHERE user_id = ?
        ORDER BY created_at DESC
        LIMIT ?
        """.trimIndent(),
        { rs, _ ->
            AgentProposalDto(
                id = rs.getUuid("id"),
                userId = rs.getUuid("user_id"),
                projectId = rs.getUuidOrNull("project_id"),
                goal = rs.getString("goal"),
                result = mapper.readJson(rs.getString("result_json")),
                status = rs.getString("status"),
                createdAt = rs.getTimestamp("created_at").toInstant(),
                decidedAt = rs.getTimestamp("decided_at")?.toInstant(),
            )
        },
        userId,
        limit,
    )
}

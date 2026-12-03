package app.squadup.modules.messages

import app.squadup.db.getUuid
import app.squadup.db.getUuidOrNull
import app.squadup.modules.users.UsersRepository
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class MessagesRepository(
    private val jdbc: JdbcTemplate,
    private val usersRepo: UsersRepository,
) {

    fun createMessage(
        fromId: UUID,
        toId: UUID,
        body: String,
        proposalId: UUID?,
        aiDrafted: Boolean,
    ): UUID = jdbc.queryForObject(
        """
        INSERT INTO messages (from_id, to_id, body, proposal_id, ai_drafted)
        VALUES (?, ?, ?, ?, ?) RETURNING id
        """.trimIndent(),
        UUID::class.java,
        fromId,
        toId,
        body,
        proposalId,
        aiDrafted,
    )!!

    fun findMessageById(id: UUID): DirectMessageDto? = jdbc.query(
        """
        SELECT id, proposal_id, from_id, to_id, body, ai_drafted, created_at
        FROM messages WHERE id = ?
        """.trimIndent(),
        { rs, _ ->
            val fromId = rs.getUuid("from_id")
            val toId = rs.getUuid("to_id")
            DirectMessageDto(
                id = rs.getUuid("id"),
                proposalId = rs.getUuidOrNull("proposal_id"),
                fromId = fromId,
                toId = toId,
                body = rs.getString("body"),
                aiDrafted = rs.getBoolean("ai_drafted"),
                fromUser = usersRepo.findById(fromId),
                toUser = usersRepo.findById(toId),
                createdAt = rs.getTimestamp("created_at").toInstant(),
            )
        },
        id,
    ).firstOrNull()

    fun findThread(userA: UUID, userB: UUID, limit: Int): List<DirectMessageDto> = jdbc.query(
        """
        SELECT id, proposal_id, from_id, to_id, body, ai_drafted, created_at
        FROM messages
        WHERE (from_id = ? AND to_id = ?) OR (from_id = ? AND to_id = ?)
        ORDER BY created_at DESC
        LIMIT ?
        """.trimIndent(),
        { rs, _ ->
            val fId = rs.getUuid("from_id")
            val tId = rs.getUuid("to_id")
            DirectMessageDto(
                id = rs.getUuid("id"),
                proposalId = rs.getUuidOrNull("proposal_id"),
                fromId = fId,
                toId = tId,
                body = rs.getString("body"),
                aiDrafted = rs.getBoolean("ai_drafted"),
                fromUser = usersRepo.findById(fId),
                toUser = usersRepo.findById(tId),
                createdAt = rs.getTimestamp("created_at").toInstant(),
            )
        },
        userA,
        userB,
        userB,
        userA,
        limit,
    )

    fun findConversations(userId: UUID): List<ConversationSummaryDto> {
        val partnerIds = jdbc.query(
            """
            SELECT DISTINCT CASE WHEN from_id = ? THEN to_id ELSE from_id END AS partner_id
            FROM messages
            WHERE from_id = ? OR to_id = ?
            """.trimIndent(),
            { rs, _ -> rs.getUuid("partner_id") },
            userId,
            userId,
            userId,
        )

        return partnerIds.mapNotNull { partnerId ->
            val lastMsg = findThread(userId, partnerId, 1).firstOrNull()
            val partnerUser = usersRepo.findById(partnerId)
            if (lastMsg != null && partnerUser != null) {
                ConversationSummaryDto(partnerUser, lastMsg)
            } else null
        }.sortedByDescending { it.lastMessage.createdAt }
    }
}

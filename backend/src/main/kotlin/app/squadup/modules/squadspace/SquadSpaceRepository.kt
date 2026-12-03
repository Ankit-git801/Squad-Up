package app.squadup.modules.squadspace

import app.squadup.db.createUuidArray
import app.squadup.db.getUuid
import app.squadup.db.getUuidList
import app.squadup.db.getUuidOrNull
import app.squadup.db.readJson
import app.squadup.modules.users.UsersRepository
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID

@Repository
class SquadSpaceRepository(
    private val jdbc: JdbcTemplate,
    private val mapper: ObjectMapper,
    private val usersRepo: UsersRepository,
) {

    fun findWorkspacesForUser(userId: UUID): List<WorkspaceDto> {
        val workspaceIds = jdbc.query(
            """
            SELECT w.id FROM workspaces w
            JOIN teams t ON t.id = w.team_id
            JOIN team_members tm ON tm.team_id = t.id
            WHERE tm.user_id = ? AND tm.status = 'active'
            ORDER BY w.name
            """.trimIndent(),
            { rs, _ -> rs.getUuid("id") },
            userId,
        )
        return workspaceIds.mapNotNull { findWorkspaceById(it, userId) }
    }

    fun findWorkspaceById(workspaceId: UUID, userId: UUID? = null): WorkspaceDto? = jdbc.query(
        "SELECT id, team_id, name, description, created_at FROM workspaces WHERE id = ?",
        { rs, _ ->
            val channels = findChannelsForWorkspace(workspaceId, userId)
            WorkspaceDto(
                id = rs.getUuid("id"),
                teamId = rs.getUuid("team_id"),
                name = rs.getString("name"),
                description = rs.getString("description"),
                channels = channels,
                createdAt = rs.getTimestamp("created_at").toInstant(),
            )
        },
        workspaceId,
    ).firstOrNull()

    fun findChannelsForWorkspace(workspaceId: UUID, userId: UUID? = null): List<ChannelDto> = jdbc.query(
        """
        SELECT c.id, c.workspace_id, c.name, c.description, c.is_default, c.created_by, c.created_at,
          COALESCE((
            SELECT count(*) FROM channel_messages cm
            LEFT JOIN channel_read_status crs ON crs.channel_id = c.id AND crs.user_id = ?
            WHERE cm.channel_id = c.id AND cm.created_at > COALESCE(crs.last_read_at, '1970-01-01'::timestamptz)
          ), 0) AS unread_count
        FROM channels c
        WHERE c.workspace_id = ?
        ORDER BY c.is_default DESC, c.name
        """.trimIndent(),
        { rs, _ ->
            ChannelDto(
                id = rs.getUuid("id"),
                workspaceId = rs.getUuid("workspace_id"),
                name = rs.getString("name"),
                description = rs.getString("description"),
                isDefault = rs.getBoolean("is_default"),
                createdBy = rs.getUuidOrNull("created_by"),
                unreadCount = rs.getInt("unread_count"),
                createdAt = rs.getTimestamp("created_at").toInstant(),
            )
        },
        userId ?: UUID(0, 0),
        workspaceId,
    )

    fun createChannel(workspaceId: UUID, name: String, description: String, userId: UUID): UUID =
        jdbc.queryForObject(
            """
            INSERT INTO channels (workspace_id, name, description, is_default, created_by)
            VALUES (?, ?, ?, false, ?) RETURNING id
            """.trimIndent(),
            UUID::class.java,
            workspaceId,
            name.trim().lowercase().replace(" ", "-"),
            description.trim(),
            userId,
        )!!

    fun findChannelById(channelId: UUID): ChannelDto? = jdbc.query(
        "SELECT id, workspace_id, name, description, is_default, created_by, created_at FROM channels WHERE id = ?",
        { rs, _ ->
            ChannelDto(
                id = rs.getUuid("id"),
                workspaceId = rs.getUuid("workspace_id"),
                name = rs.getString("name"),
                description = rs.getString("description"),
                isDefault = rs.getBoolean("is_default"),
                createdBy = rs.getUuidOrNull("created_by"),
                unreadCount = 0,
                createdAt = rs.getTimestamp("created_at").toInstant(),
            )
        },
        channelId,
    ).firstOrNull()

    fun isUserInWorkspace(workspaceId: UUID, userId: UUID): Boolean = (jdbc.queryForObject(
        """
        SELECT COUNT(*) FROM workspaces w
        JOIN teams t ON t.id = w.team_id
        JOIN team_members tm ON tm.team_id = t.id
        WHERE w.id = ? AND tm.user_id = ? AND tm.status = 'active'
        """.trimIndent(),
        Int::class.java,
        workspaceId,
        userId,
    ) ?: 0) > 0

    fun createChannelMessage(
        channelId: UUID,
        senderId: UUID,
        body: String,
        replyToId: UUID?,
        mentions: List<UUID>,
        attachmentsJson: String,
    ): UUID = jdbc.queryForObject(
        """
        INSERT INTO channel_messages (channel_id, sender_id, body, reply_to_id, mentions, attachments)
        VALUES (?, ?, ?, ?, ?::uuid[], ?::jsonb) RETURNING id
        """.trimIndent(),
        UUID::class.java,
        channelId,
        senderId,
        body,
        replyToId,
        jdbc.createUuidArray(mentions),
        attachmentsJson,
    )!!

    fun findMessagesForChannel(channelId: UUID, before: Instant?, limit: Int): List<ChannelMessageDto> {
        val where = mutableListOf("cm.channel_id = ?")
        val params = mutableListOf<Any>(channelId)

        if (before != null) {
            where += "cm.created_at < ?"
            params += Timestamp.from(before)
        }
        params += limit
        val whereSql = where.joinToString(" AND ")

        return jdbc.query(
            """
            SELECT cm.id, cm.channel_id, cm.sender_id, cm.reply_to_id, cm.body, cm.mentions,
                   cm.attachments::text AS attachments_json, cm.reactions::text AS reactions_json,
                   cm.edited_at, cm.deleted_at, cm.created_at
            FROM channel_messages cm
            WHERE $whereSql
            ORDER BY cm.created_at DESC
            LIMIT ?
            """.trimIndent(),
            { rs, _ ->
                val sId = rs.getUuid("sender_id")
                val reactionsRaw: Map<String, List<String>> = mapper.readJson(rs.getString("reactions_json"))
                val reactions: Map<String, List<UUID>> = reactionsRaw.mapValues { entry ->
                    entry.value.mapNotNull { runCatching { UUID.fromString(it) }.getOrNull() }
                }

                ChannelMessageDto(
                    id = rs.getUuid("id"),
                    channelId = rs.getUuid("channel_id"),
                    senderId = sId,
                    sender = usersRepo.findById(sId),
                    replyToId = rs.getUuidOrNull("reply_to_id"),
                    body = rs.getString("body"),
                    mentions = rs.getUuidList("mentions"),
                    attachments = mapper.readJson(rs.getString("attachments_json")),
                    reactions = reactions,
                    editedAt = rs.getTimestamp("edited_at")?.toInstant(),
                    deletedAt = rs.getTimestamp("deleted_at")?.toInstant(),
                    createdAt = rs.getTimestamp("created_at").toInstant(),
                )
            },
            *params.toTypedArray(),
        ).reversed()
    }

    fun findMessageById(messageId: UUID): ChannelMessageDto? = jdbc.query(
        """
        SELECT cm.id, cm.channel_id, cm.sender_id, cm.reply_to_id, cm.body, cm.mentions,
               cm.attachments::text AS attachments_json, cm.reactions::text AS reactions_json,
               cm.edited_at, cm.deleted_at, cm.created_at
        FROM channel_messages cm WHERE cm.id = ?
        """.trimIndent(),
        { rs, _ ->
            val sId = rs.getUuid("sender_id")
            val reactionsRaw: Map<String, List<String>> = mapper.readJson(rs.getString("reactions_json"))
            val reactions: Map<String, List<UUID>> = reactionsRaw.mapValues { entry ->
                entry.value.mapNotNull { runCatching { UUID.fromString(it) }.getOrNull() }
            }

            ChannelMessageDto(
                id = rs.getUuid("id"),
                channelId = rs.getUuid("channel_id"),
                senderId = sId,
                sender = usersRepo.findById(sId),
                replyToId = rs.getUuidOrNull("reply_to_id"),
                body = rs.getString("body"),
                mentions = rs.getUuidList("mentions"),
                attachments = mapper.readJson(rs.getString("attachments_json")),
                reactions = reactions,
                editedAt = rs.getTimestamp("edited_at")?.toInstant(),
                deletedAt = rs.getTimestamp("deleted_at")?.toInstant(),
                createdAt = rs.getTimestamp("created_at").toInstant(),
            )
        },
        messageId,
    ).firstOrNull()

    fun updateMessageBody(messageId: UUID, body: String) {
        jdbc.update(
            "UPDATE channel_messages SET body = ?, edited_at = now() WHERE id = ?",
            body,
            messageId,
        )
    }

    fun deleteMessage(messageId: UUID) {
        jdbc.update(
            "UPDATE channel_messages SET deleted_at = now(), body = '[Message deleted]' WHERE id = ?",
            messageId,
        )
    }

    fun updateReactions(messageId: UUID, reactionsJson: String) {
        jdbc.update(
            "UPDATE channel_messages SET reactions = ?::jsonb WHERE id = ?",
            reactionsJson,
            messageId,
        )
    }

    fun updateReadStatus(channelId: UUID, userId: UUID) {
        jdbc.update(
            """
            INSERT INTO channel_read_status (channel_id, user_id, last_read_at)
            VALUES (?, ?, now())
            ON CONFLICT (channel_id, user_id) DO UPDATE SET last_read_at = EXCLUDED.last_read_at
            """.trimIndent(),
            channelId,
            userId,
        )
    }
}

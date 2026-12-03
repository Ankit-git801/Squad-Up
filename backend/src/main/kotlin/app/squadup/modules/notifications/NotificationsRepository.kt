package app.squadup.modules.notifications

import app.squadup.db.getUuid
import app.squadup.db.readJson
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.time.Instant
import java.util.UUID

@Repository
class NotificationsRepository(
    private val jdbc: JdbcTemplate,
    private val mapper: ObjectMapper,
) {

    fun createNotification(input: CreateNotificationInput): UUID {
        val dataJson = mapper.writeValueAsString(input.data)
        return jdbc.queryForObject(
            """
            INSERT INTO notifications (user_id, type, title, body, data)
            VALUES (?, ?, ?, ?, ?::jsonb) RETURNING id
            """.trimIndent(),
            UUID::class.java,
            input.userId,
            input.type,
            input.title,
            input.body,
            dataJson,
        )!!
    }

    fun findForUser(userId: UUID, since: Instant?, limit: Int): List<NotificationDto> {
        val where = mutableListOf("user_id = ?")
        val params = mutableListOf<Any>(userId)

        if (since != null) {
            where += "created_at > ?"
            params += java.sql.Timestamp.from(since)
        }

        params += limit
        val whereSql = where.joinToString(" AND ")

        return jdbc.query(
            """
            SELECT id, user_id, type, title, body, data::text AS data_json, read, created_at
            FROM notifications
            WHERE $whereSql
            ORDER BY created_at DESC
            LIMIT ?
            """.trimIndent(),
            { rs, _ ->
                NotificationDto(
                    id = rs.getUuid("id"),
                    userId = rs.getUuid("user_id"),
                    type = rs.getString("type"),
                    title = rs.getString("title"),
                    body = rs.getString("body"),
                    data = mapper.readJson(rs.getString("data_json")),
                    read = rs.getBoolean("read"),
                    createdAt = rs.getTimestamp("created_at").toInstant(),
                )
            },
            *params.toTypedArray(),
        )
    }

    fun countUnread(userId: UUID): Int = jdbc.queryForObject(
        "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND read = false",
        Int::class.java,
        userId,
    ) ?: 0

    fun markAsRead(userId: UUID, notificationId: UUID) {
        jdbc.update("UPDATE notifications SET read = true WHERE id = ? AND user_id = ?", notificationId, userId)
    }

    fun markAllAsRead(userId: UUID) {
        jdbc.update("UPDATE notifications SET read = true WHERE user_id = ?", userId)
    }
}

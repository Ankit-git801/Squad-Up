package app.squadup.modules.users

import app.squadup.db.createIntArray
import app.squadup.db.createTextArray
import app.squadup.db.createUuidArray
import app.squadup.db.getStringList
import app.squadup.db.getUuid
import app.squadup.db.readJson
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class UsersRepository(
    private val jdbc: JdbcTemplate,
    private val mapper: ObjectMapper,
) {
    private val profileColumns = """
        u.id, u.name, u.headline, u.bio, u.interests,
        u.github_url AS "githubUrl", u.linkedin_url AS "linkedinUrl",
        u.experience_level AS "experienceLevel",
        COALESCE((
          SELECT json_agg(json_build_object('name', s.name, 'category', s.category, 'level', us.level) ORDER BY s.name)
          FROM user_skills us JOIN skills s ON s.id = us.skill_id WHERE us.user_id = u.id
        ), '[]'::json)::text AS skills_json,
        COALESCE((
          SELECT json_agg(json_build_object('day', a.day, 'slot', a.slot) ORDER BY a.day, a.slot)
          FROM availability a WHERE a.user_id = u.id
        ), '[]'::json)::text AS availability_json
    """.trimIndent()

    private fun rowMapper(includeEmail: Boolean) = RowMapper { rs, _ ->
        UserProfileDto(
            id = rs.getUuid("id"),
            name = rs.getString("name"),
            email = if (includeEmail) rs.getString("email") else null,
            headline = rs.getString("headline"),
            bio = rs.getString("bio"),
            githubUrl = rs.getString("githubUrl"),
            linkedinUrl = rs.getString("linkedinUrl"),
            interests = rs.getStringList("interests"),
            experienceLevel = rs.getInt("experienceLevel"),
            skills = mapper.readJson(rs.getString("skills_json")),
            availability = mapper.readJson(rs.getString("availability_json")),
        )
    }

    fun create(
        name: String,
        email: String,
        passwordHash: String,
        githubUrl: String = "",
        linkedinUrl: String = "",
    ): UUID = jdbc.queryForObject(
        "INSERT INTO users (name, email, password_hash, github_url, linkedin_url) VALUES (?, ?, ?, ?, ?) RETURNING id",
        UUID::class.java,
        name,
        email,
        passwordHash,
        githubUrl,
        linkedinUrl,
    )!!

    fun findCredentialsByEmail(email: String): UserCredentials? = jdbc.query(
        "SELECT id, password_hash FROM users WHERE email = ?",
        { rs, _ -> UserCredentials(rs.getUuid("id"), rs.getString("password_hash")) },
        email,
    ).firstOrNull()

    fun findById(id: UUID): UserProfileDto? = jdbc.query(
        "SELECT $profileColumns FROM users u WHERE u.id = ?",
        rowMapper(false),
        id,
    ).firstOrNull()

    fun findSelf(id: UUID): UserProfileDto? = jdbc.query(
        "SELECT $profileColumns, u.email FROM users u WHERE u.id = ?",
        rowMapper(true),
        id,
    ).firstOrNull()

    fun lock(id: UUID): Boolean =
        jdbc.queryForList("SELECT id FROM users WHERE id = ? FOR UPDATE", UUID::class.java, id).isNotEmpty()

    fun updateFields(
        id: UUID,
        name: String? = null,
        headline: String? = null,
        bio: String? = null,
        interests: List<String>? = null,
        experienceLevel: Int? = null,
        githubUrl: String? = null,
        linkedinUrl: String? = null,
    ) {
        val sets = mutableListOf<String>()
        val params = mutableListOf<Any>()
        if (name != null) {
            sets += "name = ?"
            params += name.trim()
        }
        if (headline != null) {
            sets += "headline = ?"
            params += headline.trim()
        }
        if (bio != null) {
            sets += "bio = ?"
            params += bio.trim()
        }
        if (interests != null) {
            sets += "interests = ?"
            params += jdbc.createTextArray(interests)
        }
        if (experienceLevel != null) {
            sets += "experience_level = ?"
            params += experienceLevel
        }
        if (githubUrl != null) {
            sets += "github_url = ?"
            params += githubUrl
        }
        if (linkedinUrl != null) {
            sets += "linkedin_url = ?"
            params += linkedinUrl
        }
        if (sets.isEmpty()) return
        params += id
        jdbc.update("UPDATE users SET ${sets.joinToString(", ")} WHERE id = ?", *params.toTypedArray())
    }

    fun replaceSkills(id: UUID, skills: List<Pair<Int, Int>>) {
        jdbc.update("DELETE FROM user_skills WHERE user_id = ?", id)
        if (skills.isEmpty()) return
        val ids = jdbc.createIntArray(skills.map { it.first })
        val levels = jdbc.createIntArray(skills.map { it.second })
        jdbc.update(
            """
            INSERT INTO user_skills (user_id, skill_id, level)
            SELECT ?, t.skill_id, t.level FROM unnest(?::int[], ?::int[]) AS t(skill_id, level)
            """.trimIndent(),
            id,
            ids,
            levels,
        )
    }

    fun replaceAvailability(id: UUID, slots: List<AvailabilitySlotDto>) {
        jdbc.update("DELETE FROM availability WHERE user_id = ?", id)
        if (slots.isEmpty()) return
        val days = jdbc.createIntArray(slots.map { it.day })
        val slotNums = jdbc.createIntArray(slots.map { it.slot })
        jdbc.update(
            """
            INSERT INTO availability (user_id, day, slot)
            SELECT DISTINCT ?::uuid, t.day, t.slot FROM unnest(?::int[], ?::int[]) AS t(day, slot)
            """.trimIndent(),
            id,
            days,
            slotNums,
        )
    }

    fun search(q: String?, skill: String?, limit: Int, offset: Int): List<UserProfileDto> {
        val where = mutableListOf<String>()
        val params = mutableListOf<Any>()
        if (!q.isNullOrBlank()) {
            where += "(u.name ILIKE ? OR u.headline ILIKE ?)"
            val pattern = "%${q.trim()}%"
            params += pattern
            params += pattern
        }
        if (!skill.isNullOrBlank()) {
            where += """
                EXISTS (
                  SELECT 1 FROM user_skills us JOIN skills s ON s.id = us.skill_id
                  WHERE us.user_id = u.id AND lower(s.name) = lower(?)
                )
            """.trimIndent()
            params += skill.trim()
        }
        val whereSql = if (where.isEmpty()) "" else "WHERE ${where.joinToString(" AND ")}"
        params += (limit + 1)
        params += offset
        return jdbc.query(
            "SELECT $profileColumns FROM users u $whereSql ORDER BY u.name, u.id LIMIT ? OFFSET ?",
            rowMapper(false),
            *params.toTypedArray(),
        )
    }

    fun findCandidatesBySkills(skillNames: List<String>, excludeIds: List<UUID>, limit: Int = 100): List<UserProfileDto> {
        if (skillNames.isEmpty()) return emptyList()
        val wanted = jdbc.createTextArray(skillNames.map { it.lowercase() })
        val excluded = jdbc.createUuidArray(excludeIds)
        return jdbc.query(
            """
            SELECT $profileColumns FROM users u
            JOIN LATERAL (
              SELECT count(*) AS matched FROM user_skills us JOIN skills s ON s.id = us.skill_id
              WHERE us.user_id = u.id AND lower(s.name) = ANY(?::text[])
            ) m ON m.matched > 0
            WHERE u.id <> ALL(?::uuid[])
            ORDER BY m.matched DESC, u.name, u.id LIMIT ?
            """.trimIndent(),
            rowMapper(false),
            wanted,
            excluded,
            limit,
        )
    }

    fun saveDeviceToken(userId: UUID, token: String) {
        jdbc.update(
            """
            INSERT INTO device_tokens (token, user_id) VALUES (?, ?)
            ON CONFLICT (token) DO UPDATE SET user_id = EXCLUDED.user_id
            """.trimIndent(),
            token,
            userId,
        )
    }

    fun deleteDeviceToken(userId: UUID, token: String) {
        jdbc.update("DELETE FROM device_tokens WHERE token = ? AND user_id = ?", token, userId)
    }

    fun deviceTokensFor(userIds: List<UUID>): List<String> {
        if (userIds.isEmpty()) return emptyList()
        return jdbc.queryForList(
            "SELECT token FROM device_tokens WHERE user_id = ANY(?::uuid[])",
            String::class.java,
            jdbc.createUuidArray(userIds),
        )
    }

    fun allSkills(): List<SkillDto> = jdbc.query(
        "SELECT id, name, category FROM skills ORDER BY category, name",
        { rs, _ -> SkillDto(rs.getInt("id"), rs.getString("name"), rs.getString("category")) },
    )
}

package app.squadup.modules.projects

import app.squadup.db.createTextArray
import app.squadup.db.getStringList
import app.squadup.db.getUuid
import app.squadup.modules.users.UsersRepository
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class ProjectsRepository(
    private val jdbc: JdbcTemplate,
    private val usersRepo: UsersRepository,
) {

    private fun projectRowMapper(includeOwner: Boolean) = RowMapper { rs, _ ->
        val projectId = rs.getUuid("id")
        val ownerId = rs.getUuid("owner_id")
        val roles = findRolesForProject(projectId)
        val owner = if (includeOwner) usersRepo.findById(ownerId) else null
        val joinCode = runCatching { rs.getString("join_code") }.getOrNull()
        val memberCount = jdbc.queryForObject(
            """
            SELECT COUNT(*) FROM team_members tm JOIN teams t ON t.id = tm.team_id
            WHERE t.project_id = ? AND tm.status = 'active'
            """.trimIndent(),
            Int::class.java,
            projectId,
        ) ?: 0

        ProjectDto(
            id = projectId,
            ownerId = ownerId,
            title = rs.getString("title"),
            domain = rs.getString("domain"),
            description = rs.getString("description"),
            status = rs.getString("status"),
            teamSize = rs.getInt("team_size"),
            roles = roles,
            owner = owner,
            joinCode = joinCode,
            createdAt = rs.getTimestamp("created_at").toInstant(),
            memberCount = memberCount,
        )
    }

    fun findRolesForProject(projectId: UUID): List<ProjectRoleDto> = jdbc.query(
        "SELECT id, role, skills, filled FROM project_roles WHERE project_id = ? ORDER BY id",
        { rs, _ ->
            ProjectRoleDto(
                id = rs.getUuid("id"),
                role = rs.getString("role"),
                skills = rs.getStringList("skills"),
                filled = rs.getBoolean("filled"),
            )
        },
        projectId,
    )

    fun createProject(
        ownerId: UUID,
        title: String,
        domain: String,
        description: String,
        teamSize: Int,
        roles: List<RoleInput>,
        joinCode: String,
    ): UUID {
        val projectId = jdbc.queryForObject(
            """
            INSERT INTO projects (owner_id, title, domain, description, status, team_size)
            VALUES (?, ?, ?, ?, 'open', ?) RETURNING id
            """.trimIndent(),
            UUID::class.java,
            ownerId,
            title,
            domain,
            description,
            teamSize,
        )!!

        for (r in roles) {
            jdbc.update(
                "INSERT INTO project_roles (project_id, role, skills) VALUES (?, ?, ?)",
                projectId,
                r.role,
                jdbc.createTextArray(r.skills),
            )
        }

        val teamId = jdbc.queryForObject(
            "INSERT INTO teams (project_id, join_code) VALUES (?, ?) RETURNING id",
            UUID::class.java,
            projectId,
            joinCode,
        )!!

        jdbc.update(
            "INSERT INTO team_members (team_id, user_id, role, status) VALUES (?, ?, 'Owner', 'active')",
            teamId,
            ownerId,
        )

        val workspaceId = jdbc.queryForObject(
            "INSERT INTO workspaces (team_id, name, description) VALUES (?, ?, ?) RETURNING id",
            UUID::class.java,
            teamId,
            title,
            description,
        )!!

        val defaultChannels = listOf(
            "general" to "General team discussions",
            "announcements" to "Important team updates",
            "development" to "Technical discussions and coding",
            "resources" to "Documents, links, and references",
        )

        for ((name, desc) in defaultChannels) {
            jdbc.update(
                """
                INSERT INTO channels (workspace_id, name, description, is_default, created_by)
                VALUES (?, ?, ?, true, ?)
                """.trimIndent(),
                workspaceId,
                name,
                desc,
                ownerId,
            )
        }

        return projectId
    }

    fun findById(id: UUID): ProjectDto? = jdbc.query(
        """
        SELECT p.id, p.owner_id, p.title, p.domain, p.description, p.status, p.team_size, p.created_at, t.join_code
        FROM projects p
        LEFT JOIN teams t ON t.project_id = p.id
        WHERE p.id = ?
        """.trimIndent(),
        projectRowMapper(true),
        id,
    ).firstOrNull()

    fun findByJoinCode(code: String): ProjectDto? = jdbc.query(
        """
        SELECT p.id, p.owner_id, p.title, p.domain, p.description, p.status, p.team_size, p.created_at, t.join_code
        FROM projects p
        JOIN teams t ON t.project_id = p.id
        WHERE t.join_code = ?
        """.trimIndent(),
        projectRowMapper(true),
        code.trim().uppercase(),
    ).firstOrNull()

    fun lockProjectForUpdate(id: UUID): Boolean =
        jdbc.queryForList("SELECT id FROM projects WHERE id = ? FOR UPDATE", UUID::class.java, id).isNotEmpty()

    fun updateProject(id: UUID, title: String?, description: String?, status: String?) {
        val sets = mutableListOf<String>()
        val params = mutableListOf<Any>()
        if (title != null) {
            sets += "title = ?"
            params += title.trim()
        }
        if (description != null) {
            sets += "description = ?"
            params += description.trim()
        }
        if (status != null) {
            sets += "status = ?"
            params += status
        }
        if (sets.isEmpty()) return
        params += id
        jdbc.update("UPDATE projects SET ${sets.joinToString(", ")} WHERE id = ?", *params.toTypedArray())
    }

    fun deleteProject(id: UUID) {
        jdbc.update("DELETE FROM projects WHERE id = ?", id)
    }

    fun searchProjects(
        domain: String?,
        status: String?,
        q: String?,
        limit: Int,
        offset: Int,
    ): List<ProjectDto> {
        val where = mutableListOf<String>()
        val params = mutableListOf<Any>()
        if (!domain.isNullOrBlank()) {
            where += "p.domain = ?"
            params += domain.trim()
        }
        if (!status.isNullOrBlank()) {
            where += "p.status = ?"
            params += status.trim()
        }
        if (!q.isNullOrBlank()) {
            where += "(p.title ILIKE ? OR p.description ILIKE ?)"
            val pattern = "%${q.trim()}%"
            params += pattern
            params += pattern
        }
        val whereSql = if (where.isEmpty()) "" else "WHERE ${where.joinToString(" AND ")}"
        params += (limit + 1)
        params += offset

        return jdbc.query(
            """
            SELECT p.id, p.owner_id, p.title, p.domain, p.description, p.status, p.team_size, p.created_at, t.join_code
            FROM projects p
            LEFT JOIN teams t ON t.project_id = p.id
            $whereSql
            ORDER BY p.created_at DESC, p.id
            LIMIT ? OFFSET ?
            """.trimIndent(),
            projectRowMapper(true),
            *params.toTypedArray(),
        )
    }

    fun findTeamIdByProjectId(projectId: UUID): UUID? = jdbc.query(
        "SELECT id FROM teams WHERE project_id = ?",
        { rs, _ -> rs.getUuid("id") },
        projectId,
    ).firstOrNull()

    fun isMember(teamId: UUID, userId: UUID): Boolean = (jdbc.queryForObject(
        "SELECT COUNT(*) FROM team_members WHERE team_id = ? AND user_id = ? AND status = 'active'",
        Int::class.java,
        teamId,
        userId,
    ) ?: 0) > 0

    /** Upserts a membership row; an existing active member is never downgraded (see the WHERE clause). */
    fun addTeamMember(teamId: UUID, userId: UUID, role: String, status: String) {
        jdbc.update(
            """
            INSERT INTO team_members (team_id, user_id, role, status)
            VALUES (?, ?, ?, ?)
            ON CONFLICT (team_id, user_id) DO UPDATE SET status = EXCLUDED.status, role = EXCLUDED.role
            WHERE team_members.status <> 'active'
            """.trimIndent(),
            teamId,
            userId,
            role,
            status,
        )
    }

    fun memberStatus(teamId: UUID, userId: UUID): String? = jdbc.query(
        "SELECT status FROM team_members WHERE team_id = ? AND user_id = ?",
        { rs, _ -> rs.getString("status") },
        teamId,
        userId,
    ).firstOrNull()

    fun findActiveMemberIds(teamId: UUID): List<UUID> = jdbc.query(
        "SELECT user_id FROM team_members WHERE team_id = ? AND status = 'active'",
        { rs, _ -> rs.getUuid("user_id") },
        teamId,
    )

    fun countActiveMembers(teamId: UUID): Int = jdbc.queryForObject(
        "SELECT COUNT(*) FROM team_members WHERE team_id = ? AND status = 'active'",
        Int::class.java,
        teamId,
    ) ?: 0

    fun findByOwner(ownerId: UUID): List<ProjectDto> = jdbc.query(
        """
        SELECT p.id, p.owner_id, p.title, p.domain, p.description, p.status, p.team_size, p.created_at, t.join_code
        FROM projects p
        LEFT JOIN teams t ON t.project_id = p.id
        WHERE p.owner_id = ?
        ORDER BY p.created_at DESC
        """.trimIndent(),
        projectRowMapper(true),
        ownerId,
    )

    /** Project ids (from [projectIds]) whose team [userId] is an active member of. */
    fun memberProjectIds(userId: UUID, projectIds: Collection<UUID>): Set<UUID> {
        if (projectIds.isEmpty()) return emptySet()
        val placeholders = projectIds.joinToString(",") { "?" }
        return jdbc.query(
            """
            SELECT t.project_id FROM teams t
            JOIN team_members tm ON tm.team_id = t.id
            WHERE tm.user_id = ? AND tm.status = 'active' AND t.project_id IN ($placeholders)
            """.trimIndent(),
            { rs, _ -> rs.getUuid("project_id") },
            userId,
            *projectIds.toTypedArray(),
        ).toSet()
    }
}

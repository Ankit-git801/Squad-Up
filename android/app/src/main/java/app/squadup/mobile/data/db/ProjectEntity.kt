package app.squadup.mobile.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import app.squadup.mobile.data.models.ProjectDto
import app.squadup.mobile.data.models.UserProfileDto

@Entity(tableName = "cached_projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val domain: String,
    val description: String,
    val status: String,
    val teamSize: Int,
    val memberCount: Int,
    val ownerName: String,
    val viewerIsMember: Boolean,
    val createdAt: String,
)

fun ProjectDto.toEntity() = ProjectEntity(
    id = id, title = title, domain = domain, description = description, status = status, teamSize = teamSize,
    memberCount = memberCount, ownerName = owner?.name.orEmpty(), viewerIsMember = viewerIsMember, createdAt = createdAt,
)

fun ProjectEntity.toDto() = ProjectDto(
    id = id, title = title, domain = domain, description = description, status = status, teamSize = teamSize,
    memberCount = memberCount, owner = UserProfileDto(name = ownerName), viewerIsMember = viewerIsMember, createdAt = createdAt,
)

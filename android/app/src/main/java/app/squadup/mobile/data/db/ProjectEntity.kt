package app.squadup.mobile.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val domain: String,
    val description: String,
    val status: String,
    val teamSize: Int,
    val ownerName: String,
    val joinCode: String?,
    val createdAt: String
)

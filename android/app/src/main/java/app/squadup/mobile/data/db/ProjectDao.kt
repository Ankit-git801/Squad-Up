package app.squadup.mobile.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface ProjectDao {

    @Query("SELECT * FROM cached_projects ORDER BY createdAt DESC")
    suspend fun getAll(): List<ProjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(projects: List<ProjectEntity>)

    @Query("DELETE FROM cached_projects")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(projects: List<ProjectEntity>) {
        clearAll()
        insertAll(projects)
    }
}

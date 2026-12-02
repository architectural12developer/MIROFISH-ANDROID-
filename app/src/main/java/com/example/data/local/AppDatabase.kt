package com.example.data.local

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val documentName: String,
    val status: String, // "Borrador", "Analizando", "Simulando", "Completado"
    val remoteProjectId: String? = null,
    val graphId: String? = null,
    val simulationId: String? = null,
    val reportId: String? = null,
    val taskId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "simulation_logs")
data class SimulationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val roundNumber: Int,
    val message: String,
    val agentName: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY createdAt DESC")
    fun getAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :projectId")
    suspend fun getProjectById(projectId: Long): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Delete
    suspend fun deleteProject(project: ProjectEntity)
}

@Dao
interface SimulationDao {
    @Query("SELECT * FROM simulation_logs WHERE projectId = :projectId ORDER BY roundNumber ASC, timestamp ASC")
    fun getLogsForProject(projectId: Long): Flow<List<SimulationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SimulationLogEntity)

    @Query("DELETE FROM simulation_logs WHERE projectId = :projectId")
    suspend fun clearLogsForProject(projectId: Long)
}

@Database(entities = [ProjectEntity::class, SimulationLogEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun simulationDao(): SimulationDao

    companion object {
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mirofish_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

package com.example.data.local

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val documentName: String,
    val status: String,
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

@Database(
    entities = [ProjectEntity::class, SimulationLogEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun simulationDao(): SimulationDao

    companion object {
        /**
         * Adds the remote MiroFish identifiers to existing projects without dropping
         * projects or simulation logs created by version 1 of the app.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN remoteProjectId TEXT")
                db.execSQL("ALTER TABLE projects ADD COLUMN graphId TEXT")
                db.execSQL("ALTER TABLE projects ADD COLUMN simulationId TEXT")
                db.execSQL("ALTER TABLE projects ADD COLUMN reportId TEXT")
                db.execSQL("ALTER TABLE projects ADD COLUMN taskId TEXT")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mirofish_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    // Never use fallbackToDestructiveMigration(): it can erase user data.
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

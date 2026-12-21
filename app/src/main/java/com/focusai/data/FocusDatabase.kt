package com.focusai.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query(
        """SELECT * FROM tasks
           ORDER BY isCompleted ASC,
                    CASE WHEN dueEpochDay IS NULL THEN 1 ELSE 0 END,
                    dueEpochDay ASC, priority DESC, createdAtMillis DESC"""
    )
    fun observeAll(): Flow<List<TaskEntity>>

    @Insert
    suspend fun insert(task: TaskEntity)

    @Query(
        """UPDATE tasks SET isCompleted = :completed,
           completedAtMillis = :completedAt WHERE id = :id"""
    )
    suspend fun setCompleted(id: String, completed: Boolean, completedAt: Long?)

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TaskEntity?

    @Transaction
    suspend fun completeAndRepeat(id: String, completed: Boolean) {
        val task = getById(id) ?: return
        setCompleted(id, completed, if (completed) System.currentTimeMillis() else null)
        if (completed) task.nextOccurrence()?.let { insert(it) }
    }

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}

@Dao
interface UsageDao {
    @Query("SELECT * FROM daily_usage WHERE date >= :fromDate ORDER BY date DESC")
    fun observeSince(fromDate: String): Flow<List<DailyUsageEntity>>

    @Query("SELECT * FROM daily_usage WHERE date = :date ORDER BY durationMillis DESC")
    suspend fun getForDate(date: String): List<DailyUsageEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM daily_usage_days WHERE date = :date)")
    suspend fun hasSnapshot(date: String): Boolean

    @Query("DELETE FROM daily_usage WHERE date = :date")
    suspend fun deleteDate(date: String)

    @Query("DELETE FROM daily_usage_days WHERE date = :date")
    suspend fun deleteSnapshot(date: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rows: List<DailyUsageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: DailyUsageSnapshotEntity)

    @Transaction
    suspend fun replaceDate(date: String, rows: List<DailyUsageEntity>) {
        deleteDate(date)
        insertSnapshot(DailyUsageSnapshotEntity(date, System.currentTimeMillis()))
        if (rows.isNotEmpty()) insertAll(rows)
    }

    @Query("DELETE FROM daily_usage")
    suspend fun deleteAll()

    @Query("DELETE FROM daily_usage_days")
    suspend fun deleteAllSnapshots()
}

@Entity(tableName = "app_goals")
data class AppGoalEntity(
    @androidx.room.PrimaryKey val packageName: String,
    val limitMinutes: Int,
    val enabled: Boolean = true
)

@Dao
interface AppGoalDao {
    @Query("SELECT * FROM app_goals WHERE enabled = 1")
    fun observeEnabled(): Flow<List<AppGoalEntity>>

    @Query("SELECT * FROM app_goals")
    fun observeAll(): Flow<List<AppGoalEntity>>

    @Query("SELECT * FROM app_goals WHERE enabled = 1")
    suspend fun getEnabledOnce(): List<AppGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: AppGoalEntity)

    @Query("UPDATE app_goals SET enabled = :enabled WHERE packageName = :packageName")
    suspend fun setEnabled(packageName: String, enabled: Boolean)

    @Query("DELETE FROM app_goals WHERE packageName = :packageName")
    suspend fun delete(packageName: String)

    @Query("DELETE FROM app_goals")
    suspend fun deleteAll()
}

@Database(
    entities = [
        TaskEntity::class,
        DailyUsageEntity::class,
        DailyUsageSnapshotEntity::class,
        AppGoalEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class FocusDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun usageDao(): UsageDao
    abstract fun appGoalDao(): AppGoalDao
}

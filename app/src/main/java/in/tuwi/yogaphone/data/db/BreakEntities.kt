package `in`.tuwi.yogaphone.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "planned_breaks")
data class PlannedBreakEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val startMillis: Long,
    val endMillis: Long,
    /** Comma-separated package names, or ALL for every distracting app. */
    val apps: String = "ALL",
    val includeShorts: Boolean = false,
    val createdAt: Long,
    /** Cancellation before the start and ending a live break both use the actual ending instant. */
    val endedEarlyAt: Long? = null,
)

@Dao
interface PlannedBreakDao {
    @Insert suspend fun insert(value: PlannedBreakEntity): Long
    @Upsert suspend fun save(value: PlannedBreakEntity)
    @Query("SELECT * FROM planned_breaks WHERE id = :id") suspend fun get(id: Long): PlannedBreakEntity?
    @Query("SELECT * FROM planned_breaks ORDER BY startMillis") fun observeAll(): Flow<List<PlannedBreakEntity>>
    @Query("SELECT * FROM planned_breaks ORDER BY startMillis") suspend fun all(): List<PlannedBreakEntity>
    @Query("""
        SELECT * FROM planned_breaks
        WHERE startMillis <= :now AND endMillis > :now
          AND (endedEarlyAt IS NULL OR endedEarlyAt > :now)
        ORDER BY startMillis DESC LIMIT 1
    """)
    suspend fun activeAt(now: Long): PlannedBreakEntity?
    @Query("SELECT * FROM planned_breaks WHERE startMillis >= :from AND startMillis < :until")
    suspend fun startingBetween(from: Long, until: Long): List<PlannedBreakEntity>
}

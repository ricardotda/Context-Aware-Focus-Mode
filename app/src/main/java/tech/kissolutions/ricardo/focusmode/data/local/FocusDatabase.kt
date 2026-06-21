package tech.kissolutions.ricardo.focusmode.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Insert
import androidx.room.Index
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import tech.kissolutions.ricardo.focusmode.domain.DistractionReason
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey val id: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long?,
)

@Entity(
    tableName = "distraction_events",
    foreignKeys = [
        ForeignKey(
            entity = FocusSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["sessionId"])],
)
data class DistractionEventEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val reason: DistractionReason,
    val value: Float,
    val threshold: Float,
    val timestampMillis: Long,
)

data class SessionWithEvents(
    @androidx.room.Embedded val session: FocusSessionEntity,
    @androidx.room.Relation(
        parentColumn = "id",
        entityColumn = "sessionId",
    )
    val events: List<DistractionEventEntity>,
)

@Dao
interface FocusSessionDao {
    @Transaction
    @Query("SELECT * FROM focus_sessions ORDER BY startedAtMillis DESC")
    fun observeSessions(): Flow<List<SessionWithEvents>>

    @Transaction
    @Query("SELECT * FROM focus_sessions WHERE id = :id")
    suspend fun getSession(id: String): SessionWithEvents?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: FocusSessionEntity)

    @Query("DELETE FROM distraction_events WHERE sessionId = :sessionId")
    suspend fun deleteEvents(sessionId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<DistractionEventEntity>)
}

@Database(
    entities = [FocusSessionEntity::class, DistractionEventEntity::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(FocusTypeConverters::class)
abstract class FocusDatabase : RoomDatabase() {
    abstract fun focusSessionDao(): FocusSessionDao
}

class FocusTypeConverters {
    @TypeConverter
    fun distractionReasonToString(reason: DistractionReason): String = reason.name

    @TypeConverter
    fun stringToDistractionReason(value: String): DistractionReason = DistractionReason.valueOf(value)
}

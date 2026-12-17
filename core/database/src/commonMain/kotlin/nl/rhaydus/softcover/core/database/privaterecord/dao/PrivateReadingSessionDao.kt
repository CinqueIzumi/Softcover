package nl.rhaydus.softcover.core.database.privaterecord.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateReadingSessionEntity

@Dao
interface PrivateReadingSessionDao {
    @Insert
    suspend fun insert(entity: PrivateReadingSessionEntity): Long

    @Update
    suspend fun update(entity: PrivateReadingSessionEntity)

    @Query("DELETE FROM reading_sessions WHERE userId = :userId AND id = :id")
    suspend fun deleteById(
        userId: Int,
        id: Long,
    )

    @Query("SELECT * FROM reading_sessions WHERE userId = :userId AND bookId = :bookId ORDER BY startedAt DESC")
    fun observeByBookId(
        userId: Int,
        bookId: Int,
    ): Flow<List<PrivateReadingSessionEntity>>

    @Query("SELECT * FROM reading_sessions WHERE userId = :userId ORDER BY startedAt DESC")
    fun observeAll(userId: Int): Flow<List<PrivateReadingSessionEntity>>

    @Query(
        "SELECT * FROM reading_sessions WHERE userId = :userId AND endedAt IS NULL ORDER BY startedAt DESC LIMIT 1",
    )
    fun observeActive(userId: Int): Flow<PrivateReadingSessionEntity?>

    @Query("SELECT * FROM reading_sessions WHERE userId = :userId AND id = :id LIMIT 1")
    fun observeById(
        userId: Int,
        id: Long,
    ): Flow<PrivateReadingSessionEntity?>
}

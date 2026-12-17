package nl.rhaydus.softcover.core.database.privaterecord.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateMoodMomentEntity

@Dao
interface PrivateMoodMomentsDao {
    @Query("SELECT * FROM mood_moments WHERE userId = :userId")
    fun observeAll(userId: Int): Flow<List<PrivateMoodMomentEntity>>

    @Query("SELECT * FROM mood_moments WHERE userId = :userId AND bookId = :bookId")
    fun observe(
        userId: Int,
        bookId: Int,
    ): Flow<List<PrivateMoodMomentEntity>>

    @Insert
    suspend fun insert(entity: PrivateMoodMomentEntity): Long

    @Update
    suspend fun update(entity: PrivateMoodMomentEntity)

    @Query("DELETE FROM mood_moments WHERE userId = :userId AND id = :id")
    suspend fun delete(
        userId: Int,
        id: Long,
    )
}

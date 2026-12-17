package nl.rhaydus.softcover.core.database.privaterecord.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateDidNotFinishReasonsEntity

@Dao
interface PrivateDidNotFinishReasonsDao {
    @Query("SELECT * FROM did_not_finish_reasons WHERE userId = :userId")
    fun observeAll(userId: Int): Flow<List<PrivateDidNotFinishReasonsEntity>>

    @Query("SELECT * FROM did_not_finish_reasons WHERE userId = :userId AND bookId = :bookId")
    fun observe(
        userId: Int,
        bookId: Int,
    ): Flow<PrivateDidNotFinishReasonsEntity?>

    @Query("SELECT * FROM did_not_finish_reasons WHERE userId = :userId AND bookId = :bookId")
    suspend fun get(
        userId: Int,
        bookId: Int,
    ): PrivateDidNotFinishReasonsEntity?

    @Upsert
    suspend fun upsert(entity: PrivateDidNotFinishReasonsEntity)

    @Query("DELETE FROM did_not_finish_reasons WHERE userId = :userId AND bookId = :bookId")
    suspend fun delete(
        userId: Int,
        bookId: Int,
    )
}

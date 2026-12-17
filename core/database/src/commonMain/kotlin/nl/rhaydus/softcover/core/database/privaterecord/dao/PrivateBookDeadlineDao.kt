package nl.rhaydus.softcover.core.database.privaterecord.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookDeadlineEntity

@Dao
interface PrivateBookDeadlineDao {
    @Upsert
    suspend fun upsert(entity: PrivateBookDeadlineEntity)

    @Query("DELETE FROM book_deadlines WHERE userId = :userId AND bookId = :bookId")
    suspend fun deleteByBookId(
        userId: Int,
        bookId: Int,
    )

    @Query("SELECT * FROM book_deadlines WHERE userId = :userId AND bookId = :bookId LIMIT 1")
    fun observeByBookId(
        userId: Int,
        bookId: Int,
    ): Flow<PrivateBookDeadlineEntity?>

    @Query("SELECT * FROM book_deadlines WHERE userId = :userId")
    fun observeAll(userId: Int): Flow<List<PrivateBookDeadlineEntity>>
}

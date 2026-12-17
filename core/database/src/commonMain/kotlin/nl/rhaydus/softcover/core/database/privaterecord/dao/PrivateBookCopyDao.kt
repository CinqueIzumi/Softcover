package nl.rhaydus.softcover.core.database.privaterecord.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookCopyEntity

@Dao
interface PrivateBookCopyDao {
    @Query("SELECT * FROM book_copies WHERE userId = :userId")
    fun observeAll(userId: Int): Flow<List<PrivateBookCopyEntity>>

    @Query("SELECT * FROM book_copies WHERE userId = :userId AND bookId = :bookId")
    fun observe(
        userId: Int,
        bookId: Int,
    ): Flow<PrivateBookCopyEntity?>

    @Query("SELECT * FROM book_copies WHERE userId = :userId AND bookId = :bookId")
    suspend fun get(
        userId: Int,
        bookId: Int,
    ): PrivateBookCopyEntity?

    @Upsert
    suspend fun upsert(entity: PrivateBookCopyEntity)

    @Query("DELETE FROM book_copies WHERE userId = :userId AND bookId = :bookId")
    suspend fun delete(
        userId: Int,
        bookId: Int,
    )
}

package nl.rhaydus.softcover.core.database.privaterecord.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookTraitsEntity

@Dao
interface PrivateBookTraitsDao {
    @Query("SELECT * FROM book_traits WHERE userId = :userId AND bookId = :bookId")
    fun observe(
        userId: Int,
        bookId: Int,
    ): Flow<PrivateBookTraitsEntity?>

    @Query("SELECT * FROM book_traits WHERE userId = :userId")
    fun observeAll(userId: Int): Flow<List<PrivateBookTraitsEntity>>

    @Query("SELECT * FROM book_traits WHERE userId = :userId AND bookId = :bookId")
    suspend fun get(
        userId: Int,
        bookId: Int,
    ): PrivateBookTraitsEntity?

    @Upsert
    suspend fun upsert(entity: PrivateBookTraitsEntity)

    @Query("DELETE FROM book_traits WHERE userId = :userId AND bookId = :bookId")
    suspend fun delete(
        userId: Int,
        bookId: Int,
    )
}

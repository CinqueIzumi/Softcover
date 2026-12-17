package nl.rhaydus.softcover.core.database.privaterecord.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookMoodEntity

@Dao
interface PrivateBookMoodsDao {
    @Query("SELECT * FROM book_moods WHERE userId = :userId")
    fun observeAll(userId: Int): Flow<List<PrivateBookMoodEntity>>

    @Query("SELECT * FROM book_moods WHERE userId = :userId AND bookId = :bookId")
    fun observe(
        userId: Int,
        bookId: Int,
    ): Flow<List<PrivateBookMoodEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<PrivateBookMoodEntity>)

    @Query("DELETE FROM book_moods WHERE userId = :userId AND bookId = :bookId")
    suspend fun deleteForBook(
        userId: Int,
        bookId: Int,
    )

    @Transaction
    suspend fun replaceForBook(
        userId: Int,
        bookId: Int,
        entities: List<PrivateBookMoodEntity>,
    ) {
        deleteForBook(
            userId = userId,
            bookId = bookId,
        )

        insertAll(entities = entities)
    }
}

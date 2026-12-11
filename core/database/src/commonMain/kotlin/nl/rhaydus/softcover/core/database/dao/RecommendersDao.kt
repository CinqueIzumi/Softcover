package nl.rhaydus.softcover.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.model.BookRecommendationEntity
import nl.rhaydus.softcover.core.database.model.NewRecommenderLink
import nl.rhaydus.softcover.core.database.model.RecommenderCountRow
import nl.rhaydus.softcover.core.database.model.RecommenderEntity

@Dao
interface RecommendersDao {
    @Query("SELECT * FROM recommenders")
    fun observeAll(): Flow<List<RecommenderEntity>>

    @Query("SELECT * FROM recommenders WHERE id = :id")
    fun observe(id: Long): Flow<RecommenderEntity?>

    @Query("SELECT * FROM book_recommendations")
    fun observeAllBookRecommendations(): Flow<List<BookRecommendationEntity>>

    @Query(
        """
            SELECT recommenderId, COUNT(*) AS bookCount FROM book_recommendations AS r
            WHERE EXISTS(SELECT 1 FROM user_books AS u WHERE u.bookId = r.bookId)
            OR EXISTS(SELECT 1 FROM list_books AS l WHERE l.bookId = r.bookId)
            GROUP BY recommenderId
            """,
    )
    fun observeLibraryRecommendationCounts(): Flow<List<RecommenderCountRow>>

    @Query("SELECT * FROM book_recommendations WHERE bookId = :bookId")
    fun observeForBook(bookId: Int): Flow<List<BookRecommendationEntity>>

    @Query("SELECT * FROM book_recommendations WHERE recommenderId = :recommenderId")
    fun observeForRecommender(recommenderId: Long): Flow<List<BookRecommendationEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM recommenders WHERE nameKey = :nameKey AND id != :excludedId)")
    suspend fun isNameTaken(
        nameKey: String,
        excludedId: Long,
    ): Boolean

    @Insert
    suspend fun insert(entity: RecommenderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllBookRecommendations(entities: List<BookRecommendationEntity>)

    @Update
    suspend fun update(entity: RecommenderEntity)

    @Query("DELETE FROM recommenders WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM book_recommendations WHERE bookId = :bookId")
    suspend fun deleteForBook(bookId: Int)

    @Transaction
    suspend fun saveForBook(
        bookId: Int,
        existing: List<BookRecommendationEntity>,
        newPeople: List<NewRecommenderLink>,
        unlinkedPeople: List<RecommenderEntity>,
    ) {
        val created = newPeople.map { link ->
            BookRecommendationEntity(
                bookId = bookId,
                recommenderId = insert(entity = link.recommender),
                note = link.note,
            )
        }

        unlinkedPeople.forEach { insert(entity = it) }

        deleteForBook(bookId = bookId)
        insertAllBookRecommendations(entities = existing + created)
    }
}

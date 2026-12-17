package nl.rhaydus.softcover.core.database.privaterecord.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookRecommendationEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateNewRecommenderLink
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateRecommenderEntity

@Dao
interface PrivateRecommendersDao {
    @Query("SELECT * FROM recommenders WHERE userId = :userId")
    fun observeAll(userId: Int): Flow<List<PrivateRecommenderEntity>>

    @Query("SELECT * FROM recommenders WHERE userId = :userId AND id = :id")
    fun observe(
        userId: Int,
        id: Long,
    ): Flow<PrivateRecommenderEntity?>

    @Query("SELECT * FROM book_recommendations WHERE userId = :userId")
    fun observeAllBookRecommendations(userId: Int): Flow<List<PrivateBookRecommendationEntity>>

    @Query("SELECT * FROM book_recommendations WHERE userId = :userId AND bookId = :bookId")
    fun observeForBook(
        userId: Int,
        bookId: Int,
    ): Flow<List<PrivateBookRecommendationEntity>>

    @Query("SELECT * FROM book_recommendations WHERE userId = :userId AND recommenderId = :recommenderId")
    fun observeForRecommender(
        userId: Int,
        recommenderId: Long,
    ): Flow<List<PrivateBookRecommendationEntity>>

    @Query(
        "SELECT EXISTS(SELECT 1 FROM recommenders WHERE userId = :userId AND nameKey = :nameKey AND id != :excludedId)",
    )
    suspend fun isNameTaken(
        userId: Int,
        nameKey: String,
        excludedId: Long,
    ): Boolean

    @Insert
    suspend fun insert(entity: PrivateRecommenderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllBookRecommendations(entities: List<PrivateBookRecommendationEntity>)

    @Update
    suspend fun update(entity: PrivateRecommenderEntity)

    @Query("DELETE FROM recommenders WHERE userId = :userId AND id = :id")
    suspend fun delete(
        userId: Int,
        id: Long,
    )

    @Query("DELETE FROM book_recommendations WHERE userId = :userId AND bookId = :bookId")
    suspend fun deleteForBook(
        userId: Int,
        bookId: Int,
    )

    @Transaction
    suspend fun saveForBook(
        userId: Int,
        bookId: Int,
        existing: List<PrivateBookRecommendationEntity>,
        newPeople: List<PrivateNewRecommenderLink>,
        unlinkedPeople: List<PrivateRecommenderEntity>,
    ) {
        val created = newPeople.map { link ->
            PrivateBookRecommendationEntity(
                userId = userId,
                bookId = bookId,
                recommenderId = insert(entity = link.recommender),
                note = link.note,
            )
        }

        unlinkedPeople.forEach { insert(entity = it) }

        deleteForBook(
            userId = userId,
            bookId = bookId,
        )

        insertAllBookRecommendations(entities = existing + created)
    }
}

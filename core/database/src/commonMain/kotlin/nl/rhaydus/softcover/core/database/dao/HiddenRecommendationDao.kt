package nl.rhaydus.softcover.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.model.HiddenRecommendationEntity

@Dao
interface HiddenRecommendationDao {
    @Query("SELECT * FROM hidden_recommendations ORDER BY bookId")
    fun hiddenRecommendationsPagingSource(): PagingSource<Int, HiddenRecommendationEntity>

    @Query("SELECT COUNT(*) FROM hidden_recommendations")
    fun observeHiddenRecommendationsCount(): Flow<Int>

    @Query("SELECT bookId FROM hidden_recommendations WHERE bookId IN (:bookIds)")
    fun observeHiddenBookIdsAmong(bookIds: List<Int>): Flow<List<Int>>

    @Upsert
    suspend fun hide(entity: HiddenRecommendationEntity)

    @Query("DELETE FROM hidden_recommendations WHERE bookId = :bookId")
    suspend fun restore(bookId: Int)
}

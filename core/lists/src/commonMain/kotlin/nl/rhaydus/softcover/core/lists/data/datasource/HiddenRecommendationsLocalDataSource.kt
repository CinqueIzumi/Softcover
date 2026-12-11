package nl.rhaydus.softcover.core.lists.data.datasource

import androidx.paging.Pager
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.database.dao.HiddenRecommendationDao
import nl.rhaydus.softcover.core.database.model.HiddenRecommendationEntity
import nl.rhaydus.softcover.core.database.paging.libraryPagingConfig

internal interface HiddenRecommendationsLocalDataSource {
    val hiddenRecommendations: Flow<PagingData<HiddenRecommendationEntity>>
    val hiddenRecommendationsCount: Flow<Int>

    fun observeHiddenBookIdsAmong(ids: Collection<Int>): Flow<Set<Int>>

    suspend fun hide(entity: HiddenRecommendationEntity)

    suspend fun restore(bookId: Int)
}

internal class HiddenRecommendationsLocalDataSourceImpl(
    private val dao: HiddenRecommendationDao,
) : HiddenRecommendationsLocalDataSource {
    override val hiddenRecommendations: Flow<PagingData<HiddenRecommendationEntity>> =
        Pager(config = libraryPagingConfig) { dao.hiddenRecommendationsPagingSource() }.flow

    override val hiddenRecommendationsCount: Flow<Int> = dao.observeHiddenRecommendationsCount().distinctUntilChanged()

    override fun observeHiddenBookIdsAmong(ids: Collection<Int>): Flow<Set<Int>> = dao
        .observeHiddenBookIdsAmong(bookIds = ids.distinct())
        .map { hiddenIds -> hiddenIds.toSet() }
        .distinctUntilChanged()

    override suspend fun hide(entity: HiddenRecommendationEntity) {
        dao.hide(entity = entity)
    }

    override suspend fun restore(bookId: Int) {
        dao.restore(bookId = bookId)
    }
}

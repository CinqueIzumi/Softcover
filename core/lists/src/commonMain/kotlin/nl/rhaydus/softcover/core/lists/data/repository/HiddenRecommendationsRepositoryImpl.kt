package nl.rhaydus.softcover.core.lists.data.repository

import androidx.paging.PagingData
import androidx.paging.map
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.lists.data.datasource.HiddenRecommendationsLocalDataSource
import nl.rhaydus.softcover.core.lists.data.mapper.toEntity
import nl.rhaydus.softcover.core.lists.data.mapper.toModel
import nl.rhaydus.softcover.core.lists.domain.model.HiddenRecommendation
import nl.rhaydus.softcover.core.lists.domain.repository.HiddenRecommendationsRepository

internal class HiddenRecommendationsRepositoryImpl(
    private val localDataSource: HiddenRecommendationsLocalDataSource,
) : HiddenRecommendationsRepository {
    override val hiddenRecommendations: Flow<PagingData<HiddenRecommendation>> =
        localDataSource.hiddenRecommendations.map { page -> page.map { it.toModel() } }

    override val hiddenRecommendationsCount: Flow<Int> = localDataSource.hiddenRecommendationsCount

    override fun observeHiddenBookIdsAmong(ids: Collection<Int>): Flow<Set<Int>> =
        localDataSource.observeHiddenBookIdsAmong(ids = ids)

    override suspend fun hide(book: HiddenRecommendation) {
        localDataSource.hide(entity = book.toEntity())
    }

    override suspend fun restore(bookId: Int) {
        localDataSource.restore(bookId = bookId)
    }
}

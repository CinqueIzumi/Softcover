package nl.rhaydus.softcover.core.lists.domain.repository

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.lists.domain.model.HiddenRecommendation

interface HiddenRecommendationsRepository {
    val hiddenRecommendations: Flow<PagingData<HiddenRecommendation>>
    val hiddenRecommendationsCount: Flow<Int>

    fun observeHiddenBookIdsAmong(ids: Collection<Int>): Flow<Set<Int>>

    suspend fun hide(book: HiddenRecommendation)

    suspend fun restore(bookId: Int)
}

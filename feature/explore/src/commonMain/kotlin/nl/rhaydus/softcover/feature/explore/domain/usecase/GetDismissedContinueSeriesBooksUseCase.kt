package nl.rhaydus.softcover.feature.explore.domain.usecase

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.feature.explore.domain.model.DismissedSeriesBook
import nl.rhaydus.softcover.feature.explore.domain.repository.ExploreRepository

class GetDismissedContinueSeriesBooksUseCase(
    private val exploreRepository: ExploreRepository,
) {
    operator fun invoke(): Flow<PagingData<DismissedSeriesBook>> = exploreRepository.dismissedContinueSeriesBooks
}

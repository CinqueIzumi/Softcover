package nl.rhaydus.softcover.core.profile.domain.usecase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.profile.domain.mapper.countExcludedReads
import nl.rhaydus.softcover.core.profile.domain.mapper.quickestOrNull
import nl.rhaydus.softcover.core.profile.domain.mapper.toReadDurations
import nl.rhaydus.softcover.core.profile.domain.mapper.toTimeToFinish
import nl.rhaydus.softcover.core.profile.domain.model.QuickestRead
import nl.rhaydus.softcover.core.profile.domain.model.TimeToFinish

class ObserveTimeToFinishUseCase internal constructor(
    private val booksRepository: BooksRepository,
    private val appDispatchers: AppDispatchers,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(range: StatsRange): Flow<TimeToFinish> = booksRepository
        .observeReadHistories()
        .map { histories ->
            val durations = histories.toReadDurations(range)

            val timeToFinish = durations.toTimeToFinish(excludedReadCount = histories.countExcludedReads(range))

            timeToFinish to durations.quickestOrNull()
        }
        .distinctUntilChanged()
        .flatMapLatest { (timeToFinish, quickest) ->
            if (quickest == null) return@flatMapLatest flowOf(timeToFinish)

            booksRepository
                .observeBooksByIds(ids = listOf(quickest.bookId))
                .map { books ->
                    timeToFinish.copy(
                        quickestRead = books.firstOrNull()?.let { book ->
                            QuickestRead(
                                book = book,
                                duration = quickest,
                            )
                        },
                    )
                }
        }
        .flowOn(appDispatchers.default)
        .distinctUntilChanged()
}

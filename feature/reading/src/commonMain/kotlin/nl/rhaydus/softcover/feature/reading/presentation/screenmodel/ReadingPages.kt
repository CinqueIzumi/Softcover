package nl.rhaydus.softcover.feature.reading.presentation.screenmodel

import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import nl.rhaydus.softcover.feature.reading.presentation.mapper.toAlsoReadingCard
import nl.rhaydus.softcover.feature.reading.presentation.mapper.toOnHoldCard
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingBookCard
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingCardInputs
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingScreenUiState

internal fun ReadingScreenDependencies.alsoReadingCardPages(
    state: Flow<ReadingScreenUiState>,
): Flow<PagingData<ReadingBookCard>> {
    val pages = observeInProgressPageUseCase(
        status = UserBookStatus.CURRENTLY_READING,
        skip = 1,
    ).cachedIn(coroutineScope)

    val inputs = state
        .map {
            ReadingCardInputs(
                dateStyle = it.dateStyle,
                failedMutationBookIds = it.failedMutationBookIds,
                canStartSession = it.canStartSession,
            )
        }
        .distinctUntilChanged()

    return combine(
        pages,
        inputs,
    ) { page, cardInputs ->
        page.map { shelfBook ->
            ReadingBookCard(
                model = shelfBook.toAlsoReadingCard(inputs = cardInputs),
                book = shelfBook.book,
            )
        }
    }
}

internal fun ReadingScreenDependencies.onHoldCardPages(): Flow<PagingData<ReadingBookCard>> =
    observeInProgressPageUseCase(status = UserBookStatus.PAUSED)
        .map { page ->
            page.map { shelfBook ->
                ReadingBookCard(
                    model = shelfBook.book.toOnHoldCard(),
                    book = shelfBook.book,
                )
            }
        }
        .cachedIn(coroutineScope)

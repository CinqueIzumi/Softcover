package nl.rhaydus.softcover.core.profile.domain.usecase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.lists.domain.repository.ListsRepository
import nl.rhaydus.softcover.core.profile.domain.mapper.toLongestWaiting
import nl.rhaydus.softcover.core.profile.domain.mapper.toWaitingCandidates
import nl.rhaydus.softcover.core.profile.domain.model.LongestWaiting

class ObserveLongestWaitingUseCase internal constructor(
    private val booksRepository: BooksRepository,
    private val listsRepository: ListsRepository,
    private val appDispatchers: AppDispatchers,
) {
    /** Re-emits when the library or the lists change; the aggregation runs off the main thread. */
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<LongestWaiting> {
        val ownedListId: Flow<Int?> = listsRepository
            .observeListSummaries()
            .map { summaries -> summaries.firstOrNull { it.isOwned }?.id }
            .distinctUntilChanged()

        val ownedEntries = ownedListId.flatMapLatest { listId ->
            if (listId == null) {
                flowOf(null to emptyList())
            } else {
                listsRepository.observeListEntries(listId = listId).map { entries -> listId to entries }
            }
        }

        return combine(
            booksRepository.observeReadHistories(),
            ownedEntries,
        ) { histories, (listId, entries) ->
            toWaitingCandidates(
                histories = histories,
                ownedEntries = entries,
                ownedListId = listId,
            )
        }
            .distinctUntilChanged()
            .flatMapLatest { candidates ->
                val ids = listOfNotNull(
                    candidates.onList?.bookId,
                    candidates.onShelf?.bookId,
                )

                if (ids.isEmpty()) {
                    flowOf(candidates.toLongestWaiting(books = emptyList()))
                } else {
                    booksRepository
                        .observeBooksByIds(ids = ids)
                        .map { books -> candidates.toLongestWaiting(books = books) }
                }
            }
            .flowOn(appDispatchers.default)
            .distinctUntilChanged()
    }
}

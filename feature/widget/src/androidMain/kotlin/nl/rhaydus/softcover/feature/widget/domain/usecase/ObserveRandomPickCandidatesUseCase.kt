package nl.rhaydus.softcover.feature.widget.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.lists.domain.repository.ListsRepository
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickCandidates
import nl.rhaydus.softcover.feature.widget.domain.util.UNREAD_STATUSES

internal class ObserveRandomPickCandidatesUseCase(
    private val booksRepository: BooksRepository,
    private val listsRepository: ListsRepository,
) {
    operator fun invoke(): Flow<RandomPickCandidates> = combine(
        listsRepository.observeListSummaries(),
        booksRepository.observeStatusPoolSummary(status = BookStatus.WantToRead),
        listsRepository.observeListPoolSummaries(statuses = UNREAD_STATUSES),
    ) { lists, wantToRead, unreadOnLists ->
        RandomPickCandidates(
            lists = lists,
            wantToRead = wantToRead,
            unreadOnLists = unreadOnLists,
        )
    }.distinctUntilChanged()
}

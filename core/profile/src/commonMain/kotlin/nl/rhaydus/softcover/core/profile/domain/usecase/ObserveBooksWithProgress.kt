package nl.rhaydus.softcover.core.profile.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveProgressUpdatesUseCase
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.profile.domain.model.BooksWithProgress

internal val STARTED_STATUSES = setOf(
    BookStatus.Reading,
    BookStatus.Paused,
    BookStatus.Read,
    BookStatus.DidNotFinish,
)

internal fun observeBooksWithProgress(
    booksRepository: BooksRepository,
    observeProgressUpdatesUseCase: ObserveProgressUpdatesUseCase,
): Flow<BooksWithProgress> = combine(
    booksRepository.observeStatsBooks(statuses = STARTED_STATUSES),
    observeProgressUpdatesUseCase(),
) { books, updates ->
    BooksWithProgress(
        books = books,
        updates = updates,
    )
}

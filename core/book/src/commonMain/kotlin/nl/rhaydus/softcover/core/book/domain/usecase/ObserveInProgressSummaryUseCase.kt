package nl.rhaydus.softcover.core.book.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.InProgressSummary
import nl.rhaydus.softcover.core.domain.model.UserBookStatus

class ObserveInProgressSummaryUseCase(
    private val booksRepository: BooksRepository,
) {
    operator fun invoke(status: UserBookStatus): Flow<InProgressSummary> =
        booksRepository.observeInProgressSummary(status = status)
}

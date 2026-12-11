package nl.rhaydus.softcover.core.profile.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveProgressUpdatesUseCase
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.profile.domain.model.PageCreditInputs

internal class ObservePageCreditInputsUseCase(
    private val observeProgressUpdatesUseCase: ObserveProgressUpdatesUseCase,
    private val booksRepository: BooksRepository,
) {
    /** Re-emits when a progress update, a Read book or a Did not finish book changes. */
    operator fun invoke(): Flow<PageCreditInputs> = combine(
        observeProgressUpdatesUseCase(),
        booksRepository.observeReadHistories(),
    ) { updates, histories ->
        PageCreditInputs(
            updates = updates,
            readBooks = histories.filter { it.status == BookStatus.Read },
            didNotFinishBooks = histories.filter { it.status == BookStatus.DidNotFinish },
        )
    }
}

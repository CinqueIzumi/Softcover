package nl.rhaydus.softcover.core.book.domain.usecase

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.ShelfBook
import nl.rhaydus.softcover.core.domain.model.UserBookStatus

class ObserveInProgressPageUseCase(
    private val booksRepository: BooksRepository,
) {
    operator fun invoke(
        status: UserBookStatus,
        skip: Int = 0,
    ): Flow<PagingData<ShelfBook>> = booksRepository.observeInProgressPage(
        status = status,
        skip = skip,
    )
}

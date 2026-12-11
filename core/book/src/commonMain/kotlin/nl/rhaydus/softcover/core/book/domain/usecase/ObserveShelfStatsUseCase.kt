package nl.rhaydus.softcover.core.book.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.BookShelf
import nl.rhaydus.softcover.core.domain.model.ShelfQuery
import nl.rhaydus.softcover.core.domain.model.ShelfStats

class ObserveShelfStatsUseCase(
    private val booksRepository: BooksRepository,
) {
    operator fun invoke(
        shelf: BookShelf,
        query: ShelfQuery,
    ): Flow<ShelfStats> = booksRepository.observeShelfStats(
        shelf = shelf,
        query = query,
    )
}

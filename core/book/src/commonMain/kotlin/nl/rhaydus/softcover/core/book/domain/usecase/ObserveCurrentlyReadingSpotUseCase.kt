package nl.rhaydus.softcover.core.book.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.ShelfSpot

class ObserveCurrentlyReadingSpotUseCase(
    private val booksRepository: BooksRepository,
) {
    operator fun invoke(preferredBookId: Int?): Flow<ShelfSpot?> =
        booksRepository.observeCurrentlyReadingSpot(preferredBookId = preferredBookId)
}

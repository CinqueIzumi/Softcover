package nl.rhaydus.softcover.core.book.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.SystemVibe
import nl.rhaydus.softcover.core.domain.model.SystemVibeDetails

class ObserveSystemVibeDetailsUseCase(
    private val booksRepository: BooksRepository,
) {
    operator fun invoke(vibe: SystemVibe): Flow<SystemVibeDetails?> =
        booksRepository.observeSystemVibeDetails(vibe = vibe)
}

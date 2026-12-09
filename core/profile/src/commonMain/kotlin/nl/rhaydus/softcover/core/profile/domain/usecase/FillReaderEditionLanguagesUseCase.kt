package nl.rhaydus.softcover.core.profile.domain.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.book.domain.usecase.FillEditionLanguagesUseCase

class FillReaderEditionLanguagesUseCase internal constructor(
    private val booksRepository: BooksRepository,
    private val fillEditionLanguagesUseCase: FillEditionLanguagesUseCase,
) {
    suspend operator fun invoke(): Result<Unit> = runCatchingLogged {
        val editionIds = booksRepository.getUnfetchedReaderEditionIds(statuses = STARTED_STATUSES)

        if (editionIds.isNotEmpty()) {
            fillEditionLanguagesUseCase(editionIds = editionIds).getOrThrow()
        }
    }
}

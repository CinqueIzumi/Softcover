package nl.rhaydus.softcover.core.book.domain.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.identity.domain.usecase.GetUserIdUseCase

class FillUnfetchedUserBooksUseCase internal constructor(
    private val booksRepository: BooksRepository,
    private val getUserIdUseCase: GetUserIdUseCase,
) {
    suspend operator fun invoke(): Result<Unit> = runCatchingLogged {
        booksRepository.fetchUnfetchedUserBooks(userId = getUserIdUseCase().getOrThrow())
    }
}

package nl.rhaydus.softcover.feature.widget.domain.util

import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickPool

internal class WantToReadPool(
    override val size: Int,
    private val booksRepository: BooksRepository,
) : RandomPickPool {
    override suspend fun contains(bookId: Int): Boolean = booksRepository.hasBookWithStatus(
        bookId = bookId,
        status = BookStatus.WantToRead,
    )

    override suspend fun bookIdAt(
        offset: Int,
        excludedBookId: Int?,
    ): Int? = booksRepository.getStatusPoolBookIdAt(
        status = BookStatus.WantToRead,
        offset = offset,
        excludedBookId = excludedBookId,
    )
}

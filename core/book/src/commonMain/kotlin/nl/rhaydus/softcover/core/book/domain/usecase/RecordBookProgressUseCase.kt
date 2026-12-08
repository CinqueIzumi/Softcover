package nl.rhaydus.softcover.core.book.domain.usecase

import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.progressReachesEnd

/**
 * Advances a book's reading progress, auto-completing it when the new position reaches the end of
 * the current edition.
 *
 * The success value is the [ShelfMutationOutcome] from the finish when the position reached the
 * end, or `null` when it merely advanced progress.
 */
class RecordBookProgressUseCase(
    private val markBookAsReadUseCase: MarkBookAsReadUseCase,
    private val resumeIfPausedUseCase: ResumeIfPausedUseCase,
    private val updateBookProgressUseCase: UpdateBookProgressUseCase,
) {
    suspend operator fun invoke(
        book: Book,
        newPage: Int? = null,
        newSeconds: Int? = null,
        actionAt: String? = null,
    ): Result<ShelfMutationOutcome?> {
        val finished: Boolean = book.progressReachesEnd(
            newPage = newPage,
            newSeconds = newSeconds,
        )

        return if (finished) {
            markBookAsReadUseCase(
                book = book,
                actionAt = actionAt,
            )
        } else {
            resumeIfPausedUseCase(book = book).fold(
                onSuccess = { resumedBook ->
                    updateBookProgressUseCase(
                        book = resumedBook,
                        newPage = newPage,
                        newSeconds = newSeconds,
                        actionAt = actionAt,
                    ).map { null }
                },
                onFailure = { error -> Result.failure(error) },
            )
        }
    }
}

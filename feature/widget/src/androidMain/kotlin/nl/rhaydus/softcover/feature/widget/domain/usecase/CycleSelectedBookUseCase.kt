package nl.rhaydus.softcover.feature.widget.domain.usecase

import kotlinx.coroutines.flow.firstOrNull
import nl.rhaydus.common.runCatchingCancellable
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.feature.widget.domain.repository.CurrentlyReadingRepository

internal class CycleSelectedBookUseCase(
    private val currentlyReadingRepository: CurrentlyReadingRepository,
    private val booksRepository: BooksRepository,
) {
    suspend operator fun invoke(
        appWidgetId: Int,
        step: Int,
    ): Result<Unit> = runCatchingCancellable {
        currentlyReadingRepository.updateSelectedBookId(appWidgetId = appWidgetId) { storedBookId ->
            val spot = booksRepository.observeCurrentlyReadingSpot(preferredBookId = storedBookId).firstOrNull()

            spot?.let {
                booksRepository.getCurrentlyReadingBookIdAt(position = (it.position + step).mod(it.count))
            }
        }
    }
}

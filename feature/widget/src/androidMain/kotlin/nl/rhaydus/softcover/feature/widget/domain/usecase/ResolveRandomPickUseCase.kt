package nl.rhaydus.softcover.feature.widget.domain.usecase

import nl.rhaydus.common.runCatchingCancellable
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.lists.domain.repository.ListsRepository
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickCandidates
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickResolution
import nl.rhaydus.softcover.feature.widget.domain.repository.RandomPickRepository
import nl.rhaydus.softcover.feature.widget.domain.util.poolFor

internal class ResolveRandomPickUseCase(
    private val randomPickRepository: RandomPickRepository,
    private val booksRepository: BooksRepository,
    private val listsRepository: ListsRepository,
) {
    suspend operator fun invoke(
        appWidgetId: Int,
        candidates: RandomPickCandidates,
    ): Result<RandomPickResolution> = runCatchingCancellable {
        randomPickRepository.resolve(appWidgetId = appWidgetId) { source ->
            candidates.poolFor(
                source = source,
                booksRepository = booksRepository,
                listsRepository = listsRepository,
            )
        }
    }
}

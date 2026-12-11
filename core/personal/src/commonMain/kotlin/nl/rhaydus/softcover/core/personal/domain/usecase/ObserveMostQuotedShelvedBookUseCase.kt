package nl.rhaydus.softcover.core.personal.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.personal.domain.model.QuotedBook
import nl.rhaydus.softcover.core.personal.domain.repository.QuoteRepository
import kotlin.time.Instant

class ObserveMostQuotedShelvedBookUseCase(
    private val repository: QuoteRepository,
) {
    operator fun invoke(window: OpenEndRange<Instant>): Flow<QuotedBook?> =
        repository.observeMostQuotedShelvedBook(window = window)
}

package nl.rhaydus.softcover.core.personal.domain.usecase

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.personal.domain.model.QuoteTally
import nl.rhaydus.softcover.core.personal.domain.repository.QuoteRepository
import kotlin.time.Instant

class ObserveQuoteTallyUseCase(
    private val repository: QuoteRepository,
) {
    operator fun invoke(window: OpenEndRange<Instant>): Flow<QuoteTally> = repository.observeQuoteTally(window = window)
}

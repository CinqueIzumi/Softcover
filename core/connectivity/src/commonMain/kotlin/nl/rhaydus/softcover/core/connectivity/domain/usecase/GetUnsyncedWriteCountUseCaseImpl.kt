package nl.rhaydus.softcover.core.connectivity.domain.usecase

import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.connectivity.data.store.PendingListWriteStore
import nl.rhaydus.softcover.core.connectivity.data.store.PendingQuoteWriteStore
import nl.rhaydus.softcover.core.connectivity.data.store.PendingUserBookWriteStore
import nl.rhaydus.softcover.core.domain.connectivity.GetUnsyncedWriteCountUseCase

internal class GetUnsyncedWriteCountUseCaseImpl(
    private val userBookWriteStore: PendingUserBookWriteStore,
    private val listWriteStore: PendingListWriteStore,
    private val quoteWriteStore: PendingQuoteWriteStore,
) : GetUnsyncedWriteCountUseCase {
    override suspend fun invoke(): Result<Int> = runCatchingLogged(context = "Counting unsynced writes failed") {
        userBookWriteStore.count() + listWriteStore.count() + quoteWriteStore.count()
    }
}

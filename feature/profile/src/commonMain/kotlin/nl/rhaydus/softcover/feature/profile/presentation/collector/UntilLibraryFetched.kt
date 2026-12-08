package nl.rhaydus.softcover.feature.profile.presentation.collector

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveUnfetchedUserBookCountUseCase

/**
 * Re-emits [this] as `null` until [isLibraryFetched] is true: Room answers a query over an unfilled library
 * with empty aggregates at once, and those must not be shown as the reader's real, empty stats.
 */
internal fun <T> Flow<T>.untilLibraryFetched(
    isLibraryFetched: Flow<Boolean>,
): Flow<T?> = combine(
    this,
    isLibraryFetched,
) { value, fetched ->
    value.takeIf { fetched }
}

internal fun ObserveUnfetchedUserBookCountUseCase.isLibraryFetched(): Flow<Boolean> = this()
    .map { unfetched -> unfetched == 0 }
    .distinctUntilChanged()

package nl.rhaydus.softcover.feature.library.presentation.screenmodel

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import nl.rhaydus.common.AppLog
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.ShelfFacets
import nl.rhaydus.softcover.core.domain.model.ShelfStats
import nl.rhaydus.softcover.feature.library.presentation.state.ShelfRequest
import nl.rhaydus.softcover.feature.library.presentation.state.ShelfSource

internal fun LibraryDependencies.observeStats(request: ShelfRequest): Flow<ShelfStats> = when (val source = request.source) {
    is ShelfSource.Books -> observeShelfStatsUseCase(
        shelf = source.shelf,
        query = request.query,
    )

    is ShelfSource.CustomList -> observeListStatsUseCase(
        listId = source.listId,
        query = request.query,
    )
}

internal fun LibraryDependencies.observeFacets(source: ShelfSource): Flow<ShelfFacets> = when (source) {
    is ShelfSource.Books -> observeShelfFacetsUseCase(shelf = source.shelf)
    is ShelfSource.CustomList -> observeListFacetsUseCase(listId = source.listId)
}

internal fun LibraryDependencies.observeBooks(ids: Collection<Int>): Flow<List<Book>> =
    if (ids.isEmpty()) flowOf(emptyList()) else observeBooksByIdsUseCase(ids = ids.toList())

internal suspend fun LibraryDependencies.loadBooks(ids: Collection<Int>): List<Book> = observeBooks(ids = ids)
    .catch { throwable ->
        AppLog.e(
            throwable,
            "Loading books $ids failed",
        )
    }
    .firstOrNull()
    .orEmpty()

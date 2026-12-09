package nl.rhaydus.softcover.feature.library.presentation.screenmodel

import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.flatMap
import androidx.paging.map
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.mapNotNull
import nl.rhaydus.softcover.feature.library.presentation.mapper.toLibraryBookCard
import nl.rhaydus.softcover.feature.library.presentation.mapper.toLibraryEditionCard
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryBookCard
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryEditionCard
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryUiState
import nl.rhaydus.softcover.feature.library.presentation.state.ShelfSource
import nl.rhaydus.softcover.feature.library.presentation.state.bookCardInputsFor
import nl.rhaydus.softcover.feature.library.presentation.state.editionCardInputsFor

@OptIn(ExperimentalCoroutinesApi::class)
internal fun LibraryDependencies.bookCardPages(
    tabId: String,
    state: Flow<LibraryUiState>,
): Flow<PagingData<LibraryBookCard>> {
    val pages = state
        .mapNotNull { it.shelfRequestFor(tabId = tabId) }
        .distinctUntilChanged()
        .flatMapLatest { request ->
            when (val source = request.source) {
                is ShelfSource.Books -> observeShelfPageUseCase(
                    shelf = source.shelf,
                    query = request.query,
                )

                is ShelfSource.CustomList -> emptyFlow()
            }
        }
        .cachedIn(coroutineScope)

    val inputs = state
        .mapNotNull { it.bookCardInputsFor(tabId = tabId) }
        .distinctUntilChanged()

    return combine(
        pages,
        inputs,
    ) { page, cardInputs ->
        page.map { shelfBook -> shelfBook.toLibraryBookCard(inputs = cardInputs) }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal fun LibraryDependencies.editionCardPages(
    tabId: String,
    state: Flow<LibraryUiState>,
): Flow<PagingData<LibraryEditionCard>> {
    val pages = state
        .mapNotNull { it.shelfRequestFor(tabId = tabId) }
        .distinctUntilChanged()
        .flatMapLatest { request ->
            when (val source = request.source) {
                is ShelfSource.Books -> emptyFlow()

                is ShelfSource.CustomList -> observeListPageUseCase(
                    listId = source.listId,
                    query = request.query,
                )
            }
        }
        .cachedIn(coroutineScope)

    val inputs = state
        .mapNotNull { it.editionCardInputsFor(tabId = tabId) }
        .distinctUntilChanged()

    return combine(
        pages,
        inputs,
    ) { page, cardInputs ->
        page.flatMap { listBook -> listOfNotNull(listBook.toLibraryEditionCard(inputs = cardInputs)) }
    }
}

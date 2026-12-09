package nl.rhaydus.softcover.feature.library.presentation.collector

import nl.rhaydus.softcover.core.component.cover.CoverVariant
import nl.rhaydus.softcover.core.component.lists.ChooseListsUiModel
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookListSummary
import nl.rhaydus.softcover.core.domain.model.ListEntry
import nl.rhaydus.softcover.core.presentation.model.inLibraryTabOrder
import nl.rhaydus.softcover.core.uibinding.cover.toCoverUiModel
import nl.rhaydus.softcover.core.uibinding.lists.toBulkChooseListsUiModel
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryUiState

/** The state the bulk choose-lists sheet is derived from. */
internal data class ChooseListsSnapshot(
    val selectedBookIds: Set<Int>,
    val listSummaries: List<BookListSummary>,
    val listEntries: List<ListEntry>,
    val listsBeingMutated: Set<Int>,
    val jacketBooks: List<Book>,
    val tabOrder: List<String>,
)

internal fun LibraryUiState.chooseListsSnapshot(
    listSummaries: List<BookListSummary>,
    listEntries: List<ListEntry>,
    jacketBooks: List<Book>,
    tabOrder: List<String>,
): ChooseListsSnapshot = ChooseListsSnapshot(
    selectedBookIds = selectedBookIds,
    listSummaries = listSummaries,
    listEntries = listEntries,
    listsBeingMutated = listsBeingMutated,
    jacketBooks = jacketBooks,
    tabOrder = tabOrder,
)

internal fun ChooseListsSnapshot.toUiModel(previous: ChooseListsUiModel?): ChooseListsUiModel? {
    if (selectedBookIds.isEmpty()) return null

    val covers = jacketBooks.map { book -> book.toCoverUiModel(variant = CoverVariant.StackedJacket) }

    return listSummaries.inLibraryTabOrder(tabOrder).toBulkChooseListsUiModel(
        entries = listEntries,
        bookIds = selectedBookIds,
        covers = covers,
        listsBeingMutated = listsBeingMutated,
        previous = previous,
    )
}

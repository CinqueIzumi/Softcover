package nl.rhaydus.softcover.feature.book_detail.presentation.collector

import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookListSummary
import nl.rhaydus.softcover.core.domain.model.ListEntry

internal data class ChooseListsSnapshot(
    val book: Book?,
    val listSummaries: List<BookListSummary>,
    val listEntries: List<ListEntry>,
    val listsBeingMutated: Set<Int>,
    val tabOrder: List<String>,
)

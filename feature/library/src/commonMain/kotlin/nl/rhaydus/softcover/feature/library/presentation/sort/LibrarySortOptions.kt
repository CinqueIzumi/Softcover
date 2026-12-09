package nl.rhaydus.softcover.feature.library.presentation.sort

import nl.rhaydus.softcover.core.domain.model.BookListSummary
import nl.rhaydus.softcover.core.domain.model.LibrarySortMode
import nl.rhaydus.softcover.core.domain.model.ShelfFacets
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import nl.rhaydus.softcover.core.presentation.model.LibraryTab

/**
 * The sort modes the Arrange sheet should offer for [tab], given [state]. Two layers of gating
 * apply, in order:
 *
 * 1. **Shelf-shape rules**: custom lists only offer the edition-sortable modes (plus ORDER once the
 *    list is ranked); the All and Did Not Finish shelves have no single position to attach MANUAL
 *    to; ORDER is custom-list only everywhere else.
 * 2. **Content gating**: PROGRESS and DEADLINE_URGENCY only appear when the shelf actually has
 *    in-progress books or tracked deadlines, and DATE_FINISHED only appears where finished books
 *    exist — offering a sort with nothing to differentiate by is a dead end for the user.
 *
 * [facets] describe the whole shelf, not the search/filter-narrowed result, so the offered sorts
 * don't flicker as the user types into search; null (not yet collected) offers no gated mode.
 */
internal fun librarySortOptions(
    tab: LibraryTab,
    listSummaries: List<BookListSummary>,
    facets: ShelfFacets?,
): List<LibrarySortMode> {
    if (tab is LibraryTab.CustomList) {
        val ordered = listOf(
            LibrarySortMode.DATE_ADDED,
            LibrarySortMode.TITLE,
            LibrarySortMode.AUTHOR,
            LibrarySortMode.PAGE_COUNT,
            LibrarySortMode.RELEASE_DATE,
        )

        val isRanked = listSummaries.firstOrNull { it.id == tab.listId }?.ranked == true

        return if (isRanked) listOf(LibrarySortMode.ORDER) + ordered else ordered
    }

    val isAllTab = tab.id == LibraryTab.All.id
    val isDidNotFinishTab = tab.id == LibraryTab.Status.of(UserBookStatus.DID_NOT_FINISH).id

    val shelfShaped = if (isAllTab || isDidNotFinishTab) {
        LibrarySortMode.entries.filter { it != LibrarySortMode.MANUAL && it != LibrarySortMode.ORDER }
    } else {
        LibrarySortMode.entries.filter { it != LibrarySortMode.ORDER }
    }

    val hasInProgress = facets?.hasInProgress == true
    val hasFinished = facets?.hasFinished == true
    val hasDeadlines = facets?.hasDeadline == true

    return shelfShaped.filter { mode ->
        when (mode) {
            LibrarySortMode.PROGRESS -> hasInProgress
            LibrarySortMode.DEADLINE_URGENCY -> hasDeadlines
            LibrarySortMode.DATE_FINISHED -> hasFinished
            else -> true
        }
    }
}

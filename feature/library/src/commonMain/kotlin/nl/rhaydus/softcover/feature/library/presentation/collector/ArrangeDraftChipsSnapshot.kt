package nl.rhaydus.softcover.feature.library.presentation.collector

import kotlinx.collections.immutable.ImmutableList
import nl.rhaydus.softcover.core.domain.model.BookListSummary
import nl.rhaydus.softcover.core.domain.model.ShelfFacets
import nl.rhaydus.softcover.core.presentation.model.LibraryTab
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryArrangeChips
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryArrangeDraft
import nl.rhaydus.softcover.feature.library.presentation.state.buildLibraryArrangeChips

/**
 * The state slice the Arrange sheet's chip models are derived from. The derived chips are
 * deliberately absent, so a self-write can't retrigger the derivation.
 */
internal data class ArrangeDraftChipsSnapshot(
    val draft: LibraryArrangeDraft?,
    val visibleTabs: ImmutableList<LibraryTab>,
    val listSummaries: ImmutableList<BookListSummary>,
    val facets: ShelfFacets?,
) {
    fun compute(): LibraryArrangeChips {
        val draft = draft
            ?: return LibraryArrangeChips.Empty

        return buildLibraryArrangeChips(
            draft = draft,
            visibleTabs = visibleTabs,
            listSummaries = listSummaries,
            facets = facets,
        )
    }
}

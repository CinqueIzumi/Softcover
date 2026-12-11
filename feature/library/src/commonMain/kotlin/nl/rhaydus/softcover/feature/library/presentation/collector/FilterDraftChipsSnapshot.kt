package nl.rhaydus.softcover.feature.library.presentation.collector

import kotlinx.collections.immutable.ImmutableMap
import nl.rhaydus.softcover.core.domain.model.ShelfFacets
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryFilterChips
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryFilterDraft
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryFilterOptions
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryFilterSheetSelection
import nl.rhaydus.softcover.feature.library.presentation.state.buildLibraryFilterSheetSelection
import nl.rhaydus.softcover.feature.library.presentation.state.toFilterOptions

/**
 * The state slice the Filter sheet's resolved chip models are derived from. The resolved selection
 * is deliberately absent, so a self-write can't retrigger the derivation.
 */
internal data class FilterDraftChipsSnapshot(
    val draft: LibraryFilterDraft?,
    val filterChipsByTab: ImmutableMap<String, LibraryFilterChips>,
    val facets: ShelfFacets?,
    val resultCount: Int,
) {
    fun compute(): LibraryFilterSheetSelection? {
        val draft = draft ?: return null

        return buildLibraryFilterSheetSelection(
            chips = filterChipsByTab[draft.tabId] ?: LibraryFilterChips(),
            options = facets?.toFilterOptions() ?: LibraryFilterOptions(),
            draft = draft,
            resultCount = resultCount,
        )
    }
}

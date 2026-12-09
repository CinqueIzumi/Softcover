package nl.rhaydus.softcover.feature.library.presentation.collector

import nl.rhaydus.softcover.core.domain.model.ShelfFacets
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryFilterChips
import nl.rhaydus.softcover.feature.library.presentation.state.buildLibraryFilterChips
import nl.rhaydus.softcover.feature.library.presentation.state.toFilterOptions

/**
 * The state field the Filter sheet's chip models are derived from. The derived chips are
 * deliberately absent, so a self-write can't retrigger the derivation.
 */
internal data class FilterChipModelsSnapshot(
    val facetsByTab: Map<String, ShelfFacets>,
) {
    fun compute(): Map<String, LibraryFilterChips> =
        facetsByTab.mapValues { (_, facets) -> buildLibraryFilterChips(options = facets.toFilterOptions()) }
}

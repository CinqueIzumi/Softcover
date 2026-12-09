package nl.rhaydus.softcover.feature.library.presentation.state

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.component.bookcard.BookCardSet
import nl.rhaydus.softcover.core.domain.model.LibraryGridLayout

/**
 * One tab's cards in visible order, with the [layout] they were built for. The grid lays out by
 * [layout], not by the live setting, so a layout switch never draws cards in a shape they were not
 * built for.
 */
@Immutable
internal data class LibraryTabCards<out T : Any>(
    val layout: LibraryGridLayout,
    val set: BookCardSet<T>,
)

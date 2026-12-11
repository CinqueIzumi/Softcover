package nl.rhaydus.softcover.feature.library.presentation.state

import nl.rhaydus.softcover.core.component.bookcard.BookCardDecorations
import nl.rhaydus.softcover.core.domain.model.LibraryGridLayout
import nl.rhaydus.softcover.core.presentation.model.LibraryTab

internal data class EditionCardInputs(
    val layout: LibraryGridLayout,
    val press: BookCardDecorations.Press,
)

internal fun LibraryUiState.editionCardInputsFor(tabId: String): EditionCardInputs? {
    val tab = visibleTabs.firstOrNull { it.id == tabId } as? LibraryTab.CustomList ?: return null

    val rearranging = isEditionListRearranging(
        sortMode = sortModeFor(tabId = tabId),
        isRanked = listSummaries.firstOrNull { it.id == tab.listId }?.ranked == true,
        isRearranging = isRearranging,
    )

    return EditionCardInputs(
        layout = gridLayout,
        press = if (rearranging) BookCardDecorations.Press.None else BookCardDecorations.Press.Tap,
    )
}

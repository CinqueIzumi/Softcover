package nl.rhaydus.softcover.feature.library.presentation.state

import nl.rhaydus.softcover.core.component.bookcard.BookCardDecorations
import nl.rhaydus.softcover.core.domain.model.DateStyle
import nl.rhaydus.softcover.core.domain.model.LibraryGridLayout

internal data class BookCardInputs(
    val layout: LibraryGridLayout,
    val press: BookCardDecorations.Press,
    val selectionMode: Boolean,
    val selectedBookIds: Set<Int>,
    val dateStyle: DateStyle,
)

internal fun LibraryUiState.bookCardInputsFor(tabId: String): BookCardInputs? {
    val tab = visibleTabs.firstOrNull { it.id == tabId } ?: return null

    val rearranging = bookReorderStatusFor(
        tab = tab,
        sortMode = sortModeFor(tabId = tabId),
        selectionMode = selectionMode,
        isRearranging = isRearranging,
    ) != null

    return BookCardInputs(
        layout = gridLayout,
        press = when {
            rearranging -> BookCardDecorations.Press.None
            selectionMode -> BookCardDecorations.Press.Tap
            else -> BookCardDecorations.Press.TapAndLongPress
        },
        selectionMode = selectionMode,
        selectedBookIds = selectedBookIds,
        dateStyle = dateStyle,
    )
}

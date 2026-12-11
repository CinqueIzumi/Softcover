package nl.rhaydus.softcover.feature.library.presentation.mapper

import nl.rhaydus.softcover.core.component.bookcard.BookCardSelection
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.ListBook
import nl.rhaydus.softcover.core.domain.model.ShelfBook
import nl.rhaydus.softcover.feature.library.presentation.state.BookCardInputs
import nl.rhaydus.softcover.feature.library.presentation.state.EditionCardInputs
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryBookCard
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryBookMenuUiModel
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryEditionCard

internal fun ShelfBook.toLibraryBookCard(inputs: BookCardInputs): LibraryBookCard = LibraryBookCard(
    model = book.toBookCard(
        layout = inputs.layout,
        press = inputs.press,
        selection = if (inputs.selectionMode) {
            BookCardSelection.Multiple(selected = book.id in inputs.selectedBookIds)
        } else {
            null
        },
        deadline = deadline,
        dateStyle = inputs.dateStyle,
        userTags = userTags,
    ),
    book = book,
    layout = inputs.layout,
    menu = LibraryBookMenuUiModel(
        isRead = book.status == BookStatus.Read,
        isPaused = book.isPaused,
    ),
)

internal fun ListBook.toLibraryEditionCard(inputs: EditionCardInputs): LibraryEditionCard? {
    val shown = shownEdition ?: return null

    val edition = if (shown.url == null && shown.localImagePath == null) {
        shown.copy(url = book?.coverUrl)
    } else {
        shown
    }

    return LibraryEditionCard(
        model = edition.toEditionCard(
            layout = inputs.layout,
            press = inputs.press,
            userTags = userTags,
        ),
        edition = edition,
        listBookId = listBookId,
        layout = inputs.layout,
    )
}

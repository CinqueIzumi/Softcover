package nl.rhaydus.softcover.feature.library.presentation.state

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.component.bookcard.BookCardUiModel
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.LibraryGridLayout

@Immutable
internal data class LibraryBookCard(
    val model: BookCardUiModel,
    val book: Book,
    val layout: LibraryGridLayout,
    val menu: LibraryBookMenuUiModel,
)

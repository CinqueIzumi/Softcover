package nl.rhaydus.softcover.feature.library.presentation.state

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.component.bookcard.BookCardUiModel
import nl.rhaydus.softcover.core.domain.model.BookEdition
import nl.rhaydus.softcover.core.domain.model.LibraryGridLayout

@Immutable
internal data class LibraryEditionCard(
    val model: BookCardUiModel,
    val edition: BookEdition,
    val listBookId: Int,
    val layout: LibraryGridLayout,
)

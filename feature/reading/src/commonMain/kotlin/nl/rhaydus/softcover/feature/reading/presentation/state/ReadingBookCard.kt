package nl.rhaydus.softcover.feature.reading.presentation.state

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.component.bookcard.BookCardUiModel
import nl.rhaydus.softcover.core.domain.model.Book

@Immutable
internal data class ReadingBookCard(
    val model: BookCardUiModel,
    val book: Book,
)

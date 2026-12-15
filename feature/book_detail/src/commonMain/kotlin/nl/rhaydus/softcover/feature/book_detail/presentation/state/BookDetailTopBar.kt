package nl.rhaydus.softcover.feature.book_detail.presentation.state

import nl.rhaydus.softcover.core.component.topbar.TopBarSurface
import nl.rhaydus.softcover.core.component.topbar.TopBarUiModel
import nl.rhaydus.softcover.core.domain.model.Book

internal fun topBarFor(title: String?): TopBarUiModel = TopBarUiModel(
    title = title,
    surface = TopBarSurface.Opaque,
)

/**
 * This state holding [book]. A book that arrives shelved retires [BookDetailUiState.pendingShelfStatus],
 * since the stored status now speaks.
 */
internal fun BookDetailUiState.withBook(book: Book?): BookDetailUiState = copy(
    book = book,
    pendingShelfStatus = if (book?.userBook != null) null else pendingShelfStatus,
)

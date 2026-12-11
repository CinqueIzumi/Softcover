package nl.rhaydus.softcover.feature.reading.presentation.screen.section

import androidx.paging.compose.LazyPagingItems
import nl.rhaydus.designsystem.component.LazyItemMutationAnimator
import nl.rhaydus.designsystem.component.StaggeredEntryCoordinator
import nl.rhaydus.softcover.core.component.bookcard.BookCardSet
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingBookCard

internal class AlsoReadingShelf(
    val pages: LazyPagingItems<ReadingBookCard>,
    val showStandIns: Boolean,
    val cardSet: BookCardSet<Book>,
    val animator: LazyItemMutationAnimator,
    val entry: StaggeredEntryCoordinator,
)

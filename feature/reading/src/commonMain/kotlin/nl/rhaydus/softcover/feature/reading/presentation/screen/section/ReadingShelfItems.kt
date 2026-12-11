package nl.rhaydus.softcover.feature.reading.presentation.screen.section

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.designsystem.component.rememberLazyItemMutationAnimator
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.bookcard.BookCard
import nl.rhaydus.softcover.core.component.bookcard.BookCardEvent
import nl.rhaydus.softcover.core.component.bookcard.BookCardKey
import nl.rhaydus.softcover.core.component.bookcard.BookCardSet
import nl.rhaydus.softcover.core.component.bookcard.bookCardHandOver
import nl.rhaydus.softcover.core.component.bookcard.lazyKey
import nl.rhaydus.softcover.core.component.bookcard.rememberBookCardEntryCoordinator
import nl.rhaydus.softcover.core.component.bookcard.toBookCardSet
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.ShelfBook
import nl.rhaydus.softcover.feature.reading.presentation.action.OnToggleOnHoldFoldAction
import nl.rhaydus.softcover.feature.reading.presentation.action.ReadingAction
import nl.rhaydus.softcover.feature.reading.presentation.mapper.ALSO_READING_STAND_IN_CARDS
import nl.rhaydus.softcover.feature.reading.presentation.screen.MarkAsReadController
import nl.rhaydus.softcover.feature.reading.presentation.screen.markAsReadSlide
import nl.rhaydus.softcover.feature.reading.presentation.state.OnHoldFoldUiModel
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingBookCard

@Composable
internal fun rememberLoadedCards(pages: LazyPagingItems<ReadingBookCard>): List<ReadingBookCard> {
    val snapshot = pages.itemSnapshotList

    return remember(snapshot) { snapshot.items }
}

@Composable
internal fun rememberLoadedCardSet(pages: LazyPagingItems<ReadingBookCard>): BookCardSet<Book> {
    val loaded = rememberLoadedCards(pages = pages)

    return remember(loaded) { loaded.map { it.model to it.book }.toBookCardSet() }
}

@Composable
internal fun rememberNightstandBooks(
    featured: ShelfBook?,
    alsoReading: LazyPagingItems<ReadingBookCard>,
): ImmutableList<Book> {
    val loaded = rememberLoadedCards(pages = alsoReading)

    return remember(featured, loaded) {
        (listOfNotNull(featured?.book) + loaded.map(ReadingBookCard::book)).toImmutableList()
    }
}

@Composable
internal fun rememberAlsoReadingShelf(
    pages: LazyPagingItems<ReadingBookCard>,
    isLoading: Boolean,
): AlsoReadingShelf {
    val cardSet = rememberLoadedCardSet(pages = pages)

    val showStandIns = isLoading || pages.itemCount == 0

    val animator = rememberLazyItemMutationAnimator(
        keys = remember(cardSet) { cardSet.cards.map { it.key.lazyKey } },
    )

    val entry = rememberBookCardEntryCoordinator(
        cards = if (showStandIns) ALSO_READING_STAND_IN_CARDS else cardSet.cards,
        key = "reading:rest",
    )

    return AlsoReadingShelf(
        pages = pages,
        showStandIns = showStandIns,
        cardSet = cardSet,
        animator = animator,
        entry = entry,
    )
}

internal fun LazyListScope.alsoReadingItems(
    header: SectionHeaderUiModel,
    shelf: AlsoReadingShelf,
    controller: MarkAsReadController,
    onCardEvent: (BookCardEvent) -> Unit,
) {
    item(key = "also-reading-label") {
        AlsoReadingHeader(model = header)
    }

    if (shelf.showStandIns) {
        itemsIndexed(
            ALSO_READING_STAND_IN_CARDS,
            key = { _, card -> card.key.lazyKey },
        ) { index, card ->
            BookCard(
                model = card,
                onEvent = onCardEvent,
                modifier = Modifier.bookCardHandOver(
                    scope = this,
                    card = card,
                    animator = shelf.animator,
                    coordinator = shelf.entry,
                    index = index,
                ),
            )
        }

        return
    }

    items(
        count = shelf.pages.itemCount,
        key = { index -> shelf.pages.peek(index)?.model?.key?.lazyKey ?: "also-reading:placeholder:$index" },
    ) { index ->
        val card = shelf.pages[index]?.model ?: ALSO_READING_STAND_IN_CARDS.first()

        val bookId = (card.key as? BookCardKey.Book)?.bookId ?: return@items

        BookCard(
            model = card,
            onEvent = onCardEvent,
            modifier = Modifier
                .bookCardHandOver(
                    scope = this,
                    card = card,
                    animator = shelf.animator,
                    coordinator = shelf.entry,
                    index = index,
                )
                .markAsReadSlide(
                    controller = controller,
                    bookId = bookId,
                ),
        )
    }
}

internal fun LazyListScope.onHoldItems(
    fold: OnHoldFoldUiModel,
    pages: LazyPagingItems<ReadingBookCard>,
    runAction: (ReadingAction) -> Unit,
    onCardEvent: (BookCardEvent) -> Unit,
) {
    item(key = "on-hold") {
        Column(modifier = Modifier.animateItem()) {
            Spacer(modifier = Modifier.height(Spacing.section))

            OnHoldFoldRow(
                model = fold,
                onClick = { runAction(OnToggleOnHoldFoldAction) },
            )

            if (fold.folded.not()) {
                Spacer(modifier = Modifier.height(Spacing.md))
            }
        }
    }

    if (fold.folded) return

    items(
        count = pages.itemCount,
        key = { index -> "on-hold:" + (pages.peek(index)?.model?.key?.lazyKey ?: "placeholder:$index") },
    ) { index ->
        BookCard(
            model = pages[index]?.model ?: ALSO_READING_STAND_IN_CARDS.first(),
            onEvent = onCardEvent,
            modifier = Modifier.animateItem(),
        )
    }
}

package nl.rhaydus.softcover.feature.library.presentation.screen.section

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import nl.rhaydus.designsystem.component.rememberLazyItemMutationAnimator
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.bookcard.BookCard
import nl.rhaydus.softcover.core.component.bookcard.BookCardEvent
import nl.rhaydus.softcover.core.component.bookcard.bookCardHandOver
import nl.rhaydus.softcover.core.component.bookcard.lazyKey
import nl.rhaydus.softcover.core.component.bookcard.rememberBookCardEntryCoordinator
import nl.rhaydus.softcover.core.component.bookcard.rememberBookCardEventHandler
import nl.rhaydus.softcover.core.component.bookcard.toBookCardSet
import nl.rhaydus.softcover.core.component.haptics.rememberReorderHaptics
import nl.rhaydus.softcover.core.component.reorder.reorderLift
import nl.rhaydus.softcover.core.domain.model.BookEdition
import nl.rhaydus.softcover.core.presentation.prefetch.LocalBookDetailPrefetcher
import nl.rhaydus.softcover.feature.library.presentation.action.LibraryAction
import nl.rhaydus.softcover.feature.library.presentation.action.OnReorderListBooksAction
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryEditionCard
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryUiState
import nl.rhaydus.softcover.feature.library.presentation.state.isEditionListRearranging
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState
import nl.rhaydus.softcover.core.presentation.model.LibraryTab as LibraryContentTab

@Composable
internal fun EditionList(
    tab: LibraryContentTab.CustomList,
    state: LibraryUiState,
    pages: LazyPagingItems<LibraryEditionCard>,
    gridState: LazyGridState,
    onEditionClick: (BookEdition) -> Unit,
    runAction: (LibraryAction) -> Unit,
    columnsOverride: GridCells? = null,
) {
    if (state.tabStatsByTab[tab.id]?.itemCount == 0 && state.isLoading.not()) {
        state.emptyStatesByTab[tab.id]?.let { emptyState ->
            ScrollableEmptyState(model = emptyState)
        }

        return
    }

    val snapshot = pages.itemSnapshotList

    val loaded = remember(snapshot) { snapshot.items }

    val isShowingStandIns = pages.itemCount == 0

    val standIns = state.loadingCards.set.cards

    val visibleKeys = remember(snapshot, standIns) {
        if (snapshot.isEmpty()) {
            standIns.map { it.key.lazyKey }
        } else {
            snapshot.mapIndexed { index, item -> item?.model?.key?.lazyKey ?: placeholderKey(index = index) }
        }
    }

    val cardSet = remember(loaded) { loaded.map { it.model to it }.toBookCardSet() }

    val cardsByLazyKey = remember(loaded) { loaded.associateBy { it.model.key.lazyKey } }

    val listBookIdByLazyKey = remember(loaded) { loaded.associate { it.model.key.lazyKey to it.listBookId } }

    val layout = loaded.firstOrNull()?.layout ?: state.loadingCards.layout

    val sortMode = state.sortModeFor(tabId = tab.id)

    val isRanked = state.listSummaries.firstOrNull { it.id == tab.listId }?.ranked == true

    // ORDER sort renders display-only until the user enters rearrange mode. The grid is the
    // SAME node either way — items only gain a drag handle and drop their tap target — so
    // toggling rearrange never disposes and recomposes the grid, which would flash every cover
    // (each `AsyncImage` remounting and reloading).
    val isRearranging = isEditionListRearranging(
        sortMode = sortMode,
        isRanked = isRanked,
        isRearranging = state.isRearranging,
    ) && isShowingStandIns.not()

    val realKeys = remember(loaded) { loaded.map { it.model.key.lazyKey } }

    val animator = rememberLazyItemMutationAnimator(keys = realKeys)

    val entry = rememberBookCardEntryCoordinator(
        cards = if (isShowingStandIns) standIns else cardSet.cards,
        key = "library:editions:${tab.id}",
    )

    ScrollToTopOnVisibleSetChange(
        tabId = tab.id,
        sortMode = sortMode,
        sortDirection = state.sortDirectionFor(tabId = tab.id),
        filters = state.filtersFor(tabId = tab.id),
        visibleItemsKey = visibleKeys.firstOrNull()?.let(cardsByLazyKey::get)?.edition?.id ?: 0,
        gridState = gridState,
    )

    val reorderHaptics = rememberReorderHaptics()

    // Live shadow the reorder library mutates during a drag. Eagerly seeded and kept in
    // lock-step with the canonical list so the first frame is already correct — an empty seed
    // synced in only via the LaunchedEffect would blank the grid for a frame.
    val orderedKeys = remember { visibleKeys.toMutableStateList() }

    LaunchedEffect(visibleKeys) {
        if (orderedKeys.toList() != visibleKeys) {
            orderedKeys.clear()
            orderedKeys.addAll(visibleKeys)
        }
    }

    val prefetcher = LocalBookDetailPrefetcher.current

    // One handler for the whole grid; the cards route their events here by key.
    val onCardEvent = rememberBookCardEventHandler(
        set = cardSet,
    ) { event, libraryCard ->
        val edition = libraryCard.edition

        when (event) {
            is BookCardEvent.Clicked -> onEditionClick(edition)

            is BookCardEvent.PressStarted -> prefetcher?.prefetch(edition.bookId)

            is BookCardEvent.LongClicked,
            is BookCardEvent.TrailingClicked,
            is BookCardEvent.MenuClicked,
            is BookCardEvent.StartSessionClicked,
            is BookCardEvent.ShakeEnded,
            -> Unit
        }
    }

    val minTouchedIndex = remember { mutableIntStateOf(-1) }
    val maxTouchedIndex = remember { mutableIntStateOf(-1) }

    // Built for every list so the grid node is stable across the rearrange toggle. The reorder
    // callback only fires while a handle is attached (rearrange mode), so for unranked or
    // unordered lists it is inert. Persistence is range-scoped: unlike the built-in shelf path
    // (which writes a prefix `0..maxTouched`), Hardcover's web client rewrites only the
    // contiguous `[minTouched, maxTouched]` range, and we mirror that so two clients editing the
    // same list stay consistent.
    val reorderableState = rememberReorderableLazyGridState(lazyGridState = gridState) { from, to ->
        val fromIndex = orderedKeys.indexOf(from.key as String)
        val toIndex = orderedKeys.indexOf(to.key as String)

        if (fromIndex == -1 || toIndex == -1) return@rememberReorderableLazyGridState

        orderedKeys.add(
            toIndex,
            orderedKeys.removeAt(fromIndex),
        )

        reorderHaptics.moved(toIndex)

        val current = minTouchedIndex.intValue

        minTouchedIndex.intValue = if (current == -1) {
            minOf(
                fromIndex,
                toIndex,
            )
        } else {
            minOf(
                current,
                fromIndex,
                toIndex,
            )
        }

        maxTouchedIndex.intValue = maxOf(
            maxTouchedIndex.intValue,
            fromIndex,
            toIndex,
        )
    }

    // Display mode renders the canonical cards directly; only while rearranging do we render the
    // live shadow the drag mutates. At the toggle the two are equal, so the source swap keeps
    // every key stable — the grid node and every cover persist, no remount (no flash).
    val renderKeys = if (isRearranging) orderedKeys else visibleKeys

    LayoutGrid(
        layout = layout,
        gridState = gridState,
        columnsOverride = columnsOverride,
    ) {
        items(
            count = renderKeys.size,
            key = { index -> renderKeys[index] },
            contentType = { "edition" },
        ) { index ->
            val gridItemScope = this

            val itemKey = renderKeys[index]

            val libraryCard = when {
                isShowingStandIns -> null
                isRearranging -> cardsByLazyKey[itemKey]
                else -> pages[index]
            }

            val card = libraryCard?.model ?: standIns[index % standIns.size]

            ReorderableItem(
                state = reorderableState,
                key = itemKey,
                enabled = libraryCard != null,
            ) { isDragging ->
                // Built unconditionally so the per-item composable structure is identical whether
                // or not rearranging — only the drag-handle slot is toggled below, so the cover is
                // never remounted (no flash).
                val handleModifier = Modifier.draggableHandle(
                    onDragStarted = {
                        minTouchedIndex.intValue = -1
                        maxTouchedIndex.intValue = -1

                        reorderHaptics.lift()
                    },
                    onDragStopped = {
                        reorderHaptics.drop()

                        val min = minTouchedIndex.intValue
                        val max = maxTouchedIndex.intValue

                        if (isRearranging.not() || min < 0 || max < 0 || max >= orderedKeys.size) {
                            return@draggableHandle
                        }

                        val orderedListBookIds = orderedKeys
                            .subList(
                                min,
                                max + 1,
                            )
                            .mapNotNull(listBookIdByLazyKey::get)

                        if (orderedListBookIds.size != max - min + 1) {
                            // An unloaded placeholder row sits in the dragged range and has no
                            // list_books id — bail rather than write a partial range.
                            return@draggableHandle
                        }

                        runAction(
                            OnReorderListBooksAction(
                                listId = tab.listId,
                                startPosition = min,
                                orderedListBookIds = orderedListBookIds,
                            ),
                        )
                    },
                )

                val entryModifier = Modifier.bookCardHandOver(
                    scope = gridItemScope,
                    card = card,
                    animator = animator,
                    coordinator = entry,
                    index = index,
                ).reorderLift(
                    isDragging = isDragging,
                    outset = Spacing.xs,
                )

                BookCard(
                    model = card,
                    onEvent = onCardEvent,
                    modifier = entryModifier,
                    content = {
                        DragHandle(
                            visible = isRearranging,
                            modifier = handleModifier,
                        )
                    },
                )
            }
        }
    }
}

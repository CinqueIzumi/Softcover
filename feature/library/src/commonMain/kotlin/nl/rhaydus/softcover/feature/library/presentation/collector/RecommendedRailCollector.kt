package nl.rhaydus.softcover.feature.library.presentation.collector

import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.bookcard.BookCardRailUiModel
import nl.rhaydus.softcover.core.component.bookcard.BookCardSet
import nl.rhaydus.softcover.core.component.bookcard.toBookCardSet
import nl.rhaydus.softcover.core.domain.model.BookShelf
import nl.rhaydus.softcover.core.domain.model.LibrarySortMode
import nl.rhaydus.softcover.core.domain.model.LibrarySortSettings
import nl.rhaydus.softcover.core.domain.model.ShelfQuery
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import nl.rhaydus.softcover.core.presentation.model.LibraryTab
import nl.rhaydus.softcover.feature.library.presentation.event.LibraryEvent
import nl.rhaydus.softcover.feature.library.presentation.mapper.RECOMMENDED_STAND_IN_CARDS
import nl.rhaydus.softcover.feature.library.presentation.mapper.toRecommendedCard
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.LibraryDependencies
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryLocalVariables
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryRecommendedRail
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryUiState
import nl.rhaydus.softcover.feature.library.presentation.state.RecommendedRailPlacement
import nl.rhaydus.toad.ActionScope

private const val RECOMMENDED_SHELF_LIMIT = 5

private val WANT_TO_READ_TAB_ID = LibraryTab.Status.idFor(status = UserBookStatus.WANT_TO_READ)

internal class RecommendedRailCollector : LibraryCollector {
    override suspend fun onLaunch(
        scope: ActionScope<LibraryUiState, LibraryEvent, LibraryLocalVariables>,
        dependencies: LibraryDependencies,
    ) {
        val wantToReadShelfSize = dependencies.observeShelfStatsUseCase(
            shelf = BookShelf.Status(status = UserBookStatus.WANT_TO_READ),
            query = ShelfQuery(sort = LibrarySortSettings.defaultFor(mode = LibrarySortMode.DATE_ADDED)),
        ).map { it.itemCount }

        combine(scope.state, wantToReadShelfSize) { state, shelfSize ->
            RecommendedRailSnapshot(
                wantToReadCount = state.wantToReadCount(shelfSize = shelfSize),
                recommendedBooks = state.recommendedBooks,
                loadingRecommendedBooks = state.loadingRecommendedBooks,
                preparingRecommendedBooks = state.preparingRecommendedBooks,
                selectionMode = state.selectionMode,
                isRearranging = state.isRearranging,
            )
        }
            .distinctUntilChanged()
            .collectLatest { snapshot ->
                scope.setState {
                    it.copy(recommendedRailByTab = snapshot.toRails())
                }
            }
    }
}

private fun LibraryUiState.wantToReadCount(shelfSize: Int): Int? {
    if (visibleTabs.any { it.id == WANT_TO_READ_TAB_ID }.not()) return null

    return shelfSize.takeUnless { it == 0 && isLoading }
}

private fun RecommendedRailSnapshot.toRails(): ImmutableMap<String, LibraryRecommendedRail> {
    val shelfHasRoom = wantToReadCount != null && wantToReadCount < RECOMMENDED_SHELF_LIMIT
    val idle = selectionMode.not() && isRearranging.not()
    val hasContent = loadingRecommendedBooks || preparingRecommendedBooks || recommendedBooks.isNotEmpty()

    if (shelfHasRoom.not() || idle.not() || hasContent.not()) return persistentMapOf()

    val set = if (recommendedBooks.isEmpty()) {
        BookCardSet.standIns(RECOMMENDED_STAND_IN_CARDS)
    } else {
        recommendedBooks.map { book -> book.toRecommendedCard() to book }.toBookCardSet()
    }

    val underEmptyState = wantToReadCount == 0

    val rail = BookCardRailUiModel(
        set = set,
        cardWidth = 118.dp,
        staggerKey = "library:recommended",
        horizontalInset = if (underEmptyState) Spacing.gutter else 0.dp,
    )

    val placement = if (underEmptyState) {
        RecommendedRailPlacement.UnderEmptyState
    } else {
        RecommendedRailPlacement.UnderGrid
    }

    val wantToReadRail = LibraryRecommendedRail(
        rail = rail,
        placement = placement,
        cardsVisible = preparingRecommendedBooks.not(),
    )

    return persistentMapOf(WANT_TO_READ_TAB_ID to wantToReadRail)
}

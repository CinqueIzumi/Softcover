package nl.rhaydus.softcover.feature.explore.presentation.state

import kotlinx.collections.immutable.ImmutableList
import nl.rhaydus.softcover.core.component.bookcard.BookCardUiModel
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.state.EmptyStateUiModel
import nl.rhaydus.softcover.core.component.topbar.TopBarUiModel
import nl.rhaydus.softcover.feature.explore.presentation.mapper.HIDDEN_BOOK_STAND_IN_CARDS
import nl.rhaydus.softcover.feature.explore.presentation.mapper.HIDDEN_SERIES_STAND_IN_CARDS
import nl.rhaydus.softcover.feature.explore.presentation.model.HiddenGroupHeaderUiModel
import nl.rhaydus.toad.UiState

private const val HIDDEN_SUGGESTIONS_TITLE = "Hidden suggestions"

internal data class HiddenSuggestionsUiState(
    val hiddenBooksGroupHeader: HiddenGroupHeaderUiModel = HiddenGroupHeaderUiModel(
        header = SectionHeaderUiModel.Inline(
            eyebrow = "Hidden books",
            isLoading = true,
        ),
        count = "0",
        subline = "Hidden from Up next. Tap Restore to bring one back.",
    ),
    val hiddenSeriesGroupHeader: HiddenGroupHeaderUiModel = HiddenGroupHeaderUiModel(
        header = SectionHeaderUiModel.Inline(
            eyebrow = "Hidden series",
            isLoading = true,
        ),
        count = "0",
        subline = "A hidden series hides every book in it.",
    ),
    val hiddenRecommendationsGroupHeader: HiddenGroupHeaderUiModel = HiddenGroupHeaderUiModel(
        header = SectionHeaderUiModel.Inline(
            eyebrow = "Hidden recommendations",
            isLoading = true,
        ),
        count = "0",
        subline = "Hidden from Recommended for you and Top picks. Tap Restore to bring one back.",
    ),
    val emptyState: EmptyStateUiModel = EmptyStateUiModel(
        title = "Nothing hidden",
        body = "Books and series you hide from your suggestions end up here, in case you change your mind.",
    ),
    val intro: String = "Books and series you've hidden stay out of your suggestions on Explore and Library. " +
        "Restore one to see it again.",
    // Loading stand-ins for the rows until a group's count, or a page of its rows, has loaded.
    val bookStandIns: ImmutableList<BookCardUiModel> = HIDDEN_BOOK_STAND_IN_CARDS,
    val seriesStandIns: ImmutableList<BookCardUiModel> = HIDDEN_SERIES_STAND_IN_CARDS,
    val hiddenBooksCount: Int? = null,
    val hiddenSeriesCount: Int? = null,
    val hiddenRecommendationsCount: Int? = null,
    val topBar: TopBarUiModel = TopBarUiModel(
        title = HIDDEN_SUGGESTIONS_TITLE,
    ),
) : UiState {
    val isLoadingBooks: Boolean
        get() = hiddenBooksCount == null

    val isLoadingSeries: Boolean
        get() = hiddenSeriesCount == null

    val isLoadingRecommendations: Boolean
        get() = hiddenRecommendationsCount == null

    val isLoading: Boolean
        get() = isLoadingBooks || isLoadingSeries || isLoadingRecommendations

    val isEmpty: Boolean
        get() = isLoading.not() &&
            hiddenBooksCount == 0 &&
            hiddenSeriesCount == 0 &&
            hiddenRecommendationsCount == 0
}

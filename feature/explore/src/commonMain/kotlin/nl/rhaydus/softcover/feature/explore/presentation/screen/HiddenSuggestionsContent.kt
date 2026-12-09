package nl.rhaydus.softcover.feature.explore.presentation.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import kotlinx.collections.immutable.ImmutableList
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.bookcard.BookCard
import nl.rhaydus.softcover.core.component.bookcard.BookCardEvent
import nl.rhaydus.softcover.core.component.bookcard.BookCardUiModel
import nl.rhaydus.softcover.core.component.bookcard.lazyKey
import nl.rhaydus.softcover.core.component.header.SectionHeader
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography
import nl.rhaydus.softcover.core.designsystem.presentation.theme.tabularFigures
import nl.rhaydus.softcover.feature.explore.presentation.action.HiddenSuggestionsAction
import nl.rhaydus.softcover.feature.explore.presentation.model.HiddenGroupHeaderUiModel
import nl.rhaydus.softcover.feature.explore.presentation.model.HiddenSuggestionCard
import nl.rhaydus.softcover.feature.explore.presentation.state.HiddenSuggestionsUiState

/**
 * The Hidden-suggestions body as items of the caller's [androidx.compose.foundation.lazy.LazyColumn]: an
 * intro line, then the "Hidden books", "Hidden series" and "Hidden recommendations" groups, each omitted
 * entirely when its count is zero. The all-empty state ([HiddenSuggestionsUiState.isEmpty]) is not
 * rendered here; the screen layouts show it outside the list, where it can centre.
 */
internal fun LazyListScope.hiddenSuggestionsContent(
    state: HiddenSuggestionsUiState,
    books: LazyPagingItems<HiddenSuggestionCard>,
    series: LazyPagingItems<HiddenSuggestionCard>,
    recommendations: LazyPagingItems<HiddenSuggestionCard>,
    runAction: (HiddenSuggestionsAction) -> Unit,
) {
    item(
        key = "intro",
        contentType = "intro",
    ) {
        Column {
            SoftcoverText(
                text = state.intro,
                isLoading = state.isLoading,
                standIn = state.intro,
                style = MaterialTheme.editorialTypography.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(Spacing.xxxl))
        }
    }

    val hasBooksGroup = state.isLoadingBooks || (state.hiddenBooksCount ?: 0) > 0
    val hasSeriesGroup = state.isLoadingSeries || (state.hiddenSeriesCount ?: 0) > 0
    val hasRecommendationsGroup = state.isLoadingRecommendations || (state.hiddenRecommendationsCount ?: 0) > 0

    if (hasBooksGroup) {
        hiddenGroup(
            groupKey = "books",
            header = state.hiddenBooksGroupHeader,
            isLoading = state.isLoadingBooks,
            standIns = state.bookStandIns,
            pages = books,
            hasNextGroup = hasSeriesGroup || hasRecommendationsGroup,
            runAction = runAction,
        )
    }

    if (hasSeriesGroup) {
        hiddenGroup(
            groupKey = "series",
            header = state.hiddenSeriesGroupHeader,
            isLoading = state.isLoadingSeries,
            standIns = state.seriesStandIns,
            pages = series,
            hasNextGroup = hasRecommendationsGroup,
            runAction = runAction,
        )
    }

    if (hasRecommendationsGroup) {
        hiddenGroup(
            groupKey = "recommendations",
            header = state.hiddenRecommendationsGroupHeader,
            isLoading = state.isLoadingRecommendations,
            standIns = state.bookStandIns,
            pages = recommendations,
            hasNextGroup = false,
            runAction = runAction,
        )
    }
}

@Suppress("LongParameterList")
private fun LazyListScope.hiddenGroup(
    groupKey: String,
    header: HiddenGroupHeaderUiModel,
    isLoading: Boolean,
    standIns: ImmutableList<BookCardUiModel>,
    pages: LazyPagingItems<HiddenSuggestionCard>,
    hasNextGroup: Boolean,
    runAction: (HiddenSuggestionsAction) -> Unit,
) {
    item(
        key = "$groupKey:header",
        contentType = "header",
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HiddenSuggestionsGroupHeader(
                model = header,
                isLoading = isLoading,
            )

            Spacer(modifier = Modifier.height(Spacing.xs))
        }
    }

    if (isLoading) {
        items(
            count = standIns.size,
            key = { index -> "$groupKey:standIn:$index" },
            contentType = { "card" },
        ) { index ->
            BookCard(
                model = standIns[index],
                onEvent = {},
            )
        }
    } else {
        items(
            count = pages.itemCount,
            key = { index ->
                pages.peek(index)?.let { "$groupKey:${it.model.key.lazyKey}" } ?: "$groupKey:row:$index"
            },
            contentType = { "card" },
        ) { index ->
            val card = pages[index]

            BookCard(
                model = card?.model ?: standIns[index % standIns.size],
                onEvent = { event ->
                    if (card != null && event is BookCardEvent.Clicked) {
                        runAction(card.restore)
                    }
                },
                modifier = Modifier.animateItem(fadeOutSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
            )
        }
    }

    if (hasNextGroup) {
        item(
            key = "$groupKey:gap",
            contentType = "gap",
        ) {
            Spacer(modifier = Modifier.height(Spacing.section))
        }
    }
}

/**
 * The compact header opening each group within the page: [SectionHeader]'s [SectionHeaderUiModel.Inline]
 * register, with a demoted tabular-figure count trailing the eyebrow and a one-line italic subline
 * standing in for a headline (the screen's own title lives in the top bar). "Hidden books" / "Hidden
 * series" are the only two consumers today, so this stays screen-local; promote it to a shared component
 * only once a second screen needs the same "nested group inside an already-opened page" header shape.
 */
@Composable
private fun HiddenSuggestionsGroupHeader(
    model: HiddenGroupHeaderUiModel,
    isLoading: Boolean,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(model = model.header) {
            SoftcoverText(
                text = model.count,
                isLoading = isLoading,
                standIn = "00",
                style = MaterialTheme.editorialTypography.eyebrowSmall.tabularFigures(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(Spacing.xs))

        SoftcoverText(
            text = model.subline,
            isLoading = isLoading,
            standIn = model.subline,
            style = MaterialTheme.editorialTypography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

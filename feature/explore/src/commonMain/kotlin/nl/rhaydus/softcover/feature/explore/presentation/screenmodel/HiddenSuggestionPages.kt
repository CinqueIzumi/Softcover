package nl.rhaydus.softcover.feature.explore.presentation.screenmodel

import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.component.cover.CoverVariant
import nl.rhaydus.softcover.core.uibinding.cover.coverUiModelFromUrl
import nl.rhaydus.softcover.feature.explore.domain.model.DismissedSeries
import nl.rhaydus.softcover.feature.explore.presentation.action.OnRestoreRecommendedBookAction
import nl.rhaydus.softcover.feature.explore.presentation.action.OnUnblockBookAction
import nl.rhaydus.softcover.feature.explore.presentation.action.OnUnblockSeriesAction
import nl.rhaydus.softcover.feature.explore.presentation.mapper.toHiddenBookCard
import nl.rhaydus.softcover.feature.explore.presentation.mapper.toHiddenRecommendationCard
import nl.rhaydus.softcover.feature.explore.presentation.mapper.toHiddenSeriesCard
import nl.rhaydus.softcover.feature.explore.presentation.model.HiddenSuggestionCard

internal fun HiddenSuggestionsDependencies.hiddenBookPages(): Flow<PagingData<HiddenSuggestionCard>> =
    getDismissedContinueSeriesBooksUseCase()
        .map { page ->
            page.map { book ->
                val cover = coverUiModelFromUrl(
                    url = book.coverUrl,
                    title = book.title ?: "Hidden book",
                    variant = CoverVariant.Flat,
                )

                HiddenSuggestionCard(
                    model = book.toHiddenBookCard(cover = cover),
                    restore = OnUnblockBookAction(book = book),
                )
            }
        }
        .cachedIn(coroutineScope)

internal fun HiddenSuggestionsDependencies.hiddenSeriesPages(): Flow<PagingData<HiddenSuggestionCard>> =
    getDismissedContinueSeriesUseCase()
        .map { page ->
            page.map { entry ->
                val cover = coverUiModelFromUrl(
                    url = entry.coverUrl,
                    title = entry.seriesName ?: "Hidden series",
                    variant = CoverVariant.Flat,
                )

                HiddenSuggestionCard(
                    model = entry.toHiddenSeriesCard(cover = cover),
                    restore = entry.toUnblockAction(),
                )
            }
        }
        .cachedIn(coroutineScope)

internal fun HiddenSuggestionsDependencies.hiddenRecommendationPages(): Flow<PagingData<HiddenSuggestionCard>> =
    observeHiddenRecommendationsUseCase()
        .map { page ->
            page.map { book ->
                val cover = coverUiModelFromUrl(
                    url = book.coverUrl,
                    title = book.title ?: "Hidden book",
                    variant = CoverVariant.Flat,
                )

                HiddenSuggestionCard(
                    model = book.toHiddenRecommendationCard(cover = cover),
                    restore = OnRestoreRecommendedBookAction(book = book),
                )
            }
        }
        .cachedIn(coroutineScope)

private fun DismissedSeries.toUnblockAction() = OnUnblockSeriesAction(
    seriesId = seriesId,
    seriesName = seriesName,
    coverUrl = coverUrl,
    authorText = authorText,
    bookCount = bookCount,
)

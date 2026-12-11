package nl.rhaydus.softcover.feature.explore.presentation.collector

import nl.rhaydus.softcover.core.component.badge.CoverOverlayUiModel
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.feature.explore.domain.model.SeriesSuggestion

/** The state fields the explore rails' and search results' book card models are derived from. */
internal data class BookCardModelsSnapshot(
    val trendingBooks: List<Book>,
    val topPicksBooks: List<Book>,
    val recommendedBooks: List<Book>,
    val becauseYouReadBooks: List<Book>,
    val becauseYouReadGenre: String?,
    val continueSeriesBooks: List<SeriesSuggestion>,
    val queriedBooks: List<Book>,
    val unreleasedCoverOverlays: Map<Int, CoverOverlayUiModel>,
    val loadingTrendingBooks: Boolean,
    val loadingTopPicksBooks: Boolean,
    val preparingTopPicksBooks: Boolean,
    val loadingRecommendedBooks: Boolean,
    val preparingRecommendedBooks: Boolean,
    val loadingBecauseYouReadBooks: Boolean,
    val loadingContinueSeriesBooks: Boolean,
    val isLoading: Boolean,
)

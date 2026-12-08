package nl.rhaydus.softcover.feature.profile.presentation.mapper

import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.softcover.core.component.chart.ChartTone
import nl.rhaydus.softcover.core.component.chart.ColumnChartUiModel
import nl.rhaydus.softcover.core.component.chart.ColumnUiModel
import nl.rhaydus.softcover.core.domain.model.StatsScope
import nl.rhaydus.softcover.core.profile.domain.model.RatingBand
import nl.rhaydus.softcover.core.profile.domain.model.RatingsDistribution

private const val LOADING_STEP_COUNT = 9
private const val LOADING_STEP_FRACTION = 0.5f

/** Half-star buckets, with only the whole stars labelled. A null [ratings] yields the loading columns. */
internal fun ratingsChartUiModel(ratings: RatingsDistribution?): ColumnChartUiModel {
    if (ratings == null) {
        return ColumnChartUiModel(
            columns = List(LOADING_STEP_COUNT) { index ->
                ColumnUiModel(
                    fraction = LOADING_STEP_FRACTION,
                    tone = if (index % 2 == 0) ChartTone.Lead else ChartTone.Fourth,
                    label = if (index % 2 == 0) "" else null,
                    value = null,
                    contentDescription = "",
                )
            }.toImmutableList(),
            showsValues = false,
            isLoading = true,
        )
    }

    val buckets = ratings.halfStarBuckets
    val maxCount = (buckets.maxOrNull() ?: 0).coerceAtLeast(1)

    return ColumnChartUiModel(
        columns = buckets
            .mapIndexed { index, count ->
                val isWholeStep = index % 2 == 0

                ColumnUiModel(
                    fraction = count.toFloat() / maxCount,
                    tone = when {
                        count == 0 -> ChartTone.Fifth
                        isWholeStep -> ChartTone.Lead
                        else -> ChartTone.Fourth
                    },
                    label = if (isWholeStep) "${index / 2 + 1}★" else null,
                    value = null,
                    contentDescription = ratingColumnDescription(
                        index = index,
                        count = count,
                    ),
                )
            }
            .toImmutableList(),
        showsValues = false,
    )
}

private fun ratingColumnDescription(
    index: Int,
    count: Int,
): String {
    val half = if (index % 2 == 1) "½" else ""
    val stars = "${index / 2 + 1}$half"
    val starUnit = if (index == 0) "star" else "stars"
    val bookUnit = if (count == 1) "book" else "books"

    return "$stars $starUnit, $count $bookUnit"
}

internal fun ratingsHistogramCaption(
    ratings: RatingsDistribution,
    scope: StatsScope = StatsScope.AllTime,
): String = if (scope == StatsScope.AllTime || ratings.band != RatingBand.NEW_READER) {
    ratings.band.toRatingsHistogramCaption()
} else {
    "Half stars count."
}

/** What the section says in place of its histogram when nothing in [scope] is rated. */
internal fun ratingsEmptyCaption(
    booksRead: Int,
    scope: StatsScope = StatsScope.AllTime,
): String = scope.noFinishedBooksSentence(booksRead = booksRead)
    ?: scope.scopePhrase()?.let { "You haven't rated any books you finished $it." }
    ?: "Rate a few books you've finished and this fills in."

internal fun RatingBand.toRatingsHistogramCaption(): String = when (this) {
    RatingBand.GENEROUS ->
        "Half stars count. Most of yours land between 4 and 5."

    RatingBand.SUPERFAN ->
        "Your average is above 4.5. When you finish a book, you tend to love it."

    RatingBand.CENTRIST ->
        "Most of your ratings sit around 3.5. You rarely go very high or very low."

    RatingBand.EXACTING ->
        "Your average runs low, so five stars from you means something."

    RatingBand.POLARISED ->
        "Your ratings land high or low, with little in between."

    RatingBand.NEW_READER ->
        "Rate a few more books and a pattern will show up here."
}

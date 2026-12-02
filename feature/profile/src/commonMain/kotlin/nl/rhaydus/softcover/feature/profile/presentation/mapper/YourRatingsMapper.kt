package nl.rhaydus.softcover.feature.profile.presentation.mapper

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.common.formatDecimalNumber
import nl.rhaydus.common.formatGroupedNumber
import nl.rhaydus.softcover.core.component.chart.ChartTone
import nl.rhaydus.softcover.core.component.chart.ScoreBarUiModel
import nl.rhaydus.softcover.core.component.chart.ScoreBarsUiModel
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.statistic.StatNumberFormat
import nl.rhaydus.softcover.core.component.statistic.StatNumberUiModel
import nl.rhaydus.softcover.core.component.statistic.StatTileUiModel
import nl.rhaydus.softcover.core.component.statistic.StatTileVariant
import nl.rhaydus.softcover.core.profile.domain.model.BookKind
import nl.rhaydus.softcover.core.profile.domain.model.RatingsAgainstTraits
import nl.rhaydus.softcover.core.profile.domain.model.RatingsDistribution
import nl.rhaydus.softcover.core.profile.domain.model.TraitRating
import nl.rhaydus.softcover.core.profile.domain.model.TraitRatings
import nl.rhaydus.softcover.core.uibinding.mood.toLabel
import nl.rhaydus.softcover.core.uibinding.traits.toLabel
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapter
import nl.rhaydus.softcover.feature.profile.presentation.state.RatingsBarsBlockUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.RatingsKindBlockUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.VersusCellUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.YourRatingsUiModel

private const val HEADLINE = "Stars and shape"
private const val AVERAGE_EYEBROW = "Average rating"
private const val AVERAGE_UNIT = "★"
private const val KIND_TITLE = "By kind of book"
private const val CHARACTER_EYEBROW = "Character-driven"
private const val PLOT_EYEBROW = "Plot-driven"
private const val PACE_TITLE = "By pace"
private const val PACE_CAPTION = "Average rating out of 5."
private const val MOOD_TITLE = "By mood"
private const val MOOD_CAPTION = "Your moods, ranked by how you rated the books they were on."
private const val KIND_EMPTY_LINE = "Rate a book and say whether it leaned on plot or character, and the pair shows here."
private const val PACE_EMPTY_LINE = "Rate a book and give it a pace, and the paces line up here."
private const val MOOD_EMPTY_LINE = "Rate a book and say how it felt, and your moods line up here."
private const val MAX_TENTHS = 50f
private const val TENTHS_PER_STAR = 10.0
private const val LOADING_BAR_ROWS = 3
private const val LOADING_MOOD_ROWS = 5
private const val MAX_NAMED_LEFT_OUT = 2
private const val TOP_MOOD_COUNT = 5
private const val STAND_IN_BOOKS = 12

/** A null [ratings] yields the masked stand-in. */
internal fun ratingsAverageTileUiModel(ratings: RatingsDistribution?): StatTileUiModel = StatTileUiModel(
    eyebrow = AVERAGE_EYEBROW,
    stat = StatNumberUiModel(
        value = ratings?.average ?: 0.0,
        format = StatNumberFormat.Decimal,
        isLoading = ratings == null,
    ),
    variant = StatTileVariant.Compact(
        unit = AVERAGE_UNIT,
        caption = ratingsAverageTileCaption(totalRatings = ratings?.totalRatings ?: 0),
    ),
)

internal fun ratingsAverageTileCaption(totalRatings: Int): String {
    val books = if (totalRatings == 1) "1 book" else "${formatGroupedNumber(totalRatings)} books"

    return "average across $books"
}

/** A null [traits] yields the masked stand-in. */
internal fun yourRatingsUiModel(traits: RatingsAgainstTraits?): YourRatingsUiModel {
    if (traits == null) return loadingYourRatings()

    return YourRatingsUiModel(
        header = yourRatingsHeader(),
        kind = kindBlock(traits),
        pace = barsBlock(
            title = PACE_TITLE,
            caption = PACE_CAPTION,
            ratings = traits.paces,
            emptyLine = PACE_EMPTY_LINE,
            noun = "paces",
            label = { it.toLabel() },
        ),
        mood = barsBlock(
            title = MOOD_TITLE,
            caption = MOOD_CAPTION,
            ratings = traits.moods,
            emptyLine = MOOD_EMPTY_LINE,
            noun = "moods",
            maxRows = TOP_MOOD_COUNT,
            label = { it.toLabel() },
        ),
        isLoading = false,
    )
}

private fun yourRatingsHeader(): SectionHeaderUiModel = SectionHeaderUiModel.Section(
    eyebrow = atlasChapterEyebrow(AtlasChapter.YOUR_RATINGS),
    headline = HEADLINE,
)

private fun kindBlock(traits: RatingsAgainstTraits): RatingsKindBlockUiModel {
    val groups = traits.kinds.groups.sortedBy { it.trait }
    val top = groups.maxOfOrNull { it.averageTenths }

    val cells = groups.map { group ->
        VersusCellUiModel(
            eyebrow = group.trait.kindEyebrow(),
            stat = ratingStat(group.averageTenths),
            caption = booksCaption(group.bookCount),
            isLead = group.averageTenths == top,
        )
    }

    val gradedBooks = traits.ratedAndGraded

    return RatingsKindBlockUiModel(
        title = KIND_TITLE,
        caption = when (gradedBooks) {
            0 -> ""
            1 -> "From the 1 book you both rated and graded."
            else -> "From the ${formatGroupedNumber(gradedBooks)} books you both rated and graded."
        },
        cells = cells.toImmutableList(),
        emptyLine = KIND_EMPTY_LINE.takeIf { groups.isEmpty() },
        footnote = leftOutFootnote(
            names = traits.kinds.leftOut.inDisplayOrder(BookKind::kindEyebrow).map { it.kindEyebrow() },
            noun = "kinds",
        ),
    )
}

private fun <T> barsBlock(
    title: String,
    caption: String,
    ratings: TraitRatings<T>,
    emptyLine: String,
    noun: String,
    maxRows: Int = Int.MAX_VALUE,
    label: (T) -> String,
): RatingsBarsBlockUiModel {
    val groups = ratings.groups
        .sortedWith(
            compareByDescending<TraitRating<T>> { it.averageTenths }
                .thenByDescending { it.bookCount }
                .thenBy { label(it.trait) },
        )
        .take(maxRows)

    val top = groups.maxOfOrNull { it.averageTenths }

    return RatingsBarsBlockUiModel(
        title = title,
        caption = caption,
        bars = ScoreBarsUiModel(
            rows = groups
                .map {
                    it.toBar(
                        label = label(it.trait),
                        top = top,
                    )
                }
                .toImmutableList(),
        ),
        emptyLine = emptyLine.takeIf { groups.isEmpty() },
        footnote = leftOutFootnote(
            names = ratings.leftOut.inDisplayOrder(label).map { label(it) },
            noun = noun,
        ),
    )
}

private fun <T> List<TraitRating<T>>.inDisplayOrder(label: (T) -> String): List<T> = sortedWith(
    compareByDescending<TraitRating<T>> { it.bookCount }.thenBy { label(it.trait) },
).map { it.trait }

private fun TraitRating<*>.toBar(
    label: String,
    top: Int?,
) = ScoreBarUiModel(
    label = label,
    valueText = ratingText(averageTenths),
    fill = averageTenths.toFloat() / MAX_TENTHS,
    tone = if (averageTenths == top) ChartTone.Lead else ChartTone.Fourth,
)

private fun leftOutFootnote(
    names: List<String>,
    noun: String,
): String? = when {
    names.isEmpty() -> null
    names.size == 1 -> "${names.single()} has fewer than three books, so it sits out."
    names.size <= MAX_NAMED_LEFT_OUT -> "${names.joinToString(" and ")} have fewer than three books each, so they sit out."
    else -> "${names.size} $noun have fewer than three books each, so they sit out."
}

private fun BookKind.kindEyebrow(): String = when (this) {
    BookKind.CHARACTER -> CHARACTER_EYEBROW
    BookKind.PLOT -> PLOT_EYEBROW
}

private fun ratingStat(tenths: Int) = StatNumberUiModel(
    value = tenths / TENTHS_PER_STAR,
    format = StatNumberFormat.Decimal,
)

private fun ratingText(tenths: Int): String = formatDecimalNumber(
    value = tenths / TENTHS_PER_STAR,
    fractionDigits = 1,
)

private fun booksCaption(count: Int): String =
    if (count == 1) "1 book" else "${formatGroupedNumber(count)} books"

private fun loadingYourRatings(): YourRatingsUiModel = YourRatingsUiModel(
    header = yourRatingsHeader(),
    kind = RatingsKindBlockUiModel(
        title = KIND_TITLE,
        caption = "From the 00 books you both rated and graded.",
        cells = persistentListOf(
            loadingCell(CHARACTER_EYEBROW),
            loadingCell(PLOT_EYEBROW),
        ),
        emptyLine = null,
        footnote = null,
    ),
    pace = loadingBars(
        title = PACE_TITLE,
        caption = PACE_CAPTION,
        rows = LOADING_BAR_ROWS,
    ),
    mood = loadingBars(
        title = MOOD_TITLE,
        caption = MOOD_CAPTION,
        rows = LOADING_MOOD_ROWS,
    ),
    isLoading = true,
)

private fun loadingCell(eyebrow: String) = VersusCellUiModel(
    eyebrow = eyebrow,
    stat = StatNumberUiModel(
        value = 0.0,
        isLoading = true,
    ),
    caption = booksCaption(STAND_IN_BOOKS),
    isLead = false,
)

private fun loadingBars(
    title: String,
    caption: String,
    rows: Int,
) = RatingsBarsBlockUiModel(
    title = title,
    caption = caption,
    bars = ScoreBarsUiModel.loading(rowCount = rows),
    emptyLine = null,
    footnote = null,
)

package nl.rhaydus.softcover.feature.profile.presentation.mapper

import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import nl.rhaydus.common.formatDecimalNumber
import nl.rhaydus.common.formatGroupedNumber
import nl.rhaydus.softcover.core.profile.domain.model.AuthorDemographics
import nl.rhaydus.softcover.core.profile.domain.model.AuthorshipGender
import nl.rhaydus.softcover.core.profile.domain.model.DiversityStats
import nl.rhaydus.softcover.core.profile.domain.model.GenreSlice
import nl.rhaydus.softcover.core.profile.domain.model.PublicationDecades
import nl.rhaydus.softcover.core.profile.domain.model.RatingsDistribution
import nl.rhaydus.softcover.core.profile.domain.model.ReadingActivity
import nl.rhaydus.softcover.core.profile.domain.model.ReadingStreak
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderStanding
import nl.rhaydus.softcover.core.profile.domain.model.RecommendersInRange
import nl.rhaydus.softcover.core.profile.domain.model.WrittenStats
import nl.rhaydus.softcover.core.uibinding.format.percentLabel
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasContentsMark
import nl.rhaydus.softcover.feature.profile.presentation.state.SpendingSectionUiModel

private const val RECENT_DAY_COUNT = 6
private const val MIN_PICKS_READ = 2
private const val YEARS_PER_CENTURY = 100
private const val THIS_CENTURY = 2000
private const val LAST_CENTURY = 1900

internal fun yearFinding(
    current: ReadingStreak?,
    longest: ReadingStreak?,
): String = when {
    current != null && current.days > 1 -> "${current.days} days in a row, still going"
    longest != null -> "Longest run: ${daysPhrase(longest.days)}"
    else -> "No reading days yet"
}

internal fun yearMark(
    activity: ReadingActivity,
    current: ReadingStreak?,
    longest: ReadingStreak?,
    today: LocalDate,
): AtlasContentsMark {
    if (current == null && longest == null) return AtlasContentsMark.None

    val pages = (RECENT_DAY_COUNT - 1 downTo 0).map { daysAgo ->
        activity.pagesByDay[
            today.minus(
                value = daysAgo,
                unit = DateTimeUnit.DAY,
            ),
        ]
    }

    val cutPoints = quartileCutPoints(pages.filterNotNull())

    return AtlasContentsMark.Days(
        steps = pages
            .map { day ->
                day?.let {
                    stepFor(
                        pages = it,
                        cutPoints = cutPoints,
                    )
                }
            }
            .toImmutableList(),
    )
}

internal fun genreMark(slices: List<GenreSlice>): AtlasContentsMark =
    slices.firstOrNull()
        ?.let { AtlasContentsMark.Figure(percentLabel(fraction = it.fraction.toFloat())) }
        ?: AtlasContentsMark.None

internal fun ratingsFinding(ratings: RatingsDistribution?): String =
    ratings.averageLabel()?.let { "Averaging $it stars" } ?: "No ratings yet"

internal fun ratingsMark(ratings: RatingsDistribution?): AtlasContentsMark =
    ratings.averageLabel()?.let { AtlasContentsMark.Rating(average = it) } ?: AtlasContentsMark.None

internal fun readingListFinding(
    read: Int,
    added: Int,
): String = if (read == 0 && added == 0) {
    "Nothing added or read yet"
} else {
    "You read ${formatGroupedNumber(read)} and added ${formatGroupedNumber(added)}"
}

internal fun readingListMark(
    read: Int,
    added: Int,
): AtlasContentsMark {
    val larger = maxOf(
        read,
        added,
    )

    if (larger == 0) return AtlasContentsMark.None

    return AtlasContentsMark.TwoBars(
        first = read.toFloat() / larger,
        second = added.toFloat() / larger,
    )
}

internal fun wordsFinding(written: WrittenStats): String = when {
    written.quoteCount > 0 -> {
        val lines = if (written.quoteCount == 1) "1 line" else "${formatGroupedNumber(written.quoteCount)} lines"
        val books = if (written.quotedBookCount == 1) "1 book" else "${formatGroupedNumber(written.quotedBookCount)} books"

        "$lines kept from $books"
    }

    written.reviewCount == 1 -> "1 review written"
    written.reviewCount > 1 -> "${formatGroupedNumber(written.reviewCount)} reviews written"
    else -> "Nothing written yet"
}

internal fun wordsMark(written: WrittenStats): AtlasContentsMark =
    if (written.quoteCount > 0 || written.reviewCount > 0) AtlasContentsMark.Quote else AtlasContentsMark.None

internal fun recommendersFinding(recommenders: RecommendersInRange): String {
    val best = recommenders.people
        .filter { it.record.read >= MIN_PICKS_READ && it.record.averageRating != null }
        .maxWithOrNull(
            compareBy<RecommenderStanding> { it.record.averageRating }
                .thenBy { it.record.read },
        )

    return when {
        best != null -> "${best.recommender.name}'s picks land most often"
        recommenders.hasAnyRecommendation -> "Too few picks read to say"
        else -> "No recommendations yet"
    }
}

internal fun spendingMark(section: SpendingSectionUiModel): AtlasContentsMark =
    section.spent
        ?.stat
        ?.let { AtlasContentsMark.Figure("${it.prefix}${formatGroupedNumber(it.value.toInt())}") }
        ?: AtlasContentsMark.None

internal fun diversityFinding(stats: DiversityStats): String {
    val gender = stats.authorDemographics.leadGender()?.let { "mostly ${it.pluralNoun()}" }
    val century = stats.publication.decades.leadCenturyPhrase()?.let { "mostly $it" }

    return listOfNotNull(
        gender,
        century,
    )
        .joinToString(separator = ", ")
        .replaceFirstChar { it.uppercase() }
        .ifEmpty { "Not enough detail yet" }
}

internal fun diversityMark(stats: DiversityStats): AtlasContentsMark {
    val demographics = stats.authorDemographics

    val lead = demographics.leadGender() ?: return AtlasContentsMark.None

    val count = demographics.genderSlices.first { it.gender == lead }.count

    return AtlasContentsMark.Figure(percentLabel(fraction = count.toFloat() / demographics.knownGenderCount))
}

private fun RatingsDistribution?.averageLabel(): String? = this
    ?.takeIf { it.totalRatings > 0 }
    ?.let {
        formatDecimalNumber(
            value = it.average,
            fractionDigits = 1,
        )
    }

private fun daysPhrase(days: Int): String = if (days == 1) "1 day" else "$days days"

private fun AuthorDemographics.leadGender(): AuthorshipGender? {
    if (knownGenderCount == 0) return null

    val counts = genderSlices.filter { it.gender != AuthorshipGender.Unknown }.sortedByDescending { it.count }

    val lead = counts.firstOrNull() ?: return null

    if (counts.getOrNull(1)?.count == lead.count) return null

    return lead.gender.takeIf { it == AuthorshipGender.Female || it == AuthorshipGender.Male }
}

private fun AuthorshipGender.pluralNoun(): String = if (this == AuthorshipGender.Female) "women" else "men"

private fun PublicationDecades.leadCenturyPhrase(): String? {
    val byCentury = booksByDecade.entries
        .groupBy(
            { it.key / YEARS_PER_CENTURY * YEARS_PER_CENTURY },
            { it.value },
        )
        .mapValues { (_, counts) -> counts.sum() }
        .filterValues { it > 0 }

    val ranked = byCentury.entries.sortedByDescending { it.value }

    val lead = ranked.firstOrNull() ?: return null

    if (ranked.getOrNull(1)?.value == lead.value) return null

    return when (lead.key) {
        THIS_CENTURY -> "this century"
        LAST_CENTURY -> "last century"
        else -> "the ${lead.key}s"
    }
}

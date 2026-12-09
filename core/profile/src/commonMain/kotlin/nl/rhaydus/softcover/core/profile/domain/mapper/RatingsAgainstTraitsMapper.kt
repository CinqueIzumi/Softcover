package nl.rhaydus.softcover.core.profile.domain.mapper

import nl.rhaydus.softcover.core.domain.model.BookMood
import nl.rhaydus.softcover.core.domain.model.BookTraits
import nl.rhaydus.softcover.core.domain.model.MoodWord
import nl.rhaydus.softcover.core.domain.model.StatsBook
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.profile.domain.model.RatingsAgainstTraits
import nl.rhaydus.softcover.core.profile.domain.model.TraitRating
import nl.rhaydus.softcover.core.profile.domain.model.TraitRatings
import kotlin.math.roundToInt

private const val MIN_GROUP_SIZE = 3
private const val HALF_STAR_TO_TENTHS = 10

internal fun List<StatsBook>.toRatingsAgainstTraits(
    range: StatsRange,
    traitsByBookId: Map<Int, BookTraits>,
    moodsByBookId: Map<Int, List<BookMood>>,
): RatingsAgainstTraits {
    val rated = distinctBy { it.bookId }
        .filter { it.isFinishedIn(range) }
        .mapNotNull { book -> book.history.rating?.let { book to it } }

    val normalisedMoods = rated
        .map { (book, _) -> moodsByBookId[book.bookId].orEmpty() }
        .normaliseMoodWords()

    val ratedBooks = rated.mapIndexed { index, (book, rating) ->
        RatedBook(
            rating = rating,
            traits = traitsByBookId[book.bookId],
            moodWords = normalisedMoods[index].map { it.word }.distinct(),
        )
    }

    return RatingsAgainstTraits(
        ratedAndGraded = ratedBooks.count {
            it.traits?.plotCharacterBalance != null || it.traits?.pace != null || it.moodWords.isNotEmpty()
        },
        kinds = ratedBooks
            .mapNotNull { book ->
                book.traits?.plotCharacterBalance?.toBookKind()?.let { it to book.rating }
            }
            .toTraitRatings(),
        paces = ratedBooks
            .mapNotNull { book -> book.traits?.pace?.let { it to book.rating } }
            .toTraitRatings(),
        moods = ratedBooks
            .flatMap { book -> book.moodWords.map { it to book.rating } }
            .toTraitRatings(),
    )
}

private class RatedBook(
    val rating: Double,
    val traits: BookTraits?,
    val moodWords: List<MoodWord>,
)

private fun <T> List<Pair<T, Double>>.toTraitRatings(): TraitRatings<T> {
    val (groups, small) = groupBy(
        { it.first },
        { it.second },
    )
        .map { (trait, ratings) ->
            TraitRating(
                trait = trait,
                bookCount = ratings.size,
                averageTenths = averageTenths(
                    halfStars = ratings.sumOf { (it * 2).roundToInt() },
                    bookCount = ratings.size,
                ),
            )
        }
        .partition { it.bookCount >= MIN_GROUP_SIZE }

    return TraitRatings(
        groups = groups,
        leftOut = small,
    )
}

private fun averageTenths(
    halfStars: Int,
    bookCount: Int,
): Int = (HALF_STAR_TO_TENTHS * halfStars + bookCount) / (2 * bookCount)

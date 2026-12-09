package nl.rhaydus.softcover.core.profile.domain.mapper

import kotlinx.datetime.TimeZone
import nl.rhaydus.softcover.core.book.domain.model.ProgressUpdate
import nl.rhaydus.softcover.core.domain.model.BookMood
import nl.rhaydus.softcover.core.domain.model.BookTraits
import nl.rhaydus.softcover.core.domain.model.StatsBook
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.profile.domain.model.HowYouReadStats
import nl.rhaydus.softcover.core.profile.domain.model.MoodProfile
import nl.rhaydus.softcover.core.profile.domain.model.MoodScore
import nl.rhaydus.softcover.core.profile.domain.model.PlotCharacterLean
import nl.rhaydus.softcover.core.profile.domain.model.PlotCharacterSplit

private const val TOP_MOOD_COUNT = 5

internal fun List<StatsBook>.toHowYouReadStats(
    range: StatsRange,
    updates: List<ProgressUpdate>,
    traitsByBookId: Map<Int, BookTraits>,
    moodsByBookId: Map<Int, List<BookMood>>,
    timeZone: TimeZone,
): HowYouReadStats {
    val counted = readInRange(
        range = range,
        updates = updates,
        timeZone = timeZone,
    )

    val traits = counted.mapNotNull { traitsByBookId[it.bookId] }
    val moods = counted.map { moodsByBookId[it.bookId].orEmpty() }.filter { it.isNotEmpty() }

    return HowYouReadStats(
        plotCharacter = traits.mapNotNull { it.plotCharacterBalance }.toPlotCharacterSplit(),
        paceCounts = traits.mapNotNull { it.pace }.countEach(),
        writingStyleCounts = traits.mapNotNull { it.writingStyle }.countEach(),
        writingFlagCounts = traits.flatMap { it.writingFlags }.countEach(),
        booksWithPace = traits.count { it.pace != null },
        booksWithWritingStyle = traits.count { it.writingStyle != null },
        booksWithWritingFlag = traits.count { it.writingFlags.isNotEmpty() },
        moods = MoodProfile(
            booksWithMoods = moods.size,
            topMoods = moods.toTopMoods(),
        ),
    )
}

private fun <T> List<T>.countEach(): Map<T, Int> = groupingBy { it }.eachCount()

private fun List<Int>.toPlotCharacterSplit(): PlotCharacterSplit = PlotCharacterSplit(
    plot = count { it.toPlotCharacterLean() == PlotCharacterLean.PLOT },
    mix = count { it.toPlotCharacterLean() == PlotCharacterLean.MIX },
    character = count { it.toPlotCharacterLean() == PlotCharacterLean.CHARACTER },
)

private fun List<List<BookMood>>.toTopMoods(): List<MoodScore> {
    val perWord = normaliseMoodWords().flatMap { bookMoods ->
        bookMoods
            .groupBy { it.word }
            .map { (word, entries) ->
                word to entries.mapNotNull { it.strength }.takeIf { it.isNotEmpty() }?.average()
            }
    }
        .groupBy(
            { it.first },
            { it.second },
        )

    return perWord
        .map { (word, bookStrengths) ->
            val strengths = bookStrengths.filterNotNull()

            MoodScore(
                word = word,
                bookCount = bookStrengths.size,
                averageStrength = strengths.takeIf { it.isNotEmpty() }?.average(),
            )
        }
        .sortedWith(
            compareByDescending<MoodScore> { it.bookCount }
                .thenByDescending { it.averageStrength ?: -1.0 }
                .thenBy { it.word.label() },
        )
        .take(TOP_MOOD_COUNT)
        .sortedWith(
            compareByDescending<MoodScore> { it.averageStrength != null }
                .thenByDescending { it.averageStrength }
                .thenBy { it.word.label() },
        )
}

package nl.rhaydus.softcover.core.profile.domain.mapper

import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.domain.model.DatePrecision
import nl.rhaydus.softcover.core.domain.model.ReadHistory
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.domain.model.UserBookRead
import nl.rhaydus.softcover.core.profile.domain.model.ReadDuration

/** Counted reads, on any shelf, whose own finish date falls in [range]. */
internal fun List<ReadHistory>.toReadDurations(range: StatsRange): List<ReadDuration> = flatMap { history ->
    history.reads.mapNotNull { read -> read.toReadDurationOrNull(history) }
}.filter { it.finishedOn in range }

/** Reads finished within [range] that [toReadDurations] leaves out. */
internal fun List<ReadHistory>.countExcludedReads(range: StatsRange): Int = sumOf { history ->
    history.reads.count { read ->
        val finishedOn = read.finishedAt.toLocalDateOrNull()

        finishedOn != null && finishedOn in range && read.toReadDurationOrNull(history) == null
    }
}

private fun UserBookRead.toReadDurationOrNull(history: ReadHistory): ReadDuration? {
    val startedOn = startedAt.toLocalDateOrNull() ?: return null

    val finishedOn = finishedAt.toLocalDateOrNull() ?: return null

    if (finishedAtPrecision != DatePrecision.DAY || finishedOn < startedOn) return null

    return ReadDuration(
        bookId = history.bookId,
        readId = id,
        startedOn = startedOn,
        finishedOn = finishedOn,
        pages = editionPages?.takeIf { it > 0 } ?: history.pages?.takeIf { it > 0 },
    )
}

internal fun String?.toLocalDateOrNull(): LocalDate? = this?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

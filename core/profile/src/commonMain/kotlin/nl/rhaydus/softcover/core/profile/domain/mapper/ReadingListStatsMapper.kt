package nl.rhaydus.softcover.core.profile.domain.mapper

import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import nl.rhaydus.softcover.core.domain.model.ReadHistory
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.profile.domain.model.ReadingListStats

/** A book waited when no read on it began or ended on or before the day it was added. */
internal fun List<ReadHistory>.toReadingListStats(range: StatsRange): ReadingListStats {
    val waited: List<Pair<LocalDate, ReadHistory>> = mapNotNull { history ->
        val addedOn = history.dateAdded.toLocalDateOrNull() ?: return@mapNotNull null

        val earliestRead = history.reads.earliestReadDateOrNull()

        if (earliestRead != null && earliestRead <= addedOn) null else addedOn to history
    }

    val waits: List<Int> = waited.mapNotNull { (addedOn, history) ->
        val firstStart = history.reads.firstStartOrNull() ?: return@mapNotNull null

        val days = addedOn.daysUntil(firstStart)

        days.takeIf { firstStart in range }
    }

    return ReadingListStats(
        addedCount = waited.count { (addedOn, _) -> addedOn in range },
        waitDays = waits.medianOrNull(),
        waitedCount = waits.size,
    )
}

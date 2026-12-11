package nl.rhaydus.softcover.core.profile.domain.mapper

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import nl.rhaydus.softcover.core.book.domain.model.ProgressUpdate
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.ReadHistory
import nl.rhaydus.softcover.core.domain.model.StatsBook
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.domain.model.UserBookRead
import kotlin.jvm.JvmName

@JvmName("statsBooksInRange")
internal fun List<StatsBook>.readInRange(
    range: StatsRange,
    updates: List<ProgressUpdate>,
    timeZone: TimeZone,
): List<StatsBook> {
    val countedIds = map { it.history }
        .readInRange(
            range = range,
            updates = updates,
            timeZone = timeZone,
        )
        .mapTo(mutableSetOf()) { it.bookId }

    return distinctBy { it.bookId }.filter { it.bookId in countedIds }
}

@JvmName("readHistoriesInRange")
internal fun List<ReadHistory>.readInRange(
    range: StatsRange,
    updates: List<ProgressUpdate>,
    timeZone: TimeZone,
): List<ReadHistory> {
    val updateDaysByBook = updates.toUpdateDaysByBook(timeZone)

    return distinctBy { it.bookId }
        .filter { history ->
            range == StatsRange.Unbounded ||
                range.coversRead(
                    status = history.status,
                    finishDate = history.finishDate,
                    stopDate = history.stopDate,
                    reads = history.reads,
                    updateDays = updateDaysByBook[history.bookId].orEmpty(),
                )
        }
}

private fun List<ProgressUpdate>.toUpdateDaysByBook(timeZone: TimeZone): Map<Int, List<LocalDate>> = groupBy(
    { it.bookId },
    { it.at.toLocalDateTime(timeZone).date },
)

private fun StatsRange.coversRead(
    status: BookStatus,
    finishDate: LocalDate?,
    stopDate: LocalDate?,
    reads: List<UserBookRead>,
    updateDays: List<LocalDate>,
): Boolean {
    val readDates = reads.flatMap { listOf(it.startedAt, it.finishedAt) }.mapNotNull { it.toLocalDateOrNull() }

    return finishDate in this ||
        (status == BookStatus.DidNotFinish && stopDate in this) ||
        readDates.any { it in this } ||
        updateDays.any { it in this }
}

private operator fun StatsRange.contains(date: LocalDate?): Boolean = date != null && date in this

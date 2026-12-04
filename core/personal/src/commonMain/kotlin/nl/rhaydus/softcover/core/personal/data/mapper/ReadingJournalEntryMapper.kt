package nl.rhaydus.softcover.core.personal.data.mapper

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import nl.rhaydus.softcover.core.database.model.ProgressHistoryEntity
import nl.rhaydus.softcover.core.personal.data.model.ReadingJournalPull
import nl.rhaydus.softcover.core.personal.domain.model.ReadingJournalEntry
import nl.rhaydus.softcover.fragment.ReadingJournalSyncFragment
import kotlin.time.Instant

private const val METADATA_PAGES_KEY = "progress_pages"
private const val METADATA_PAGES_WAS_KEY = "progress_pages_was"
private const val METADATA_SECONDS_KEY = "progress_seconds"

/**
 * Parses one `progress_updated` journal row into a synced [ProgressHistoryEntity]. [metadata] arrives as
 * Apollo's default `jsonb` shape (nested [Map]/[List] of primitives, matching how `review_slate` is
 * parsed elsewhere) and its exact key set is undocumented, so this reads defensively: an entry with
 * neither a page nor a second position is dropped rather than failing the whole list. The pages the
 * update added are the move from `progress_pages_was` to `progress_pages`. A missing `progress_pages_was`
 * is a book's first update, counted from page 0; a missing `progress_pages`, or a step back, counts none.
 */
internal fun toProgressHistoryEntity(
    remoteId: Long,
    bookId: Int,
    actionAt: String,
    metadata: Any?,
): ProgressHistoryEntity? {
    val instant = runCatching { Instant.parse(actionAt) }.getOrNull() ?: return null

    val metadataMap = metadata as? Map<*, *> ?: return null

    val pages = metadataMap.intValueOrNull(key = METADATA_PAGES_KEY)
    val seconds = metadataMap.intValueOrNull(key = METADATA_SECONDS_KEY)

    if (pages == null && seconds == null) return null

    val pagesWas = metadataMap.intValueOrNull(key = METADATA_PAGES_WAS_KEY)

    return ProgressHistoryEntity(
        remoteId = remoteId,
        bookId = bookId,
        actionAtEpochMillis = instant.toEpochMilliseconds(),
        pages = pages,
        seconds = seconds,
        pending = false,
        pagesRead = if (pages == null) 0 else (pages - (pagesWas ?: 0)).coerceAtLeast(0),
    )
}

internal fun ProgressHistoryEntity.toReadingJournalEntry(timeZone: TimeZone): ReadingJournalEntry = ReadingJournalEntry(
    date = Instant.fromEpochMilliseconds(actionAtEpochMillis).toLocalDateTime(timeZone).date,
    pages = pages,
    seconds = seconds,
)

internal fun List<ReadingJournalSyncFragment>.toReadingJournalPull(): ReadingJournalPull = ReadingJournalPull(
    entities = mapNotNull { row ->
        row.book_id?.let { bookId ->
            toProgressHistoryEntity(
                remoteId = row.id,
                bookId = bookId,
                actionAt = row.action_at,
                metadata = row.metadata,
            )
        }
    },
    newestUpdatedAtEpochMillis = maxOfOrNull { parseJournalTimestamp(timestamp = it.updated_at) },
)

internal fun parseJournalTimestamp(timestamp: String): Long =
    LocalDateTime.parse(timestamp).toInstant(TimeZone.UTC).toEpochMilliseconds()

internal fun formatJournalTimestamp(epochMillis: Long): String =
    Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.UTC).toString()

private fun Map<*, *>.intValueOrNull(key: String): Int? = when (val value = this[key]) {
    is Number -> value.toInt()
    is String -> value.toIntOrNull()
    else -> null
}

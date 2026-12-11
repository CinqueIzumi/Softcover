package nl.rhaydus.softcover.core.profile.domain.mapper

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.ListEntry
import nl.rhaydus.softcover.core.domain.model.ReadHistory
import nl.rhaydus.softcover.core.profile.domain.model.LongestWaiting
import nl.rhaydus.softcover.core.profile.domain.model.WaitingBook
import nl.rhaydus.softcover.core.profile.domain.model.WaitingCandidates
import nl.rhaydus.softcover.core.profile.domain.model.WaitingSince
import kotlin.time.Instant

internal fun toWaitingCandidates(
    histories: List<ReadHistory>,
    ownedEntries: List<ListEntry>,
    ownedListId: Int? = null,
): WaitingCandidates {
    val onList: WaitingSince? = histories
        .mapNotNull { history ->
            history.wantToReadSinceOrNull()?.let { since ->
                WaitingSince(
                    bookId = history.bookId,
                    since = since,
                )
            }
        }
        .minWithOrNull(waitingOrder)

    val historyByBookId: Map<Int, ReadHistory> = histories.associateBy { it.bookId }

    val onShelf: WaitingSince? = ownedEntries
        .groupBy { it.bookId }
        .mapNotNull { (bookId, entries) ->
            val since: LocalDate = entries.mapNotNull { it.addedAt.toAddedOnOrNull() }.minOrNull() ?: return@mapNotNull null

            WaitingSince(
                bookId = bookId,
                since = since,
            ).takeIf { bookId != onList?.bookId && historyByBookId[bookId].isUnstarted() }
        }
        .minWithOrNull(waitingOrder)

    return WaitingCandidates(
        onList = onList,
        onShelf = onShelf,
        ownedListId = ownedListId,
        hasUndatedOwned = ownedEntries.any { it.addedAt.toAddedOnOrNull() == null },
    )
}

internal fun WaitingCandidates.toLongestWaiting(books: List<Book>): LongestWaiting {
    val booksById: Map<Int, Book> = books.associateBy { it.id }

    return LongestWaiting(
        onList = onList?.toWaitingBookOrNull(booksById),
        onShelf = onShelf?.toWaitingBookOrNull(booksById),
        ownedListId = ownedListId,
        hasUndatedOwned = hasUndatedOwned,
    )
}

private val waitingOrder: Comparator<WaitingSince> = compareBy<WaitingSince> { it.since }.thenBy { it.bookId }

private fun WaitingSince.toWaitingBookOrNull(booksById: Map<Int, Book>): WaitingBook? = booksById[bookId]?.let { book ->
    WaitingBook(
        book,
        since,
    )
}

private fun ReadHistory.wantToReadSinceOrNull(): LocalDate? {
    if (status != BookStatus.WantToRead) return null

    val addedOn = addedOnOrNull() ?: return null

    return maxOf(
        addedOn,
        reads.latestReadDateOrNull() ?: addedOn,
    )
}

private fun ReadHistory?.isUnstarted(): Boolean {
    val history = this ?: return true

    return history.status == BookStatus.WantToRead && history.reads.none { it.startedAt != null }
}

/** Accepts the offsetless date-time Hardcover sends, a plain date, or an offset form. */
private fun String?.toAddedOnOrNull(): LocalDate? {
    val text = this ?: return null

    return runCatching { LocalDateTime.parse(text).date }.getOrNull()
        ?: runCatching { LocalDate.parse(text) }.getOrNull()
        ?: runCatching { Instant.parse(text).toLocalDateTime(TimeZone.UTC).date }.getOrNull()
}

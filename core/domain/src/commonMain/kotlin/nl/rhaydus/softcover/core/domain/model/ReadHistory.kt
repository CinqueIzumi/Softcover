package nl.rhaydus.softcover.core.domain.model

import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.domain.util.utcJournalTimeToLocalDate

data class ReadHistory(
    val bookId: Int,
    val status: BookStatus,
    val dateAdded: String,
    val pages: Int?,
    val rating: Double?,
    val lastReadDate: String?,
    val stoppedAt: String?,
    val reads: List<UserBookRead>,
) {
    val finishDate: LocalDate?
        get() = finishDateOf(
            reads = reads,
            lastReadDate = lastReadDate,
        )

    val readsNewestFirst: List<UserBookRead>
        get() = reads.newestFirst()

    val stopDate: LocalDate?
        get() = stoppedAt?.let { utcJournalTimeToLocalDate(it) }
}

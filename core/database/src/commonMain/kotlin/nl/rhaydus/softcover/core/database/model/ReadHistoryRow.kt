package nl.rhaydus.softcover.core.database.model

import androidx.room.Relation

data class ReadHistoryRow(
    val userBookId: Int,
    val bookId: Int,
    val statusCode: Int,
    val dateAdded: String,
    val pages: Int?,
    val rating: Double?,
    val lastReadDate: String?,
    val stoppedAt: String?,

    @Relation(
        parentColumn = "userBookId",
        entityColumn = "userBookId",
    )
    val reads: List<UserBookReadEntity>,
)

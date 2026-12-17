package nl.rhaydus.softcover.core.database.privaterecord.model

import androidx.room.Entity

@Entity(
    tableName = "book_deadlines",
    primaryKeys = ["userId", "bookId"],
)
data class PrivateBookDeadlineEntity(
    val userId: Int,
    val bookId: Int,
    val deadlineDate: String,
    val setAt: String,
    val initialPerDay: Float,
    val unit: String,
)

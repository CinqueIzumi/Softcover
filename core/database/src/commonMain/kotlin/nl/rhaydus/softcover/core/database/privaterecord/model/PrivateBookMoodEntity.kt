package nl.rhaydus.softcover.core.database.privaterecord.model

import androidx.room.Entity

@Entity(
    tableName = "book_moods",
    primaryKeys = ["userId", "bookId", "isOwn", "word"],
)
data class PrivateBookMoodEntity(
    val userId: Int,
    val bookId: Int,
    val word: String,
    val isOwn: Boolean,
    val strength: Int? = null,
)

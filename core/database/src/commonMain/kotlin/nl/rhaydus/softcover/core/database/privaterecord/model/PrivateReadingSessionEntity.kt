package nl.rhaydus.softcover.core.database.privaterecord.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reading_sessions",
    indices = [Index(value = ["userId", "bookId"])],
)
data class PrivateReadingSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val userId: Int,
    val bookId: Int,
    val startedAt: String,
    val endedAt: String?,
    val startPage: Int?,
    val endPage: Int?,
    val startSeconds: Int?,
    val endSeconds: Int?,
    val pausedSeconds: Int = 0,
    val lastPausedAt: String? = null,
)

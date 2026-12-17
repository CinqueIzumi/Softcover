package nl.rhaydus.softcover.core.database.privaterecord.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "mood_moments",
    indices = [Index(value = ["userId", "bookId"])],
)
data class PrivateMoodMomentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Int,
    val bookId: Int,
    val word: String,
    val isOwn: Boolean,
    val strength: Int? = null,
    val percent: Int? = null,
    val page: Int? = null,
    val seconds: Int? = null,
    val recordedAt: Long,
)

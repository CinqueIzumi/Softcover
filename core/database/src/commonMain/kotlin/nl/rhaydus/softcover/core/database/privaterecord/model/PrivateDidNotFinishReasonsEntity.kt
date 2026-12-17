package nl.rhaydus.softcover.core.database.privaterecord.model

import androidx.room.Entity

@Entity(
    tableName = "did_not_finish_reasons",
    primaryKeys = ["userId", "bookId"],
)
data class PrivateDidNotFinishReasonsEntity(
    val userId: Int,
    val bookId: Int,
    val notTheRightTime: Boolean,
    val notMyKindOfWriting: Boolean,
    val tooSlow: Boolean,
    val lostInterest: Boolean,
    val unwantedContent: Boolean,
    val ownWords: String? = null,
    val updatedAt: Long,
)

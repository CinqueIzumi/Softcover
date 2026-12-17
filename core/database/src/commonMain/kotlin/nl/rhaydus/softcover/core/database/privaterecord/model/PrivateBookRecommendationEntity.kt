package nl.rhaydus.softcover.core.database.privaterecord.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "book_recommendations",
    primaryKeys = ["userId", "bookId", "recommenderId"],
    foreignKeys = [
        ForeignKey(
            entity = PrivateRecommenderEntity::class,
            parentColumns = ["id"],
            childColumns = ["recommenderId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("recommenderId")],
)
data class PrivateBookRecommendationEntity(
    val userId: Int,
    val bookId: Int,
    val recommenderId: Long,
    val note: String?,
)

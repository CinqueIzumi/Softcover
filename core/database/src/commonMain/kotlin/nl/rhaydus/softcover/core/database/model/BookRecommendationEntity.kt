package nl.rhaydus.softcover.core.database.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "book_recommendations",
    primaryKeys = ["bookId", "recommenderId"],
    foreignKeys = [
        ForeignKey(
            entity = RecommenderEntity::class,
            parentColumns = ["id"],
            childColumns = ["recommenderId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("recommenderId")],
)
data class BookRecommendationEntity(
    val bookId: Int,
    val recommenderId: Long,
    val note: String?,
)

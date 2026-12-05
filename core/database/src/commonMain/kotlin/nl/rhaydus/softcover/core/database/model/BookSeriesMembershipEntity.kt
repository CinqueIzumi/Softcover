package nl.rhaydus.softcover.core.database.model

import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "book_series_membership",
    primaryKeys = ["bookId", "seriesId"],
    indices = [Index("seriesId")],
)
data class BookSeriesMembershipEntity(
    val bookId: Int,
    val seriesId: Int,
    val positions: String,
)

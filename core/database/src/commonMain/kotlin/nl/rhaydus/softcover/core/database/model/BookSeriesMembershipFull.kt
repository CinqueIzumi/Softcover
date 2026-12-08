package nl.rhaydus.softcover.core.database.model

import androidx.room.Embedded
import androidx.room.Relation

data class BookSeriesMembershipFull(
    @Embedded
    val membership: BookSeriesMembershipEntity,

    @Relation(
        parentColumn = "seriesId",
        entityColumn = "id",
    )
    val series: BookSeriesEntity?,
)

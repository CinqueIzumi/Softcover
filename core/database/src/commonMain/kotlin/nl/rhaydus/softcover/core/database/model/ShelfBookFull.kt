package nl.rhaydus.softcover.core.database.model

import androidx.room.Embedded
import androidx.room.Relation

data class ShelfBookFull(
    @Embedded
    val book: BookFullEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "bookId",
    )
    val deadline: BookDeadlineEntity?,

    @Relation(
        parentColumn = "id",
        entityColumn = "bookId",
    )
    val userTags: List<BookUserTagEntity>,
)

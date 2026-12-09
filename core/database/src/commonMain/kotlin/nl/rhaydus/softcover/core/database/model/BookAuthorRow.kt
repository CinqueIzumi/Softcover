package nl.rhaydus.softcover.core.database.model

import androidx.room.Embedded

data class BookAuthorRow(
    val bookId: Int,
    @Embedded
    val author: AuthorEntity,
)

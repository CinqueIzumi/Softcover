package nl.rhaydus.softcover.core.domain.model

data class ShelfBook(
    val book: Book,
    val deadline: BookDeadline?,
    val userTags: List<UserTag>,
)

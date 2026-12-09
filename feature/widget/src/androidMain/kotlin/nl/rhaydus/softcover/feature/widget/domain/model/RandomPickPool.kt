package nl.rhaydus.softcover.feature.widget.domain.model

internal interface RandomPickPool {
    val size: Int

    suspend fun contains(bookId: Int): Boolean

    suspend fun bookIdAt(
        offset: Int,
        excludedBookId: Int?,
    ): Int?
}

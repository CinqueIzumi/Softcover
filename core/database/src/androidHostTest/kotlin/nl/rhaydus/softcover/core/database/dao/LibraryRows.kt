package nl.rhaydus.softcover.core.database.dao

import nl.rhaydus.softcover.core.database.model.BookEntity
import nl.rhaydus.softcover.core.database.model.ListBookEntity
import nl.rhaydus.softcover.core.database.model.UserBookEntity

internal suspend fun BookDao.insertBookRow(id: Int) = insertBook(
    book = BookEntity(
        id = id,
        title = "Book $id",
        defaultEditionId = null,
        rating = 0.0,
        headline = "",
        description = "",
        releaseYear = 2020,
        releaseDate = null,
        pages = null,
        coverUrl = "",
        usersCount = 0,
        ratingsCount = 0,
        positionsInSeries = "",
        isCompilation = false,
        seriesId = null,
    ),
)

internal suspend fun BookDao.insertShelvedBook(
    id: Int,
    statusCode: Int,
    lastReadDate: String? = null,
) {
    insertBookRow(id = id)

    insertUserBook(
        userBook = UserBookEntity(
            id = id * 10,
            bookId = id,
            statusCode = statusCode,
            dateAdded = "2024-01-01",
            privacySettingId = 1,
            reviewHasSpoilers = false,
            editionId = null,
            lastReadDate = lastReadDate,
            rating = null,
            referrerUserId = null,
            reviewedAt = null,
            updatedAt = null,
            createdAt = null,
        ),
    )
}

internal suspend fun BookDao.insertListEntry(
    listBookId: Int,
    listId: Int,
    bookId: Int,
) = insertListBook(
    ListBookEntity(
        listBookId = listBookId,
        listId = listId,
        bookId = bookId,
        editionId = 0,
        position = null,
        addedAt = null,
    ),
)

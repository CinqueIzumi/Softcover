package nl.rhaydus.softcover.core.database.mapper

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import nl.rhaydus.softcover.core.database.model.AuthorEntity
import nl.rhaydus.softcover.core.database.model.BookAuthorFull
import nl.rhaydus.softcover.core.database.model.BookEditionEntity
import nl.rhaydus.softcover.core.database.model.BookEditionView
import nl.rhaydus.softcover.core.database.model.BookEditionWithAuthors
import nl.rhaydus.softcover.core.database.model.BookEntity
import nl.rhaydus.softcover.core.database.model.BookFullEntity
import nl.rhaydus.softcover.core.database.model.BookSeriesEntity
import nl.rhaydus.softcover.core.database.model.BookUserTagEntity
import nl.rhaydus.softcover.core.database.model.ListBookEntity
import nl.rhaydus.softcover.core.database.model.ListBookFull
import nl.rhaydus.softcover.core.database.model.ReadingJournalEntity
import nl.rhaydus.softcover.core.database.model.UserBookEntity
import nl.rhaydus.softcover.core.database.model.UserBookReadEntity
import nl.rhaydus.softcover.core.database.model.UserBookWithJournals
import nl.rhaydus.softcover.core.domain.model.BookList
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.ListBook
import nl.rhaydus.softcover.core.domain.model.PrivacySetting
import nl.rhaydus.softcover.core.domain.model.TagCategory
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ListEntityMapperTest {
    // region Shared stubs for UI -> Entity section
    private fun stubBookList(
        id: Int = 20,
        name: String = "My List",
        slug: String = "my-list",
        ranked: Boolean = false,
        privacy: PrivacySetting = PrivacySetting.PUBLIC,
        books: List<ListBook> = emptyList(),
        signature: String? = null,
    ): BookList = mockk {
        every {
            this@mockk.id
        } returns id

        every {
            this@mockk.name
        } returns name

        every {
            this@mockk.slug
        } returns slug

        every {
            this@mockk.ranked
        } returns ranked

        every {
            this@mockk.privacy
        } returns privacy

        every {
            this@mockk.books
        } returns books

        every {
            this@mockk.signature
        } returns signature
    }
    // endregion
    // region Shared stubs for Entity -> Model section
    private fun stubBookEditionEntity(
        id: Int = 10,
        canonicalId: Int? = null,
        bookId: Int = 1,
        publisher: String? = "Publisher",
        title: String? = "Edition Title",
        url: String? = "https://example.com/cover.jpg",
        localImagePath: String? = null,
        isbn10: String? = "1234567890",
        isbn13: String? = null,
        pages: Int? = 300,
        audioSeconds: Int? = null,
        releaseYear: Int = 2020,
        releaseDate: String? = null,
        format: String = "Paperback",
    ): BookEditionEntity = BookEditionEntity(
        id = id,
        canonicalId = canonicalId,
        bookId = bookId,
        publisher = publisher,
        title = title,
        url = url,
        localImagePath = localImagePath,
        isbn10 = isbn10,
        isbn13 = isbn13,
        pages = pages,
        audioSeconds = audioSeconds,
        releaseYear = releaseYear,
        releaseDate = releaseDate,
        format = format,
        readingFormatId = null,
    )

    private fun stubBookEditionView(
        entity: BookEditionEntity = stubBookEditionEntity(),
        isOwned: Boolean = false,
    ): BookEditionView = BookEditionView(
        edition = entity,
        isOwned = isOwned,
    )

    private fun stubBookEditionWithAuthors(
        editionView: BookEditionView = stubBookEditionView(),
        authors: List<AuthorEntity> = emptyList(),
    ): BookEditionWithAuthors = BookEditionWithAuthors(
        edition = editionView,
        authors = authors,
    )

    private fun stubBookEntity(
        id: Int = 1,
        title: String = "Test Book",
        defaultEditionId: Int? = null,
        rating: Double = 4.2,
        headline: String = "",
        description: String = "A great book.",
        releaseYear: Int = 2019,
        releaseDate: String? = null,
        coverUrl: String = "https://example.com/book.jpg",
        usersCount: Int = 100,
        ratingsCount: Int = 0,
        positionsInSeries: String = "",
        isCompilation: Boolean = false,
        seriesId: Int? = null,
    ): BookEntity = BookEntity(
        id = id,
        title = title,
        defaultEditionId = defaultEditionId,
        rating = rating,
        headline = headline,
        description = description,
        releaseYear = releaseYear,
        releaseDate = releaseDate,
        pages = null,
        coverUrl = coverUrl,
        usersCount = usersCount,
        ratingsCount = ratingsCount,
        positionsInSeries = positionsInSeries,
        isCompilation = isCompilation,
        seriesId = seriesId,
    )

    private fun stubUserBookEntity(
        id: Int = 3,
        bookId: Int = 1,
        statusCode: Int = BookStatus.Reading.code,
        dateAdded: String = "2024-01-01",
        createdAt: String? = null,
        privacySettingId: Int = 1,
        reviewHasSpoilers: Boolean = false,
        editionId: Int? = 10,
        lastReadDate: String? = null,
        rating: Double? = null,
        referrerUserId: Int? = null,
        reviewedAt: String? = null,
        updatedAt: String? = null,
    ): UserBookEntity = UserBookEntity(
        id = id,
        bookId = bookId,
        statusCode = statusCode,
        dateAdded = dateAdded,
        createdAt = createdAt,
        privacySettingId = privacySettingId,
        reviewHasSpoilers = reviewHasSpoilers,
        editionId = editionId,
        lastReadDate = lastReadDate,
        rating = rating,
        referrerUserId = referrerUserId,
        reviewedAt = reviewedAt,
        updatedAt = updatedAt,
    )

    private fun stubUserBookWithJournals(
        userBook: UserBookEntity = stubUserBookEntity(),
        journals: List<ReadingJournalEntity> = emptyList(),
        userBookReads: List<UserBookReadEntity> = emptyList(),
    ): UserBookWithJournals = UserBookWithJournals(
        userBook = userBook,
        journals = journals,
        userBookReads = userBookReads,
    )

    private fun stubBookFullEntity(
        book: BookEntity = stubBookEntity(),
        bookAuthors: List<BookAuthorFull> = emptyList(),
        series: BookSeriesEntity? = null,
        editions: List<BookEditionWithAuthors> = emptyList(),
        userBookWithJournals: UserBookWithJournals? = null,
    ): BookFullEntity = BookFullEntity(
        book = book,
        bookAuthors = bookAuthors,
        series = series,
        seriesMemberships = emptyList(),
        editions = editions,
        userBookWithJournals = userBookWithJournals,
        tags = emptyList(),
    )

    private fun stubListBookEntity(
        listId: Int = 20,
        bookId: Int = 1,
        editionId: Int = 10,
        listBookId: Int = 99,
        position: Int? = null,
        addedAt: String? = null,
    ): ListBookEntity = ListBookEntity(
        listId = listId,
        bookId = bookId,
        editionId = editionId,
        listBookId = listBookId,
        position = position,
        addedAt = addedAt,
    )

    private fun stubListBookFull(
        listBook: ListBookEntity = stubListBookEntity(),
        book: BookFullEntity? = stubBookFullEntity(),
        edition: BookEditionWithAuthors? = stubBookEditionWithAuthors(),
        userTags: List<BookUserTagEntity> = emptyList(),
    ): ListBookFull = ListBookFull(
        listBook = listBook,
        book = book,
        edition = edition,
        userTags = userTags,
    )
    // endregion
    // =========================================================
    // UI -> Entity mappers
    // =========================================================

    @Nested
    inner class BookListToEntity {
        @Test
        fun `writes PRIVATE privacy as its code to entity`() {
            // ----- Arrange -----
            val bookList = stubBookList(privacy = PrivacySetting.PRIVATE)

            // ----- Act -----
            val result = bookList.toEntity()

            // ----- Assert -----
            result.privacySettingId shouldBe PrivacySetting.PRIVATE.code
        }
    }

    // =========================================================
    // Entity -> Model mappers
    // =========================================================

    @Nested
    inner class ListBookFullToModel {
        @Test
        fun `populates book and edition from Room join data`() {
            // ----- Arrange -----
            val listBookEntity = stubListBookEntity(
                bookId = 1,
                editionId = 10,
            )

            val editionEntity = stubBookEditionEntity(
                id = 10,
                bookId = 1,
            )

            val editionView = stubBookEditionView(
                entity = editionEntity,
                isOwned = false,
            )

            val editionWithAuthors = stubBookEditionWithAuthors(editionView = editionView)

            val bookFullEntity = stubBookFullEntity(
                book = stubBookEntity(id = 1),
                editions = listOf(editionWithAuthors),
            )

            val listBookFull = stubListBookFull(
                listBook = listBookEntity,
                book = bookFullEntity,
                edition = editionWithAuthors,
            )

            // ----- Act -----
            val result = listBookFull.toModel(isOwnedList = false)

            // ----- Assert -----
            result.book shouldBe bookFullEntity.toModel()
            result.edition?.id shouldBe 10
        }

        @Test
        fun `maps edition owned flag from BookEditionView isOwned`() {
            // ----- Arrange -----
            val editionEntity = stubBookEditionEntity(id = 10)

            val editionView = stubBookEditionView(
                entity = editionEntity,
                isOwned = true,
            )

            val editionWithAuthors = stubBookEditionWithAuthors(editionView = editionView)
            val listBookFull = stubListBookFull(edition = editionWithAuthors)

            // ----- Act -----
            val result = listBookFull.toModel(isOwnedList = false)

            // ----- Assert -----
            result.edition?.owned shouldBe true
        }

        @Test
        fun `returns null book when book relation is null`() {
            // ----- Arrange -----
            val listBookEntity = stubListBookEntity(listBookId = 42)

            val listBookFull = stubListBookFull(
                listBook = listBookEntity,
                book = null,
            )

            // ----- Act -----
            val result = listBookFull.toModel(isOwnedList = false)

            // ----- Assert -----
            result.book shouldBe null
            result.listBookId shouldBe 42
        }

        @Test
        fun `carries the book's user tags in category order`() {
            // ----- Arrange -----
            val listBookFull = stubListBookFull(
                userTags = listOf(
                    BookUserTagEntity(
                        bookId = 1,
                        category = TagCategory.OTHER.name,
                        name = "reread",
                        spoiler = false,
                    ),
                    BookUserTagEntity(
                        bookId = 1,
                        category = TagCategory.MOOD.name,
                        name = "cozy",
                        spoiler = false,
                    ),
                ),
            )

            // ----- Act -----
            val result = listBookFull.toModel(isOwnedList = false)

            // ----- Assert -----
            result.userTags.map { it.name } shouldBe listOf(
                "cozy",
                "reread",
            )
        }

        @Test
        fun `returns null edition when edition relation is null`() {
            // ----- Arrange -----
            val listBookEntity = stubListBookEntity(listBookId = 43)

            val listBookFull = stubListBookFull(
                listBook = listBookEntity,
                edition = null,
            )

            // ----- Act -----
            val result = listBookFull.toModel(isOwnedList = false)

            // ----- Assert -----
            result.edition shouldBe null
            result.listBookId shouldBe 43
        }

        @Test
        fun `shows the cached userBook edition while keeping the row edition`() {
            // ----- Arrange -----
            val userBookEditionId = 55
            val rowEditionId = 10

            val userBookEditionView = stubBookEditionView(
                entity = stubBookEditionEntity(
                    id = userBookEditionId,
                    bookId = 1,
                ),
                isOwned = false,
            )

            val userBookEditionWithAuthors = stubBookEditionWithAuthors(editionView = userBookEditionView)

            val rowEditionView = stubBookEditionView(
                entity = stubBookEditionEntity(
                    id = rowEditionId,
                    bookId = 1,
                ),
                isOwned = false,
            )

            val rowEditionWithAuthors = stubBookEditionWithAuthors(editionView = rowEditionView)

            val userBookWithJournals = stubUserBookWithJournals(
                userBook = stubUserBookEntity(editionId = userBookEditionId),
            )

            val bookFullEntity = stubBookFullEntity(
                book = stubBookEntity(
                    id = 1,
                    defaultEditionId = 99,
                ),
                editions = listOf(userBookEditionWithAuthors),
                userBookWithJournals = userBookWithJournals,
            )

            val listBookFull = stubListBookFull(
                listBook = stubListBookEntity(
                    bookId = 1,
                    editionId = rowEditionId,
                ),
                book = bookFullEntity,
                edition = rowEditionWithAuthors,
            )

            // ----- Act -----
            val result = listBookFull.toModel(isOwnedList = false)

            // ----- Assert -----
            result.shownEdition?.id shouldBe userBookEditionId
            result.edition?.id shouldBe rowEditionId
            result.editionId shouldBe rowEditionId
        }

        @Test
        fun `shows the row edition when the book has no userBook edition even if its default edition differs`() {
            // ----- Arrange -----
            val defaultEditionId = 77
            val rowEditionId = 10

            val defaultEditionView = stubBookEditionView(
                entity = stubBookEditionEntity(
                    id = defaultEditionId,
                    bookId = 1,
                ),
                isOwned = false,
            )

            val defaultEditionWithAuthors = stubBookEditionWithAuthors(editionView = defaultEditionView)

            val rowEditionView = stubBookEditionView(
                entity = stubBookEditionEntity(
                    id = rowEditionId,
                    bookId = 1,
                ),
                isOwned = false,
            )

            val rowEditionWithAuthors = stubBookEditionWithAuthors(editionView = rowEditionView)

            val bookFullEntity = stubBookFullEntity(
                book = stubBookEntity(
                    id = 1,
                    defaultEditionId = defaultEditionId,
                ),
                editions = listOf(defaultEditionWithAuthors),
                userBookWithJournals = null,
            )

            val listBookFull = stubListBookFull(
                listBook = stubListBookEntity(
                    bookId = 1,
                    editionId = rowEditionId,
                ),
                book = bookFullEntity,
                edition = rowEditionWithAuthors,
            )

            // ----- Act -----
            val result = listBookFull.toModel(isOwnedList = false)

            // ----- Assert -----
            result.shownEdition?.id shouldBe rowEditionId
            result.edition?.id shouldBe rowEditionId
            result.editionId shouldBe rowEditionId
        }

        @Test
        fun `shows the row edition when the userBook edition is not cached`() {
            // ----- Arrange -----
            val rowEditionId = 10

            val rowEditionView = stubBookEditionView(
                entity = stubBookEditionEntity(
                    id = rowEditionId,
                    bookId = 1,
                ),
                isOwned = false,
            )

            val rowEditionWithAuthors = stubBookEditionWithAuthors(editionView = rowEditionView)

            val userBookWithJournals = stubUserBookWithJournals(
                userBook = stubUserBookEntity(editionId = 55),
            )

            val bookFullEntity = stubBookFullEntity(
                book = stubBookEntity(
                    id = 1,
                    defaultEditionId = 99,
                ),
                editions = emptyList(),
                userBookWithJournals = userBookWithJournals,
            )

            val listBookFull = stubListBookFull(
                listBook = stubListBookEntity(
                    bookId = 1,
                    editionId = rowEditionId,
                ),
                book = bookFullEntity,
                edition = rowEditionWithAuthors,
            )

            // ----- Act -----
            val result = listBookFull.toModel(isOwnedList = false)

            // ----- Assert -----
            result.shownEdition?.id shouldBe rowEditionId
            result.edition?.id shouldBe rowEditionId
        }

        @Test
        fun `uses list_books edition_id when isOwnedList is true even if userBook has a different edition`() {
            // ----- Arrange -----
            val topLevelEditionId = 10
            val userBookEditionId = 55

            val topLevelEditionEntity = stubBookEditionEntity(
                id = topLevelEditionId,
                bookId = 1,
            )

            val topLevelEditionView = stubBookEditionView(
                entity = topLevelEditionEntity,
                isOwned = false,
            )

            val topLevelEditionWithAuthors = stubBookEditionWithAuthors(editionView = topLevelEditionView)

            val userBookEditionEntity = stubBookEditionEntity(
                id = userBookEditionId,
                bookId = 1,
            )

            val userBookEditionView = stubBookEditionView(
                entity = userBookEditionEntity,
                isOwned = false,
            )

            val userBookEditionWithAuthors = stubBookEditionWithAuthors(editionView = userBookEditionView)

            val userBookEntity = stubUserBookEntity(editionId = userBookEditionId)
            val userBookWithJournals = stubUserBookWithJournals(userBook = userBookEntity)

            val bookEntity = stubBookEntity(
                id = 1,
                defaultEditionId = userBookEditionId,
            )

            val bookFullEntity = stubBookFullEntity(
                book = bookEntity,
                editions = listOf(topLevelEditionWithAuthors, userBookEditionWithAuthors),
                userBookWithJournals = userBookWithJournals,
            )

            val listBookEntity = stubListBookEntity(
                bookId = 1,
                editionId = topLevelEditionId,
            )

            val listBookFull = stubListBookFull(
                listBook = listBookEntity,
                book = bookFullEntity,
                edition = topLevelEditionWithAuthors,
            )

            // ----- Act -----
            val result = listBookFull.toModel(isOwnedList = true)

            // ----- Assert -----
            result.edition?.id shouldBe topLevelEditionId
            result.editionId shouldBe topLevelEditionId
            result.shownEdition?.id shouldBe topLevelEditionId
        }

        @Test
        fun `uses list_books edition_id when isOwnedList is true even if defaultEditionId differs`() {
            // ----- Arrange -----
            val topLevelEditionId = 10
            val defaultEditionId = 77

            val topLevelEditionEntity = stubBookEditionEntity(
                id = topLevelEditionId,
                bookId = 1,
            )

            val topLevelEditionView = stubBookEditionView(
                entity = topLevelEditionEntity,
                isOwned = false,
            )

            val topLevelEditionWithAuthors = stubBookEditionWithAuthors(editionView = topLevelEditionView)

            val defaultEditionEntity = stubBookEditionEntity(
                id = defaultEditionId,
                bookId = 1,
            )

            val defaultEditionView = stubBookEditionView(
                entity = defaultEditionEntity,
                isOwned = false,
            )

            val defaultEditionWithAuthors = stubBookEditionWithAuthors(editionView = defaultEditionView)

            val bookEntity = stubBookEntity(
                id = 1,
                defaultEditionId = defaultEditionId,
            )

            val bookFullEntity = stubBookFullEntity(
                book = bookEntity,
                editions = listOf(topLevelEditionWithAuthors, defaultEditionWithAuthors),
                userBookWithJournals = null,
            )

            val listBookEntity = stubListBookEntity(
                bookId = 1,
                editionId = topLevelEditionId,
            )

            val listBookFull = stubListBookFull(
                listBook = listBookEntity,
                book = bookFullEntity,
                edition = topLevelEditionWithAuthors,
            )

            // ----- Act -----
            val result = listBookFull.toModel(isOwnedList = true)

            // ----- Assert -----
            result.edition?.id shouldBe topLevelEditionId
            result.editionId shouldBe topLevelEditionId
        }
    }
}

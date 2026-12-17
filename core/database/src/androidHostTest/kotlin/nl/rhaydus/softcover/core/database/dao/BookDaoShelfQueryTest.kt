package nl.rhaydus.softcover.core.database.dao

import android.content.Context
import androidx.paging.PagingSource
import androidx.room.Room
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.database.fullScans
import nl.rhaydus.softcover.core.database.mapper.toModel
import nl.rhaydus.softcover.core.database.model.AuthorEntity
import nl.rhaydus.softcover.core.database.model.BookAuthorCrossRef
import nl.rhaydus.softcover.core.database.model.BookEditionEntity
import nl.rhaydus.softcover.core.database.model.BookListEntity
import nl.rhaydus.softcover.core.database.model.BookTagCrossRef
import nl.rhaydus.softcover.core.database.model.BookUserTagEntity
import nl.rhaydus.softcover.core.database.model.EditionAuthorCrossRef
import nl.rhaydus.softcover.core.database.model.ListBookEntity
import nl.rhaydus.softcover.core.database.model.ReadingJournalEntity
import nl.rhaydus.softcover.core.database.model.ShelfManualOrderEntity
import nl.rhaydus.softcover.core.database.model.TagEntity
import nl.rhaydus.softcover.core.database.model.UserBookReadEntity
import nl.rhaydus.softcover.core.database.queryPlan
import nl.rhaydus.softcover.core.database.sort.LibraryShelfQuery
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookDeadline
import nl.rhaydus.softcover.core.domain.model.BookShelf
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.DeadlineUnit
import nl.rhaydus.softcover.core.domain.model.LibrarySortMode
import nl.rhaydus.softcover.core.domain.model.LibrarySortSettings
import nl.rhaydus.softcover.core.domain.model.ShelfFilters
import nl.rhaydus.softcover.core.domain.model.ShelfQuery
import nl.rhaydus.softcover.core.domain.model.ShelfStats
import nl.rhaydus.softcover.core.domain.model.SortDirection
import nl.rhaydus.softcover.core.domain.model.TagCategory
import nl.rhaydus.softcover.core.domain.model.UserBook
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import nl.rhaydus.softcover.core.domain.model.UserTag
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BookDaoShelfQueryTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: SoftcoverDatabase
    private lateinit var dao: BookDao

    private val readShelf = BookShelf.Status(status = UserBookStatus.READ)

    private val titleAscending = ShelfQuery(
        sort = LibrarySortSettings(
            mode = LibrarySortMode.TITLE,
            direction = SortDirection.ASCENDING,
        ),
    )

    @BeforeEach
    fun setUp() {
        val context: Context = mockk(relaxed = true)

        database = SoftcoverDatabase.build(
            builder = Room.inMemoryDatabaseBuilder(context = context),
            queryContext = testDispatcher,
        )

        dao = database.bookDao()
    }

    @AfterEach
    fun tearDown() {
        database.close()
    }

    private suspend fun book(
        id: Int,
        title: String = "Book $id",
        status: BookStatus? = null,
        rating: Double = 0.0,
        releaseYear: Int = 2020,
        editionId: Int? = null,
        lastReadDate: String? = null,
        createdAt: String? = null,
        dateAdded: String = "2024-01-01",
    ) = dao.cacheBook(
        book = Book(
            id = id,
            bookTitle = title,
            editions = emptyList(),
            defaultEdition = null,
            rating = rating,
            description = "",
            releaseYear = releaseYear,
            coverUrl = "",
            authors = emptyList(),
            usersCount = 0,
            ratingsCount = 0,
            bookSeries = null,
            positionsInSeries = emptyList(),
            isCompilation = false,
            userBook = status?.let {
                UserBook(
                    id = id * 10,
                    status = it,
                    dateAdded = dateAdded,
                    createdAt = createdAt,
                    privacySettingId = 1,
                    reviewHasSpoilers = false,
                    editionId = editionId,
                    lastReadDate = lastReadDate,
                    rating = null,
                    referrerUserId = null,
                    reviewedAt = null,
                    updatedAt = null,
                    journals = emptyList(),
                    reads = emptyList(),
                )
            },
        ),
    )

    private suspend fun edition(
        id: Int,
        bookId: Int,
        title: String? = null,
        pages: Int? = null,
        format: String = "",
    ) = dao.insertEditions(
        listOf(
            BookEditionEntity(
                id = id,
                canonicalId = null,
                bookId = bookId,
                publisher = null,
                title = title,
                url = null,
                localImagePath = null,
                isbn10 = null,
                isbn13 = null,
                pages = pages,
                audioSeconds = null,
                releaseYear = 2020,
                releaseDate = null,
                format = format,
                readingFormatId = null,
            ),
        ),
    )

    private suspend fun list(
        id: Int,
        slug: String = "list-$id",
    ) = dao.insertBookList(
        BookListEntity(
            id = id,
            name = slug,
            slug = slug,
        ),
    )

    private suspend fun listBook(
        listBookId: Int,
        listId: Int,
        bookId: Int,
        editionId: Int,
        position: Int? = null,
        addedAt: String? = null,
    ) = dao.insertListBook(
        ListBookEntity(
            listBookId = listBookId,
            listId = listId,
            bookId = bookId,
            editionId = editionId,
            position = position,
            addedAt = addedAt,
        ),
    )

    private suspend fun own(
        editionId: Int,
        bookId: Int,
    ) {
        list(
            id = OWNED_LIST_ID,
            slug = "owned",
        )

        listBook(
            listBookId = OWNED_LIST_ID * 1000 + editionId,
            listId = OWNED_LIST_ID,
            bookId = bookId,
            editionId = editionId,
        )
    }

    private suspend fun tag(
        tagId: Int,
        vararg bookIds: Int,
    ) {
        dao.insertTags(
            listOf(
                TagEntity(
                    id = tagId,
                    name = "Tag $tagId",
                    category = TagCategory.GENRE.name,
                ),
            ),
        )

        dao.insertBookTags(
            bookIds.map {
                BookTagCrossRef(
                    bookId = it,
                    tagId = tagId,
                )
            },
        )
    }

    private suspend fun userTag(
        bookId: Int,
        name: String,
    ) = database.bookUserTagDao().insertAll(
        listOf(
            BookUserTagEntity(
                bookId = bookId,
                category = TagCategory.MOOD.name,
                name = name,
                spoiler = false,
            ),
        ),
    )

    private fun deadlinesOf(vararg dates: Pair<Int, LocalDate>): Map<Int, BookDeadline> = dates.associate { (bookId, date) ->
        bookId to BookDeadline(
            bookId = bookId,
            deadlineDate = date,
            setAt = LocalDate.parse("2026-12-01"),
            initialPerDay = 10f,
            unit = DeadlineUnit.PAGES,
        )
    }

    private suspend fun finishedRead(
        id: Int,
        bookId: Int,
        finishedAt: String?,
    ) = dao.insertUserBookReads(
        listOf(
            UserBookReadEntity(
                id = id,
                userBookId = bookId * 10,
                currentPage = null,
                currentSeconds = null,
                progress = null,
                startedAt = null,
                finishedAt = finishedAt,
                finishedAtPrecision = null,
                editionPages = null,
            ),
        ),
    )

    private suspend fun author(
        id: Int,
        name: String,
        bookId: Int? = null,
        editionId: Int? = null,
    ) {
        dao.insertAuthors(
            listOf(
                AuthorEntity(
                    id = id,
                    name = name,
                    isBipoc = null,
                    isLgbtq = null,
                    genderId = null,
                ),
            ),
        )

        bookId?.let {
            dao.insertBookAuthors(
                listOf(
                    BookAuthorCrossRef(
                        bookId = it,
                        authorId = id,
                    ),
                ),
            )
        }

        editionId?.let {
            dao.insertEditionAuthors(
                listOf(
                    EditionAuthorCrossRef(
                        editionId = it,
                        authorId = id,
                    ),
                ),
            )
        }
    }

    private suspend fun <T : Any> PagingSource<Int, T>.loadAll(): List<T> = load(
        PagingSource.LoadParams.Refresh(
            key = null,
            loadSize = 100,
            placeholdersEnabled = false,
        ),
    ).shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, T>>().data

    private suspend fun shelfIds(
        shelf: BookShelf = readShelf,
        query: ShelfQuery = titleAscending,
        deadlines: Map<Int, BookDeadline> = emptyMap(),
    ): List<Int> = dao.shelfBooksPagingSource(
        shelf = shelf,
        query = query,
        deadlines = deadlines,
    ).loadAll().map { it.book.book.id }

    private suspend fun listRowIds(
        listId: Int,
        query: ShelfQuery = ShelfQuery(sort = LibrarySortSettings.defaultFor(mode = LibrarySortMode.ORDER)),
    ): List<Int> = dao.listBooksPagingSource(
        listId = listId,
        query = query,
    ).loadAll().map { it.listBook.listBookId }

    private fun filtered(filters: ShelfFilters) = titleAscending.copy(filters = filters)

    @Nested
    inner class BookShelfMembership {
        @Test
        fun `all shelf holds the active statuses and the books on enabled lists`() = runTest(testDispatcher) {
            // ----- Arrange -----
            book(
                id = 1,
                title = "A",
                status = BookStatus.Read,
            )

            book(
                id = 2,
                title = "B",
                status = BookStatus.WantToRead,
            )

            book(
                id = 3,
                title = "C",
            )

            book(
                id = 4,
                title = "D",
            )

            list(id = 7)
            list(id = 8)

            edition(
                id = 30,
                bookId = 3,
            )

            edition(
                id = 40,
                bookId = 4,
            )

            listBook(
                listBookId = 1,
                listId = 7,
                bookId = 3,
                editionId = 30,
            )

            listBook(
                listBookId = 2,
                listId = 8,
                bookId = 4,
                editionId = 40,
            )

            // ----- Act -----
            val ids = shelfIds(
                shelf = BookShelf.All(
                    statuses = setOf(UserBookStatus.READ),
                    listIds = setOf(7),
                ),
            )

            // ----- Assert -----
            ids shouldContainExactly listOf(1, 3)
        }

        @Test
        fun `manual sort follows the stored shelf positions with unpositioned books last`() = runTest(testDispatcher) {
            // ----- Arrange -----
            book(
                id = 1,
                status = BookStatus.Read,
            )

            book(
                id = 2,
                status = BookStatus.Read,
            )

            book(
                id = 3,
                status = BookStatus.Read,
            )

            dao.upsertShelfManualOrder(
                listOf(
                    ShelfManualOrderEntity(
                        statusCode = UserBookStatus.READ.code,
                        bookId = 3,
                        position = 0,
                    ),
                    ShelfManualOrderEntity(
                        statusCode = UserBookStatus.READ.code,
                        bookId = 1,
                        position = 1,
                    ),
                ),
            )

            // ----- Act -----
            val ids = shelfIds(query = ShelfQuery(sort = LibrarySortSettings.defaultFor(mode = LibrarySortMode.MANUAL)))

            // ----- Assert -----
            ids shouldContainExactly listOf(3, 1, 2)
        }

        @Test
        fun `all shelf ignores a manual sort and orders by date added`() = runTest(testDispatcher) {
            // ----- Arrange -----
            book(
                id = 1,
                title = "B",
                status = BookStatus.Read,
            )

            book(
                id = 2,
                title = "A",
                status = BookStatus.Read,
            )

            // ----- Act -----
            val ids = shelfIds(
                shelf = BookShelf.All(
                    statuses = setOf(UserBookStatus.READ),
                    listIds = emptySet(),
                ),
                query = ShelfQuery(sort = LibrarySortSettings.defaultFor(mode = LibrarySortMode.MANUAL)),
            )

            // ----- Assert -----
            ids shouldContainExactly listOf(2, 1)
        }
    }

    @Nested
    inner class BookShelfFilters {
        @Test
        fun `included tags must all match and an excluded tag removes the book`() = runTest(testDispatcher) {
            // ----- Arrange -----
            book(
                id = 1,
                title = "A",
                status = BookStatus.Read,
            )

            book(
                id = 2,
                title = "B",
                status = BookStatus.Read,
            )

            book(
                id = 3,
                title = "C",
                status = BookStatus.Read,
            )

            tag(
                1,
                1,
                2,
                3,
            )

            tag(
                2,
                1,
                2,
            )

            tag(
                3,
                2,
            )

            // ----- Act -----
            val ids = shelfIds(
                query = filtered(
                    ShelfFilters(
                        includedTagIds = setOf(1, 2),
                        excludedTagIds = setOf(3),
                    ),
                ),
            )

            // ----- Assert -----
            ids shouldContainExactly listOf(1)
        }

        @Test
        fun `user tags match on category and name`() = runTest(testDispatcher) {
            // ----- Arrange -----
            book(
                id = 1,
                title = "A",
                status = BookStatus.Read,
            )

            book(
                id = 2,
                title = "B",
                status = BookStatus.Read,
            )

            book(
                id = 3,
                title = "C",
                status = BookStatus.Read,
            )

            userTag(
                bookId = 1,
                name = "cozy",
            )

            userTag(
                bookId = 2,
                name = "cozy",
            )

            userTag(
                bookId = 2,
                name = "dark",
            )

            val cozy = UserTag(
                name = "cozy",
                category = TagCategory.MOOD,
            )

            val dark = UserTag(
                name = "dark",
                category = TagCategory.MOOD,
            )

            val genreCozy = UserTag(
                name = "cozy",
                category = TagCategory.GENRE,
            )

            // ----- Act -----
            val included = shelfIds(
                query = filtered(
                    ShelfFilters(
                        includedUserTags = setOf(cozy),
                        excludedUserTags = setOf(dark),
                    ),
                ),
            )

            val otherCategory = shelfIds(query = filtered(ShelfFilters(includedUserTags = setOf(genreCozy))))

            // ----- Assert -----
            included shouldContainExactly listOf(1)
            otherCategory shouldContainExactly emptyList()
        }

        @Test
        fun `rating and release year filters keep only matching books`() = runTest(testDispatcher) {
            // ----- Arrange -----
            book(
                id = 1,
                title = "A",
                status = BookStatus.Read,
                rating = 4.5,
                releaseYear = 2020,
            )

            book(
                id = 2,
                title = "B",
                status = BookStatus.Read,
                rating = 3.0,
                releaseYear = 2020,
            )

            book(
                id = 3,
                title = "C",
                status = BookStatus.Read,
                rating = 4.8,
                releaseYear = 0,
            )

            // ----- Act -----
            val ids = shelfIds(
                query = filtered(
                    ShelfFilters(
                        ratingMin = 4.0,
                        releaseYears = setOf(2020),
                    ),
                ),
            )

            // ----- Assert -----
            ids shouldContainExactly listOf(1)
        }

        @Test
        fun `read year takes the later of the newest finished read and the last read date`() = runTest(testDispatcher) {
            // ----- Arrange -----
            book(
                id = 1,
                title = "A",
                status = BookStatus.Read,
                lastReadDate = "2022-05-01",
            )

            book(
                id = 2,
                title = "B",
                status = BookStatus.Read,
                lastReadDate = "2021-01-01",
            )

            book(
                id = 3,
                title = "C",
                status = BookStatus.Read,
                lastReadDate = "unknown",
            )

            book(
                id = 4,
                title = "D",
                status = BookStatus.Read,
            )

            finishedRead(
                id = 1,
                bookId = 1,
                finishedAt = "2021-03-01",
            )

            finishedRead(
                id = 2,
                bookId = 2,
                finishedAt = "2022-07-01",
            )

            finishedRead(
                id = 3,
                bookId = 3,
                finishedAt = "2022-02-02",
            )

            // ----- Act -----
            val ids = shelfIds(query = filtered(ShelfFilters(readYear = 2022)))

            // ----- Assert -----
            ids shouldContainExactly listOf(1, 2, 3)
        }

        @Test
        fun `format and owned match any edition of the book`() = runTest(testDispatcher) {
            // ----- Arrange -----
            book(
                id = 1,
                title = "A",
                status = BookStatus.Read,
            )

            book(
                id = 2,
                title = "B",
                status = BookStatus.Read,
            )

            edition(
                id = 10,
                bookId = 1,
                format = "Hardcover",
            )

            edition(
                id = 11,
                bookId = 1,
                format = "Ebook",
            )

            edition(
                id = 20,
                bookId = 2,
                format = "Hardcover",
            )

            own(
                editionId = 11,
                bookId = 1,
            )

            // ----- Act -----
            val ebooks = shelfIds(query = filtered(ShelfFilters(formats = setOf("Ebook"))))
            val owned = shelfIds(query = filtered(ShelfFilters(owned = true)))
            val notOwned = shelfIds(query = filtered(ShelfFilters(owned = false)))

            // ----- Assert -----
            ebooks shouldContainExactly listOf(1)
            owned shouldContainExactly listOf(1)
            notOwned shouldContainExactly listOf(2)
        }

        @Test
        fun `search matches title or author case-insensitively and treats wildcards literally`() = runTest(testDispatcher) {
            // ----- Arrange -----
            book(
                id = 1,
                title = "Dune",
                status = BookStatus.Read,
            )

            book(
                id = 2,
                title = "Other",
                status = BookStatus.Read,
            )

            book(
                id = 3,
                title = "100% Wild",
                status = BookStatus.Read,
            )

            book(
                id = 4,
                title = "1000 Wild",
                status = BookStatus.Read,
            )

            author(
                id = 1,
                name = "Frank Herbert",
                bookId = 2,
            )

            // ----- Act -----
            val byTitle = shelfIds(query = titleAscending.copy(search = " dUNE "))
            val byAuthor = shelfIds(query = titleAscending.copy(search = "herbert"))
            val literal = shelfIds(query = titleAscending.copy(search = "0%"))

            // ----- Assert -----
            byTitle shouldContainExactly listOf(1)
            byAuthor shouldContainExactly listOf(2)
            literal shouldContainExactly listOf(3)
        }
    }

    @Nested
    inner class BookShelfShownTitle {
        private suspend fun shownTitleFixture() {
            book(
                id = 1,
                title = "The Shadow of the Wind",
                status = BookStatus.Read,
                editionId = 11,
            )

            edition(
                id = 11,
                bookId = 1,
                title = "La Sombra del Viento",
            )

            book(
                id = 2,
                title = "Middlemarch",
                status = BookStatus.Read,
            )

            book(
                id = 3,
                title = "Anna Karenina",
                status = BookStatus.Read,
            )

            edition(
                id = 32,
                bookId = 3,
                title = "Zuzana",
            )

            edition(
                id = 31,
                bookId = 3,
                title = "Betty",
            )

            own(
                editionId = 32,
                bookId = 3,
            )

            listBook(
                listBookId = OWNED_LIST_ID * 1000 + 31,
                listId = OWNED_LIST_ID,
                bookId = 3,
                editionId = 31,
            )

            book(
                id = 4,
                title = "Circe",
                status = BookStatus.Read,
                editionId = 41,
            )

            edition(
                id = 41,
                bookId = 4,
                title = "\u00A0\u2003 ",
            )

            edition(
                id = 42,
                bookId = 4,
                title = "Aardvark",
            )

            listBook(
                listBookId = OWNED_LIST_ID * 1000 + 42,
                listId = OWNED_LIST_ID,
                bookId = 4,
                editionId = 42,
            )
        }

        @Test
        fun `a title sort reads the title each book shows`() = runTest(testDispatcher) {
            // ----- Arrange -----
            shownTitleFixture()

            // ----- Act -----
            val rows = dao.shelfBooksPagingSource(
                shelf = readShelf,
                query = titleAscending,
                deadlines = emptyMap(),
            ).loadAll()

            // ----- Assert -----
            rows.map { it.book.book.id } shouldContainExactly listOf(3, 4, 1, 2)

            rows.map { it.book.toModel().displayTitle } shouldContainExactly listOf(
                "Betty",
                "Circe",
                "La Sombra del Viento",
                "Middlemarch",
            )
        }

        @Test
        fun `search matches the shown title or the book title, not another edition's`() = runTest(testDispatcher) {
            // ----- Arrange -----
            shownTitleFixture()

            // ----- Act -----
            val byShownTitle = shelfIds(query = titleAscending.copy(search = "sombra"))
            val byBookTitle = shelfIds(query = titleAscending.copy(search = "shadow"))
            val byOtherEdition = shelfIds(query = titleAscending.copy(search = "zuzana"))

            // ----- Assert -----
            byShownTitle shouldContainExactly listOf(1)
            byBookTitle shouldContainExactly listOf(1)
            byOtherEdition shouldContainExactly emptyList()
        }
    }

    @Nested
    inner class BookShelfStatsAndFacets {
        @Test
        fun `stats count the filtered books and sum their current edition pages`() = runTest(testDispatcher) {
            // ----- Arrange -----
            book(
                id = 1,
                title = "A",
                status = BookStatus.Read,
                editionId = 11,
            )

            book(
                id = 2,
                title = "B",
                status = BookStatus.Read,
            )

            book(
                id = 3,
                title = "C",
                status = BookStatus.Read,
            )

            book(
                id = 4,
                title = "D",
                status = BookStatus.WantToRead,
            )

            edition(
                id = 10,
                bookId = 1,
                pages = 100,
            )

            edition(
                id = 11,
                bookId = 1,
                pages = 300,
            )

            edition(
                id = 20,
                bookId = 2,
                pages = 200,
            )

            edition(
                id = 21,
                bookId = 2,
                pages = 250,
            )

            own(
                editionId = 21,
                bookId = 2,
            )

            edition(
                id = 30,
                bookId = 3,
                pages = 50,
            )

            // ----- Act -----
            val stats = dao.observeShelfStats(
                shelf = readShelf,
                query = titleAscending,
            ).first()

            // ----- Assert -----
            stats shouldBe ShelfStats(
                itemCount = 3,
                totalPages = 600,
            )
        }

        @Test
        fun `facets describe the unfiltered shelf`() = runTest(testDispatcher) {
            // ----- Arrange -----
            book(
                id = 1,
                status = BookStatus.Read,
                rating = 4.2,
                releaseYear = 2019,
                lastReadDate = "2023-01-01",
            )

            book(
                id = 2,
                status = BookStatus.Read,
                rating = 3.1,
                releaseYear = 0,
                lastReadDate = "2021-06-01",
            )

            book(
                id = 3,
                status = BookStatus.WantToRead,
                rating = 5.0,
                releaseYear = 2001,
            )

            tag(
                1,
                1,
            )

            tag(
                2,
                1,
                2,
            )

            userTag(
                bookId = 2,
                name = "cozy",
            )

            edition(
                id = 10,
                bookId = 1,
                format = "Ebook",
            )

            edition(
                id = 20,
                bookId = 2,
                format = " ",
            )

            edition(
                id = 30,
                bookId = 3,
                format = "Audiobook",
            )

            own(
                editionId = 10,
                bookId = 1,
            )

            // ----- Act -----
            val facets = dao.observeShelfFacets(
                shelf = readShelf,
                deadlineBookIds = emptySet(),
            ).first()

            val wantToRead = dao.observeShelfFacets(
                shelf = BookShelf.Status(status = UserBookStatus.WANT_TO_READ),
                deadlineBookIds = emptySet(),
            ).first()

            // ----- Assert -----
            facets.tags.map { it.id to it.count } shouldContainExactly listOf(2 to 2, 1 to 1)
            facets.userTags.map { it.name to it.count } shouldContainExactly listOf("cozy" to 1)
            facets.formats shouldContainExactly listOf("Ebook")
            facets.releaseYears shouldContainExactly listOf(2019)
            facets.readYears shouldContainExactly listOf(2023, 2021)
            facets.hasOwned shouldBe true
            facets.maxRating shouldBe 4.2

            wantToRead.readYears shouldContainExactly emptyList()
            wantToRead.hasOwned shouldBe false
        }

        @Test
        fun `facets flag in-progress, finished and deadlined books on the shelf`() = runTest(testDispatcher) {
            // ----- Arrange -----
            book(
                id = 1,
                status = BookStatus.Paused,
            )

            book(
                id = 2,
                status = BookStatus.Read,
            )

            book(
                id = 3,
                status = BookStatus.WantToRead,
            )

            // ----- Act -----
            val all = dao.observeShelfFacets(
                shelf = BookShelf.All(
                    statuses = UserBookStatus.entries.toSet(),
                    listIds = emptySet(),
                ),
                deadlineBookIds = setOf(1),
            ).first()

            val wantToRead = dao.observeShelfFacets(
                shelf = BookShelf.Status(status = UserBookStatus.WANT_TO_READ),
                deadlineBookIds = setOf(1),
            ).first()

            // ----- Assert -----
            all.hasInProgress shouldBe true
            all.hasFinished shouldBe true
            all.hasDeadline shouldBe true

            wantToRead.hasInProgress shouldBe false
            wantToRead.hasFinished shouldBe false
            wantToRead.hasDeadline shouldBe false
        }
    }

    @Nested
    inner class ListTabs {
        @Test
        fun `rows without a cached edition are left out and the rest keep the list order`() = runTest(testDispatcher) {
            // ----- Arrange -----
            list(id = 7)
            book(id = 1)
            book(id = 2)
            book(id = 3)
            book(id = 4)

            edition(
                id = 10,
                bookId = 1,
            )

            edition(
                id = 20,
                bookId = 2,
            )

            edition(
                id = 40,
                bookId = 4,
            )

            listBook(
                listBookId = 1,
                listId = 7,
                bookId = 1,
                editionId = 10,
                addedAt = "2024-01-01",
            )

            listBook(
                listBookId = 2,
                listId = 7,
                bookId = 2,
                editionId = 20,
                position = 1,
            )

            listBook(
                listBookId = 3,
                listId = 7,
                bookId = 3,
                editionId = 30,
                position = 0,
            )

            listBook(
                listBookId = 4,
                listId = 7,
                bookId = 4,
                editionId = 40,
                addedAt = "2024-05-01",
            )

            // ----- Act -----
            val ids = listRowIds(listId = 7)

            // ----- Assert -----
            ids shouldContainExactly listOf(2, 4, 1)
        }

        @Test
        fun `a title sort reads the shown edition and descending reverses the tie-break`() = runTest(testDispatcher) {
            // ----- Arrange -----
            list(id = 7)

            book(
                id = 1,
                status = BookStatus.Read,
                editionId = 11,
            )

            book(id = 2)
            book(id = 3)

            edition(
                id = 10,
                bookId = 1,
                title = "Zebra",
            )

            edition(
                id = 11,
                bookId = 1,
                title = "Apple",
            )

            edition(
                id = 20,
                bookId = 2,
                title = "Mango",
            )

            edition(
                id = 30,
                bookId = 3,
                title = "Mango",
            )

            listBook(
                listBookId = 1,
                listId = 7,
                bookId = 1,
                editionId = 10,
            )

            listBook(
                listBookId = 2,
                listId = 7,
                bookId = 2,
                editionId = 20,
                position = 0,
            )

            listBook(
                listBookId = 3,
                listId = 7,
                bookId = 3,
                editionId = 30,
                position = 1,
            )

            // ----- Act -----
            val ascending = listRowIds(
                listId = 7,
                query = ShelfQuery(
                    sort = LibrarySortSettings(
                        mode = LibrarySortMode.TITLE,
                        direction = SortDirection.ASCENDING,
                    ),
                ),
            )

            val descending = listRowIds(
                listId = 7,
                query = ShelfQuery(
                    sort = LibrarySortSettings(
                        mode = LibrarySortMode.TITLE,
                        direction = SortDirection.DESCENDING,
                    ),
                ),
            )

            // ----- Assert -----
            ascending shouldContainExactly listOf(1, 2, 3)
            descending shouldContainExactly listOf(3, 2, 1)
        }

        @Test
        fun `the owned list shows its own edition rather than the reader's`() = runTest(testDispatcher) {
            // ----- Arrange -----
            book(
                id = 1,
                status = BookStatus.Read,
                editionId = 11,
            )

            edition(
                id = 10,
                bookId = 1,
                title = "Owned copy",
                format = "Hardcover",
            )

            edition(
                id = 11,
                bookId = 1,
                title = "Reader copy",
                format = "Ebook",
            )

            own(
                editionId = 10,
                bookId = 1,
            )

            list(id = 7)

            listBook(
                listBookId = 1,
                listId = 7,
                bookId = 1,
                editionId = 10,
            )

            // ----- Act -----
            val ownedHardcover = listRowIds(
                listId = OWNED_LIST_ID,
                query = ShelfQuery(
                    sort = LibrarySortSettings.defaultFor(mode = LibrarySortMode.ORDER),
                    filters = ShelfFilters(formats = setOf("Hardcover")),
                ),
            )

            val listEbook = listRowIds(
                listId = 7,
                query = ShelfQuery(
                    sort = LibrarySortSettings.defaultFor(mode = LibrarySortMode.ORDER),
                    filters = ShelfFilters(
                        formats = setOf("Ebook"),
                        owned = false,
                    ),
                ),
            )

            // ----- Assert -----
            ownedHardcover shouldContainExactly listOf(OWNED_LIST_ID * 1000 + 10)
            listEbook shouldContainExactly listOf(1)
        }

        @Test
        fun `search on a list matches the shown edition's title, the book title and the edition's authors`() = runTest(testDispatcher) {
            // ----- Arrange -----
            list(id = 7)

            book(
                id = 1,
                title = "Book title",
            )

            book(id = 2)

            edition(
                id = 10,
                bookId = 1,
                title = "Edition title",
            )

            edition(
                id = 20,
                bookId = 2,
                title = "Other",
            )

            author(
                id = 1,
                name = "Book Author",
                bookId = 2,
            )

            author(
                id = 2,
                name = "Translator",
                editionId = 20,
            )

            listBook(
                listBookId = 1,
                listId = 7,
                bookId = 1,
                editionId = 10,
            )

            listBook(
                listBookId = 2,
                listId = 7,
                bookId = 2,
                editionId = 20,
            )

            // ----- Act -----
            val bookTitle = listRowIds(
                listId = 7,
                query = ShelfQuery(
                    sort = titleAscending.sort,
                    search = "book title",
                ),
            )

            val editionTitle = listRowIds(
                listId = 7,
                query = ShelfQuery(
                    sort = titleAscending.sort,
                    search = "edition",
                ),
            )

            val bookAuthor = listRowIds(
                listId = 7,
                query = ShelfQuery(
                    sort = titleAscending.sort,
                    search = "book author",
                ),
            )

            val editionAuthor = listRowIds(
                listId = 7,
                query = ShelfQuery(
                    sort = titleAscending.sort,
                    search = "translator",
                ),
            )

            // ----- Assert -----
            bookTitle shouldContainExactly listOf(1)
            editionTitle shouldContainExactly listOf(1)
            bookAuthor shouldContainExactly emptyList()
            editionAuthor shouldContainExactly listOf(2)
        }

        @Test
        fun `list stats and facets cover the rows with a cached edition`() = runTest(testDispatcher) {
            // ----- Arrange -----
            list(id = 7)

            book(
                id = 1,
                rating = 3.5,
                releaseYear = 2018,
            )

            book(
                id = 2,
                rating = 4.9,
                releaseYear = 2015,
            )

            edition(
                id = 10,
                bookId = 1,
                format = "Paperback",
            )

            tag(
                1,
                1,
                2,
            )

            listBook(
                listBookId = 1,
                listId = 7,
                bookId = 1,
                editionId = 10,
            )

            listBook(
                listBookId = 2,
                listId = 7,
                bookId = 2,
                editionId = 20,
            )

            // ----- Act -----
            val stats = dao.observeListStats(
                listId = 7,
                query = titleAscending,
            ).first()

            val facets = dao.observeListFacets(listId = 7).first()

            // ----- Assert -----
            stats shouldBe ShelfStats(
                itemCount = 1,
                totalPages = 0,
            )

            facets.tags.map { it.id to it.count } shouldContainExactlyInAnyOrder listOf(1 to 1)
            facets.formats shouldContainExactly listOf("Paperback")
            facets.releaseYears shouldContainExactly listOf(2018)
            facets.maxRating shouldBe 3.5
            facets.hasOwned shouldBe false
        }
    }

    private companion object {
        const val OWNED_LIST_ID = 99
    }

    @Nested
    inner class PagedRows {
        @Test
        fun `a shelf row carries its book's user tags`() = runTest(testDispatcher) {
            // ----- Arrange -----
            book(
                id = 1,
                title = "A",
                status = BookStatus.Read,
            )

            book(
                id = 2,
                title = "B",
                status = BookStatus.Read,
            )

            userTag(
                bookId = 1,
                name = "cozy",
            )

            userTag(
                bookId = 1,
                name = "dark",
            )

            // ----- Act -----
            val rows = dao.shelfBooksPagingSource(
                shelf = readShelf,
                query = titleAscending,
                deadlines = emptyMap(),
            ).loadAll()

            // ----- Assert -----
            rows[0].userTags.map { it.name } shouldContainExactlyInAnyOrder listOf("cozy", "dark")
            rows[1].userTags shouldBe emptyList()
        }

        @Test
        fun `a list row carries its book's user tags`() = runTest(testDispatcher) {
            // ----- Arrange -----
            list(id = 7)
            book(id = 1)

            edition(
                id = 10,
                bookId = 1,
            )

            listBook(
                listBookId = 1,
                listId = 7,
                bookId = 1,
                editionId = 10,
            )

            userTag(
                bookId = 1,
                name = "cozy",
            )

            // ----- Act -----
            val rows = dao.listBooksPagingSource(
                listId = 7,
                query = ShelfQuery(sort = LibrarySortSettings.defaultFor(mode = LibrarySortMode.ORDER)),
            ).loadAll()

            // ----- Assert -----
            rows.single().userTags.map { it.name } shouldContainExactly listOf("cozy")
        }
    }

    @Nested
    inner class ShelfManualOrderRange {
        private val manual = ShelfQuery(sort = LibrarySortSettings.defaultFor(mode = LibrarySortMode.MANUAL))

        @Test
        fun `a range below the top pins the books above it and keeps the rest in their order`() = runTest(testDispatcher) {
            // ----- Arrange -----
            (1..5).forEach { id ->
                book(
                    id = id,
                    status = BookStatus.Read,
                )
            }

            // ----- Act -----
            dao.applyShelfManualOrderRange(
                status = readShelf,
                query = manual,
                deadlines = emptyMap(),
                startPosition = 2,
                orderedBookIds = listOf(2, 3),
            )

            // ----- Assert -----
            shelfIds(query = manual) shouldContainExactly listOf(5, 4, 2, 3, 1)
        }

        @Test
        fun `a range at the top rewrites the stored positions it covers and keeps those below`() = runTest(testDispatcher) {
            // ----- Arrange -----
            (1..4).forEach { id ->
                book(
                    id = id,
                    status = BookStatus.Read,
                )
            }

            dao.applyShelfManualOrderPrefix(
                statusCode = UserBookStatus.READ.code,
                prefixBookIds = listOf(1, 2, 3, 4),
            )

            // ----- Act -----
            dao.applyShelfManualOrderRange(
                status = readShelf,
                query = manual,
                deadlines = emptyMap(),
                startPosition = 0,
                orderedBookIds = listOf(2, 1),
            )

            // ----- Assert -----
            shelfIds(query = manual) shouldContainExactly listOf(2, 1, 3, 4)
        }

        @Test
        fun `the ids above a range are read without a full table scan`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val sql = LibraryShelfQuery.bookIdPrefix(
                shelf = readShelf,
                query = manual,
                deadlines = emptyMap(),
                limit = 2,
            ).sql

            // ----- Act -----
            val plan = database.queryPlan(sql = sql)

            // ----- Assert -----
            plan.fullScans() shouldBe emptyList()
        }
    }

    @Nested
    inner class DeadlineSort {
        private fun byDeadline(direction: SortDirection) = ShelfQuery(
            sort = LibrarySortSettings(
                mode = LibrarySortMode.DEADLINE_URGENCY,
                direction = direction,
            ),
        )

        @Test
        fun `the soonest deadline comes first and books without one come last`() = runTest(testDispatcher) {
            // ----- Arrange -----
            (1..3).forEach { id ->
                book(
                    id = id,
                    status = BookStatus.Read,
                )
            }

            val deadlines = deadlinesOf(
                1 to LocalDate.parse("2027-03-01"),
                2 to LocalDate.parse("2027-01-01"),
            )

            // ----- Act -----
            val ids = shelfIds(
                query = byDeadline(direction = SortDirection.ASCENDING),
                deadlines = deadlines,
            )

            // ----- Assert -----
            ids shouldContainExactly listOf(2, 1, 3)
        }

        @Test
        fun `a shelf without deadlines keeps the newest book first`() = runTest(testDispatcher) {
            // ----- Arrange -----
            (1..3).forEach { id ->
                book(
                    id = id,
                    status = BookStatus.Read,
                )
            }

            // ----- Act -----
            val ids = shelfIds(query = byDeadline(direction = SortDirection.ASCENDING))

            // ----- Assert -----
            ids shouldContainExactly listOf(3, 2, 1)
        }
    }

    @Nested
    inner class ReadingDateSort {
        private fun byReadingDate(direction: SortDirection) = ShelfQuery(
            sort = LibrarySortSettings(
                mode = LibrarySortMode.DATE_FINISHED,
                direction = direction,
            ),
        )

        @Test
        fun `books with no finish date sort after the dated ones in both directions, by date added`() = runTest(testDispatcher) {
            // ----- Arrange -----
            book(
                id = 1,
                status = BookStatus.Read,
            )

            book(
                id = 2,
                status = BookStatus.Read,
                lastReadDate = "2024-02-01",
            )

            book(
                id = 3,
                status = BookStatus.Read,
                createdAt = "2026-03-01T10:00:00Z",
                dateAdded = "2023-05-01",
            )

            book(
                id = 4,
                status = BookStatus.Read,
                dateAdded = "2026-01-01",
            )

            finishedRead(
                id = 1,
                bookId = 1,
                finishedAt = "2025-06-01",
            )

            dao.insertJournals(
                listOf(
                    ReadingJournalEntity(
                        userBookId = 30,
                        event = "user_book_read_finished",
                        actionAt = "2026-03-01T10:00:00Z",
                    ),
                ),
            )

            // ----- Act -----
            val descending = shelfIds(query = byReadingDate(direction = SortDirection.DESCENDING))
            val ascending = shelfIds(query = byReadingDate(direction = SortDirection.ASCENDING))

            // ----- Assert -----
            descending shouldContainExactly listOf(1, 2, 4, 3)
            ascending shouldContainExactly listOf(2, 1, 3, 4)
        }

        @Test
        fun `a book sorts by the later of its newest finished read and its last read date`() = runTest(testDispatcher) {
            // ----- Arrange -----
            book(
                id = 1,
                status = BookStatus.Read,
                lastReadDate = "2023-01-01",
            )

            book(
                id = 2,
                status = BookStatus.Read,
            )

            finishedRead(
                id = 1,
                bookId = 1,
                finishedAt = "2021-03-01",
            )

            finishedRead(
                id = 2,
                bookId = 2,
                finishedAt = "2022-06-01",
            )

            // ----- Act -----
            val ids = shelfIds(query = byReadingDate(direction = SortDirection.DESCENDING))

            // ----- Assert -----
            ids shouldContainExactly listOf(1, 2)
        }
    }

    @Nested
    inner class ObserveNewestBooksWithStatus {
        @Test
        fun `lists the newest created books of the status up to the limit, undated last`() = runTest(testDispatcher) {
            // ----- Arrange -----
            book(
                id = 1,
                status = BookStatus.WantToRead,
                createdAt = "2024-01-01T00:00:00Z",
            )

            book(
                id = 2,
                status = BookStatus.WantToRead,
                createdAt = "2024-03-01T00:00:00Z",
            )

            book(
                id = 3,
                status = BookStatus.WantToRead,
            )

            book(
                id = 4,
                status = BookStatus.WantToRead,
                createdAt = "2024-02-01T00:00:00Z",
            )

            book(
                id = 5,
                status = BookStatus.Read,
                createdAt = "2024-04-01T00:00:00Z",
            )

            // ----- Act -----
            val ids = dao.observeNewestBooksWithStatus(
                statusCode = UserBookStatus.WANT_TO_READ.code,
                limit = 3,
            ).first().map { it.book.id }

            // ----- Assert -----
            ids shouldBe listOf(2, 4, 1)
        }
    }
}

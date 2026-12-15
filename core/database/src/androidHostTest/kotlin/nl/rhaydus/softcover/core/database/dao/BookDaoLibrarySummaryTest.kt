package nl.rhaydus.softcover.core.database.dao

import android.content.Context
import androidx.room.Room
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.database.mapper.toEntity
import nl.rhaydus.softcover.core.database.model.BookEditionEntity
import nl.rhaydus.softcover.core.database.model.BookListEntity
import nl.rhaydus.softcover.core.database.model.BookSeriesMembershipEntity
import nl.rhaydus.softcover.core.database.model.BookTagCrossRef
import nl.rhaydus.softcover.core.database.model.ListBookEntity
import nl.rhaydus.softcover.core.database.model.ListEntryRow
import nl.rhaydus.softcover.core.database.model.ListPoolSummaryRow
import nl.rhaydus.softcover.core.database.model.ListSummaryRow
import nl.rhaydus.softcover.core.database.model.PoolSummaryRow
import nl.rhaydus.softcover.core.database.model.StatusCountRow
import nl.rhaydus.softcover.core.database.model.TagEntity
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookSeries
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.Tag
import nl.rhaydus.softcover.core.domain.model.TagCategory
import nl.rhaydus.softcover.core.domain.model.UserBook
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BookDaoLibrarySummaryTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: SoftcoverDatabase
    private lateinit var dao: BookDao

    private val fantasy = Tag(
        id = 1,
        name = "Fantasy",
        category = TagCategory.GENRE,
    )

    private val horror = Tag(
        id = 2,
        name = "horror",
        category = TagCategory.GENRE,
    )

    private val history = Tag(
        id = 3,
        name = "History",
        category = TagCategory.GENRE,
    )

    private val cozy = Tag(
        id = 4,
        name = "Cozy",
        category = TagCategory.MOOD,
    )

    private val tintin = BookSeries(
        id = 1,
        name = "Tintin",
        amountOfBooks = 24,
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

    private fun book(
        id: Int,
        status: BookStatus? = null,
        lastReadDate: String? = null,
    ) = Book(
        id = id,
        bookTitle = "Book $id",
        editions = emptyList(),
        defaultEdition = null,
        rating = 0.0,
        description = "",
        releaseYear = 2020,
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
                dateAdded = "2024-01-01",
                createdAt = null,
                privacySettingId = 1,
                reviewHasSpoilers = false,
                editionId = null,
                lastReadDate = lastReadDate,
                rating = null,
                referrerUserId = null,
                reviewedAt = null,
                updatedAt = null,
                journals = emptyList(),
                reads = emptyList(),
            )
        },
    )

    private suspend fun listBook(
        listBookId: Int,
        listId: Int,
        bookId: Int,
        editionId: Int = 0,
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

    private suspend fun edition(
        id: Int,
        bookId: Int,
    ) = dao.insertEditions(
        listOf(
            BookEditionEntity(
                id = id,
                canonicalId = null,
                bookId = bookId,
                publisher = null,
                title = null,
                url = null,
                localImagePath = null,
                isbn10 = null,
                isbn13 = null,
                pages = null,
                audioSeconds = null,
                releaseYear = 2020,
                releaseDate = null,
                format = "",
                readingFormatId = null,
            ),
        ),
    )

    private suspend fun tagBook(
        bookId: Int,
        vararg tags: Tag,
    ) = dao.insertBookTags(
        tags.map { tag ->
            BookTagCrossRef(
                bookId = bookId,
                tagId = tag.id,
            )
        },
    )

    // Tags and series are inserted once and linked directly: a second @Upsert of the same row through
    // cacheBook throws on the host-test SQLite driver.
    private suspend fun insertTags(vararg tags: Tag) = dao.insertTags(
        tags.map { tag ->
            TagEntity(
                id = tag.id,
                name = tag.name,
                category = tag.category.name,
            )
        },
    )

    @Nested
    inner class LibraryBookIds {
        @Test
        fun `among given ids, returns only the shelved or listed ones`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.cacheBook(
                book = book(
                    id = 1,
                    status = BookStatus.Read,
                ),
            )

            dao.cacheBook(
                book = book(
                    id = 2,
                    status = BookStatus.WantToRead,
                ),
            )

            dao.cacheBook(book = book(id = 3))
            dao.cacheBook(book = book(id = 4))

            listBook(
                listBookId = 100,
                listId = 10,
                bookId = 3,
            )

            listBook(
                listBookId = 101,
                listId = 11,
                bookId = 3,
            )

            // ----- Act -----
            val ids = dao.observeLibraryBookIdsAmong(bookIds = listOf(1, 3, 4, 99)).first()

            // ----- Assert -----
            ids shouldContainExactlyInAnyOrder listOf(1, 3)
        }
    }

    @Nested
    inner class LibraryStatusCounts {
        @Test
        fun `counts shelved books per status and list-only books under a null status`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.cacheBook(
                book = book(
                    id = 1,
                    status = BookStatus.Read,
                ),
            )

            dao.cacheBook(
                book = book(
                    id = 2,
                    status = BookStatus.Read,
                ),
            )

            dao.cacheBook(
                book = book(
                    id = 3,
                    status = BookStatus.WantToRead,
                ),
            )

            dao.cacheBook(book = book(id = 4))
            dao.cacheBook(book = book(id = 5))

            listBook(
                listBookId = 100,
                listId = 10,
                bookId = 3,
            )

            listBook(
                listBookId = 101,
                listId = 10,
                bookId = 4,
            )

            listBook(
                listBookId = 102,
                listId = 11,
                bookId = 4,
            )

            // ----- Act -----
            val counts = dao.observeLibraryStatusCounts().first()

            // ----- Assert -----
            counts shouldContainExactlyInAnyOrder listOf(
                StatusCountRow(
                    statusCode = BookStatus.Read.code,
                    bookCount = 2,
                ),
                StatusCountRow(
                    statusCode = BookStatus.WantToRead.code,
                    bookCount = 1,
                ),
                StatusCountRow(
                    statusCode = null,
                    bookCount = 1,
                ),
            )
        }
    }

    @Nested
    inner class ListSummaries {
        @Test
        fun `counts only list entries whose book and edition are cached`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.insertBookList(
                BookListEntity(
                    id = 10,
                    name = "Owned",
                    slug = "owned",
                    ranked = false,
                ),
            )

            dao.insertBookList(
                BookListEntity(
                    id = 11,
                    name = "Top picks",
                    slug = "top-picks",
                    ranked = true,
                ),
            )

            dao.cacheBook(book = book(id = 1))
            dao.cacheBook(book = book(id = 2))

            edition(
                id = 501,
                bookId = 1,
            )

            edition(
                id = 502,
                bookId = 2,
            )

            listBook(
                listBookId = 100,
                listId = 10,
                bookId = 1,
                editionId = 501,
            )

            listBook(
                listBookId = 101,
                listId = 10,
                bookId = 2,
                editionId = 502,
            )

            listBook(
                listBookId = 102,
                listId = 10,
                bookId = 99,
                editionId = 501,
            )

            listBook(
                listBookId = 103,
                listId = 10,
                bookId = 2,
                editionId = 999,
            )

            // ----- Act -----
            val summaries = dao.observeListSummaries().first()

            // ----- Assert -----
            summaries shouldContainExactlyInAnyOrder listOf(
                ListSummaryRow(
                    id = 10,
                    name = "Owned",
                    slug = "owned",
                    ranked = false,
                    bookCount = 2,
                ),
                ListSummaryRow(
                    id = 11,
                    name = "Top picks",
                    slug = "top-picks",
                    ranked = true,
                    bookCount = 0,
                ),
            )
        }
    }

    @Nested
    inner class ListEntriesForBooks {
        @Test
        fun `returns the asked books' entries whose book and edition are cached`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.cacheBook(book = book(id = 1))
            dao.cacheBook(book = book(id = 2))
            dao.cacheBook(book = book(id = 3))

            edition(
                id = 501,
                bookId = 1,
            )

            edition(
                id = 502,
                bookId = 2,
            )

            edition(
                id = 503,
                bookId = 3,
            )

            listBook(
                listBookId = 100,
                listId = 10,
                bookId = 1,
                editionId = 501,
            )

            listBook(
                listBookId = 101,
                listId = 11,
                bookId = 1,
                editionId = 501,
            )

            listBook(
                listBookId = 102,
                listId = 10,
                bookId = 2,
                editionId = 999,
            )

            listBook(
                listBookId = 103,
                listId = 10,
                bookId = 3,
                editionId = 503,
            )

            listBook(
                listBookId = 104,
                listId = 10,
                bookId = 99,
                editionId = 501,
            )

            // ----- Act -----
            val entries = dao.observeListEntriesForBooks(bookIds = setOf(1, 2, 99)).first()

            // ----- Assert -----
            entries shouldContainExactlyInAnyOrder listOf(
                ListEntryRow(
                    listId = 10,
                    bookId = 1,
                    editionId = 501,
                    addedAt = null,
                ),
                ListEntryRow(
                    listId = 11,
                    bookId = 1,
                    editionId = 501,
                    addedAt = null,
                ),
            )
        }

        @Test
        fun `merges entries across id chunks`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.cacheBook(book = book(id = 1))
            dao.cacheBook(book = book(id = 900))

            edition(
                id = 501,
                bookId = 1,
            )

            edition(
                id = 502,
                bookId = 900,
            )

            listBook(
                listBookId = 100,
                listId = 10,
                bookId = 1,
                editionId = 501,
            )

            listBook(
                listBookId = 101,
                listId = 10,
                bookId = 900,
                editionId = 502,
            )

            // ----- Act -----
            val entries = dao.observeListEntriesForBooks(bookIds = (1..900).toSet()).first()

            // ----- Assert -----
            entries.map { it.bookId } shouldContainExactlyInAnyOrder listOf(1, 900)
        }
    }

    @Nested
    inner class ListPool {
        private val unread = listOf(BookStatus.WantToRead.code, BookStatus.None.code)

        @Test
        fun `holds cached entries whose book has a matching status or no user book`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.cacheBook(book = book(id = 1))

            dao.cacheBook(
                book = book(
                    id = 2,
                    status = BookStatus.WantToRead,
                ),
            )

            dao.cacheBook(
                book = book(
                    id = 3,
                    status = BookStatus.Read,
                ),
            )

            dao.cacheBook(book = book(id = 4))

            (1..4).forEach {
                edition(
                    id = 500 + it,
                    bookId = it,
                )
            }

            listBook(
                listBookId = 100,
                listId = 10,
                bookId = 1,
                editionId = 501,
            )

            listBook(
                listBookId = 101,
                listId = 10,
                bookId = 2,
                editionId = 502,
            )

            listBook(
                listBookId = 102,
                listId = 10,
                bookId = 3,
                editionId = 503,
            )

            listBook(
                listBookId = 103,
                listId = 10,
                bookId = 4,
                editionId = 999,
            )

            listBook(
                listBookId = 104,
                listId = 11,
                bookId = 1,
                editionId = 501,
            )

            // ----- Act -----
            val summaries = dao.observeListPoolSummaries(
                statusCodes = unread,
                noStatusCode = BookStatus.None.code,
            ).first()

            val inPool = (1..4).filter {
                dao.isInListPool(
                    listId = 10,
                    bookId = it,
                    statusCodes = unread,
                    noStatusCode = BookStatus.None.code,
                )
            }

            val byOffset = (0..2).map {
                dao.getListPoolBookIdAt(
                    listId = 10,
                    statusCodes = unread,
                    noStatusCode = BookStatus.None.code,
                    offset = it,
                    excludedBookId = null,
                )
            }

            val excludingFirst = dao.getListPoolBookIdAt(
                listId = 10,
                statusCodes = unread,
                noStatusCode = BookStatus.None.code,
                offset = 0,
                excludedBookId = 1,
            )

            // ----- Assert -----
            summaries shouldContainExactlyInAnyOrder listOf(
                ListPoolSummaryRow(
                    listId = 10,
                    size = 2,
                    idSum = 3,
                ),
                ListPoolSummaryRow(
                    listId = 11,
                    size = 1,
                    idSum = 1,
                ),
            )

            inPool shouldContainExactly listOf(1, 2)
            byOffset shouldContainExactly listOf(1, 2, null)
            excludingFirst shouldBe 2
        }
    }

    @Nested
    inner class ListEntries {
        @Test
        fun `returns the list's cached entries with their added date`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.cacheBook(book = book(id = 1))

            dao.cacheBook(book = book(id = 2))

            edition(
                id = 501,
                bookId = 1,
            )

            listBook(
                listBookId = 100,
                listId = 10,
                bookId = 1,
                editionId = 501,
                addedAt = "2024-05-01",
            )

            listBook(
                listBookId = 101,
                listId = 10,
                bookId = 2,
                editionId = 999,
            )

            listBook(
                listBookId = 102,
                listId = 11,
                bookId = 1,
                editionId = 501,
            )

            // ----- Act -----
            val entries = dao.observeListEntries(listId = 10).first()

            // ----- Assert -----
            entries shouldBe listOf(
                ListEntryRow(
                    listId = 10,
                    bookId = 1,
                    editionId = 501,
                    addedAt = "2024-05-01",
                ),
            )
        }
    }

    @Nested
    inner class ListBookRow {
        @Test
        fun `returns the entry that comes first in the list's order`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.cacheBook(book = book(id = 1))

            edition(
                id = 501,
                bookId = 1,
            )

            edition(
                id = 502,
                bookId = 1,
            )

            listBook(
                listBookId = 100,
                listId = 10,
                bookId = 1,
                editionId = 501,
                position = null,
                addedAt = "2024-05-01",
            )

            listBook(
                listBookId = 101,
                listId = 10,
                bookId = 1,
                editionId = 502,
                position = 2,
            )

            // ----- Act -----
            val row = dao.observeListBook(
                listId = 10,
                bookId = 1,
            ).first()

            // ----- Assert -----
            row?.listBook?.listBookId shouldBe 101
        }

        @Test
        fun `skips an entry whose edition is not cached`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.cacheBook(book = book(id = 1))

            listBook(
                listBookId = 100,
                listId = 10,
                bookId = 1,
                editionId = 999,
            )

            // ----- Act -----
            val row = dao.observeListBook(
                listId = 10,
                bookId = 1,
            ).first()

            // ----- Assert -----
            row shouldBe null
        }

        @Test
        fun `reads the list's slug`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.insertBookList(
                BookListEntity(
                    id = 10,
                    name = "Owned",
                    slug = "owned",
                    ranked = false,
                ),
            )

            // ----- Act -----
            val stored = dao.observeListSlug(listId = 10).first()
            val missing = dao.observeListSlug(listId = 11).first()

            // ----- Assert -----
            stored shouldBe "owned"
            missing shouldBe null
        }
    }

    @Nested
    inner class BookIdsByStatuses {
        @Test
        fun `the status pool is counted, checked and picked by book id`() = runTest(testDispatcher) {
            // ----- Arrange -----
            listOf(3, 1).forEach {
                dao.cacheBook(
                    book = book(
                        id = it,
                        status = BookStatus.WantToRead,
                    ),
                )
            }

            dao.cacheBook(
                book = book(
                    id = 2,
                    status = BookStatus.Read,
                ),
            )

            val status = BookStatus.WantToRead.code

            // ----- Act -----
            val summary = dao.observeStatusPoolSummary(statusCode = status).first()

            val inPool = (1..3).filter {
                dao.hasBookWithStatus(
                    bookId = it,
                    statusCode = status,
                )
            }

            val byOffset = (0..2).map {
                dao.getStatusPoolBookIdAt(
                    statusCode = status,
                    offset = it,
                    excludedBookId = null,
                )
            }

            val excludingFirst = dao.getStatusPoolBookIdAt(
                statusCode = status,
                offset = 0,
                excludedBookId = 1,
            )

            // ----- Assert -----
            summary shouldBe PoolSummaryRow(
                size = 2,
                idSum = 4,
            )

            inPool shouldContainExactly listOf(1, 3)
            byOffset shouldContainExactly listOf(1, 3, null)
            excludingFirst shouldBe 3
        }

        @Test
        fun `among given ids, returns only those with a matching status`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.cacheBook(
                book = book(
                    id = 1,
                    status = BookStatus.Read,
                ),
            )

            dao.cacheBook(
                book = book(
                    id = 2,
                    status = BookStatus.Read,
                ),
            )

            dao.cacheBook(
                book = book(
                    id = 3,
                    status = BookStatus.WantToRead,
                ),
            )

            // ----- Act -----
            val ids = dao.observeBookIdsByStatusesAmong(
                bookIds = listOf(1, 3, 99),
                statusCodes = listOf(BookStatus.Read.code),
            ).first()

            // ----- Assert -----
            ids shouldContainExactly listOf(1)
        }
    }

    @Nested
    inner class TopTagNames {
        @Test
        fun `ranks genres by library book count, then by name ignoring case`() = runTest(testDispatcher) {
            // ----- Arrange -----
            insertTags(
                fantasy,
                horror,
                history,
                cozy,
            )

            dao.cacheBook(
                book = book(
                    id = 1,
                    status = BookStatus.Read,
                ),
            )

            dao.cacheBook(
                book = book(
                    id = 2,
                    status = BookStatus.Read,
                ),
            )

            dao.cacheBook(book = book(id = 3))
            dao.cacheBook(book = book(id = 4))

            tagBook(
                1,
                history,
                horror,
                cozy,
            )

            tagBook(
                2,
                fantasy,
                cozy,
            )

            tagBook(
                3,
                history,
                horror,
                cozy,
            )

            tagBook(
                4,
                fantasy,
            )

            listBook(
                listBookId = 100,
                listId = 10,
                bookId = 3,
            )

            // ----- Act -----
            val names = dao.observeTopTagNames(
                category = TagCategory.GENRE.name,
                limit = 5,
            ).first()

            // ----- Assert -----
            names shouldContainExactly listOf("History", "horror", "Fantasy")
        }

        @Test
        fun `stops at the limit`() = runTest(testDispatcher) {
            // ----- Arrange -----
            insertTags(
                fantasy,
                horror,
                history,
            )

            dao.cacheBook(
                book = book(
                    id = 1,
                    status = BookStatus.Read,
                ),
            )

            tagBook(
                1,
                fantasy,
                horror,
                history,
            )

            // ----- Act -----
            val names = dao.observeTopTagNames(
                category = TagCategory.GENRE.name,
                limit = 2,
            ).first()

            // ----- Assert -----
            names shouldContainExactly listOf("Fantasy", "History")
        }
    }

    @Nested
    inner class ShelvedBookIdInSeries {
        @Test
        fun `returns a shelved book of the series and null for a series with none shelved`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.insertBookSeries(listOf(tintin.toEntity()))

            dao.cacheBook(
                book = book(
                    id = 1,
                    status = BookStatus.Read,
                ),
            )

            dao.insertBookSeriesMemberships(
                listOf(
                    BookSeriesMembershipEntity(
                        bookId = 1,
                        seriesId = tintin.id,
                        positions = "2.0",
                    ),
                ),
            )

            // ----- Act -----
            val shelved = dao.getShelvedBookIdInSeries(seriesId = tintin.id)
            val unknown = dao.getShelvedBookIdInSeries(seriesId = 999)

            // ----- Assert -----
            shelved shouldBe 1
            unknown shouldBe null
        }
    }
}

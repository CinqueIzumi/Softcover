package nl.rhaydus.softcover.core.database.dao

import android.content.Context
import androidx.room.Room
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.database.mapper.toModel
import nl.rhaydus.softcover.core.database.mapper.toModelOrNull
import nl.rhaydus.softcover.core.domain.model.Author
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookEdition
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.JournalEventType
import nl.rhaydus.softcover.core.domain.model.ReadingFormat
import nl.rhaydus.softcover.core.domain.model.ReadingJournal
import nl.rhaydus.softcover.core.domain.model.ReviewDocument
import nl.rhaydus.softcover.core.domain.model.ReviewParagraph
import nl.rhaydus.softcover.core.domain.model.ReviewRun
import nl.rhaydus.softcover.core.domain.model.Tag
import nl.rhaydus.softcover.core.domain.model.TagCategory
import nl.rhaydus.softcover.core.domain.model.UserBook
import nl.rhaydus.softcover.core.domain.model.UserBookRead
import nl.rhaydus.softcover.core.domain.model.UserBookReview
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BookDaoStatsRowsTest {
    private val testDispatcher = StandardTestDispatcher()

    private lateinit var database: SoftcoverDatabase
    private lateinit var dao: BookDao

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

    private val readCodes = listOf(BookStatus.Read.code)

    private fun shelvedBook(
        id: Int,
        status: BookStatus = BookStatus.Read,
        pages: Int? = null,
        authors: List<Author> = emptyList(),
        nonPrimaryAuthorIds: Set<Int> = emptySet(),
        tags: List<Tag> = emptyList(),
        editions: List<BookEdition> = emptyList(),
        editionId: Int? = null,
        reads: List<UserBookRead> = emptyList(),
        review: ReviewDocument? = null,
        reviewedAt: String? = null,
        journals: List<ReadingJournal> = emptyList(),
    ) = listOnlyBook(
        id = id,
        pages = pages,
        editions = editions,
    ).copy(
        authors = authors,
        nonPrimaryAuthorIds = nonPrimaryAuthorIds,
        tags = tags,
        userBook = UserBook(
            id = id * 10,
            status = status,
            dateAdded = "2024-01-0$id",
            createdAt = null,
            privacySettingId = 1,
            reviewHasSpoilers = false,
            editionId = editionId,
            lastReadDate = null,
            rating = null,
            referrerUserId = null,
            reviewDocument = review,
            reviewedAt = reviewedAt,
            updatedAt = null,
            journals = journals,
            reads = reads,
        ),
    )

    private fun listOnlyBook(
        id: Int,
        pages: Int? = null,
        editions: List<BookEdition> = emptyList(),
    ) = Book(
        id = id,
        bookTitle = "Book $id",
        editions = editions,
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
        userBook = null,
        pages = pages,
    )

    private fun edition(
        id: Int,
        bookId: Int,
        pages: Int? = null,
        readingFormat: ReadingFormat? = null,
        language: String? = null,
        isLanguageFetched: Boolean = false,
    ) = BookEdition(
        id = id,
        canonicalId = null,
        bookId = bookId,
        publisher = null,
        title = null,
        url = null,
        localImagePath = null,
        isbn10 = null,
        isbn13 = null,
        pages = pages,
        audioSeconds = null,
        authors = emptyList(),
        releaseYear = 2020,
        format = "",
        owned = false,
        readingFormat = readingFormat,
        language = language,
        isLanguageFetched = isLanguageFetched,
    )

    private val stoppedEvent = JournalEventType.StatusDidNotFinish.eventName

    private fun read(id: Int) = UserBookRead(
        id = id,
        currentPage = null,
        currentSeconds = null,
        progress = 0f,
        startedAt = "2024-02-01",
        finishedAt = "2024-02-0$id",
        finishedAtPrecision = null,
        editionPages = null,
    )

    @Nested
    inner class ShelvedBookIds {
        @Test
        fun `lists only the books with a user book`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.cacheBook(book = shelvedBook(id = 1))
            dao.cacheBook(book = listOnlyBook(id = 2))
            dao.cacheBook(book = shelvedBook(id = 3))

            // ----- Act -----
            val ids = dao.observeShelvedBookIds().first()

            // ----- Assert -----
            ids shouldContainExactlyInAnyOrder listOf(1, 3)
        }
    }

    @Nested
    inner class ReadHistoryRows {
        @Test
        fun `carries each book in the given statuses with its added date and reads sorted by id`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.cacheBook(
                book = shelvedBook(
                    id = 1,
                    reads = listOf(
                        read(id = 2),
                        read(id = 1),
                    ),
                ),
            )

            dao.cacheBook(book = listOnlyBook(id = 2))

            dao.cacheBook(
                book = shelvedBook(
                    id = 3,
                    status = BookStatus.WantToRead,
                ),
            )

            // ----- Act -----
            val histories = dao
                .observeReadHistoryRows(
                    statusCodes = readCodes,
                    stoppedEvent = stoppedEvent,
                )
                .first()
                .map { it.toModel() }

            // ----- Assert -----
            histories.map { it.bookId to it.dateAdded } shouldBe listOf(1 to "2024-01-01")
            histories.single().reads.map { it.id } shouldBe listOf(1, 2)
        }

        @Test
        fun `pages come from the reader's edition and fall back to the book's pages`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.cacheBook(
                book = shelvedBook(
                    id = 1,
                    pages = 300,
                    editions = listOf(
                        edition(
                            id = 5,
                            bookId = 1,
                            pages = 200,
                        ),
                    ),
                    editionId = 5,
                ),
            )

            dao.cacheBook(
                book = shelvedBook(
                    id = 2,
                    pages = 300,
                    editions = listOf(
                        edition(
                            id = 6,
                            bookId = 2,
                            pages = null,
                        ),
                    ),
                    editionId = 6,
                ),
            )

            dao.cacheBook(
                book = shelvedBook(
                    id = 3,
                    pages = 300,
                ),
            )

            // ----- Act -----
            val pages = dao
                .observeReadHistoryRows(
                    statusCodes = readCodes,
                    stoppedEvent = stoppedEvent,
                )
                .first()
                .associate { it.bookId to it.pages }

            // ----- Assert -----
            pages shouldBe mapOf(
                1 to 200,
                2 to 300,
                3 to 300,
            )
        }

        @Test
        fun `stoppedAt is the newest stop journal and ignores other events`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.cacheBook(
                book = shelvedBook(
                    id = 1,
                    journals = listOf(
                        ReadingJournal(
                            actionAt = "2024-03-01T10:00:00",
                            event = stoppedEvent,
                        ),
                        ReadingJournal(
                            actionAt = "2024-05-01T10:00:00",
                            event = stoppedEvent,
                        ),
                        ReadingJournal(
                            actionAt = "2024-06-01T10:00:00",
                            event = JournalEventType.StatusFinished.eventName,
                        ),
                    ),
                ),
            )

            dao.cacheBook(book = shelvedBook(id = 2))

            // ----- Act -----
            val stoppedAt = dao
                .observeReadHistoryRows(
                    statusCodes = readCodes,
                    stoppedEvent = stoppedEvent,
                )
                .first()
                .associate { it.bookId to it.stoppedAt }

            // ----- Assert -----
            stoppedAt shouldBe mapOf(
                1 to "2024-05-01T10:00:00",
                2 to null,
            )
        }
    }

    @Nested
    inner class StatsBookRows {
        @Test
        fun `lists the books in the given statuses with the reader edition's format and language`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.cacheBook(
                book = shelvedBook(
                    id = 1,
                    editions = listOf(
                        edition(
                            id = 5,
                            bookId = 1,
                            readingFormat = ReadingFormat.Audio,
                            language = "Dutch",
                        ),
                    ),
                    editionId = 5,
                ),
            )

            dao.cacheBook(book = shelvedBook(id = 2))
            dao.cacheBook(book = listOnlyBook(id = 3))

            dao.cacheBook(
                book = shelvedBook(
                    id = 4,
                    status = BookStatus.WantToRead,
                ),
            )

            // ----- Act -----
            val rows = dao.observeStatsBookRows(statusCodes = readCodes).first().associateBy { it.bookId }

            // ----- Assert -----
            rows.keys shouldBe setOf(1, 2)
            rows.getValue(1).language shouldBe "Dutch"
            rows.getValue(1).readingFormatId shouldBe ReadingFormat.Audio.id
            rows.getValue(2).language shouldBe null
            rows.getValue(2).readingFormatId shouldBe null
        }
    }

    @Nested
    inner class ShelvedPrimaryAuthorRows {
        @Test
        fun `lists only the primary authors of books in the given statuses`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val primary = Author(
                id = 1,
                name = "Primary",
            )

            val translator = Author(
                id = 2,
                name = "Translator",
            )

            dao.cacheBook(
                book = shelvedBook(
                    id = 1,
                    authors = listOf(
                        primary,
                        translator,
                    ),
                    nonPrimaryAuthorIds = setOf(2),
                ),
            )

            dao.cacheBook(
                book = listOnlyBook(id = 2).copy(
                    authors = listOf(
                        Author(
                            id = 3,
                            name = "Unshelved",
                        ),
                    ),
                ),
            )

            dao.cacheBook(
                book = shelvedBook(
                    id = 4,
                    status = BookStatus.WantToRead,
                    authors = listOf(
                        Author(
                            id = 4,
                            name = "Wanted",
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val rows = dao.observeShelvedPrimaryAuthorRows(statusCodes = readCodes).first()

            // ----- Assert -----
            rows.map { it.bookId to it.author.name } shouldBe listOf(1 to "Primary")
        }
    }

    @Nested
    inner class ShelvedTagRows {
        @Test
        fun `lists only the tags in the requested category of books in the given statuses`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val genre = Tag(
                id = 1,
                name = "Fantasy",
                category = TagCategory.GENRE,
                count = 4,
            )

            val mood = Tag(
                id = 2,
                name = "Dark",
                category = TagCategory.MOOD,
            )

            dao.cacheBook(
                book = shelvedBook(
                    id = 1,
                    tags = listOf(
                        genre,
                        mood,
                    ),
                ),
            )

            dao.cacheBook(
                book = listOnlyBook(id = 2).copy(
                    tags = listOf(
                        Tag(
                            id = 3,
                            name = "Horror",
                            category = TagCategory.GENRE,
                        ),
                    ),
                ),
            )

            dao.cacheBook(
                book = shelvedBook(
                    id = 4,
                    status = BookStatus.WantToRead,
                    tags = listOf(
                        Tag(
                            id = 4,
                            name = "Romance",
                            category = TagCategory.GENRE,
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val rows = dao
                .observeShelvedTagRows(
                    statusCodes = readCodes,
                    category = TagCategory.GENRE.name,
                )
                .first()

            // ----- Assert -----
            rows.map {
                Triple(
                    it.bookId,
                    it.name,
                    it.count,
                )
            } shouldBe listOf(
                Triple(
                    1,
                    "Fantasy",
                    4,
                ),
            )
        }
    }

    @Nested
    inner class ReaderEditionIds {
        @Test
        fun `lists the reader's unfetched-language editions of the books in the given statuses`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.cacheBook(
                book = shelvedBook(
                    id = 1,
                    editions = listOf(
                        edition(
                            id = 5,
                            bookId = 1,
                        ),
                    ),
                    editionId = 5,
                ),
            )

            dao.cacheBook(
                book = shelvedBook(
                    id = 2,
                    status = BookStatus.WantToRead,
                    editions = listOf(
                        edition(
                            id = 6,
                            bookId = 2,
                        ),
                    ),
                    editionId = 6,
                ),
            )

            dao.cacheBook(book = shelvedBook(id = 3))

            dao.cacheBook(
                book = shelvedBook(
                    id = 4,
                    editions = listOf(
                        edition(
                            id = 7,
                            bookId = 4,
                            language = "English",
                            isLanguageFetched = true,
                        ),
                    ),
                    editionId = 7,
                ),
            )

            // ----- Act -----
            val ids = dao.getUnfetchedReaderEditionIds(statusCodes = listOf(BookStatus.Read.code))

            // ----- Assert -----
            ids shouldBe listOf(5)
        }
    }

    @Nested
    inner class UserBookReviewRows {
        @Test
        fun `lists only the user books with a review`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val review = ReviewDocument(paragraphs = listOf(ReviewParagraph(runs = listOf(ReviewRun("A fine read")))))

            dao.cacheBook(
                book = shelvedBook(
                    id = 1,
                    review = review,
                    reviewedAt = "2024-06-10",
                ),
            )

            dao.cacheBook(book = shelvedBook(id = 2))

            // ----- Act -----
            val reviews = dao.observeUserBookReviewRows().first().mapNotNull { it.toModelOrNull() }

            // ----- Assert -----
            reviews shouldBe listOf(
                UserBookReview(
                    bookId = 1,
                    review = review,
                    reviewedAt = "2024-06-10",
                ),
            )
        }
    }
}

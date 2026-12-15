package nl.rhaydus.softcover.core.database.dao

import android.content.Context
import androidx.paging.PagingSource
import androidx.room.Room
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.database.fullScans
import nl.rhaydus.softcover.core.database.model.InProgressSummaryRow
import nl.rhaydus.softcover.core.database.model.ReadingJournalEntity
import nl.rhaydus.softcover.core.database.model.ShelfSpotRow
import nl.rhaydus.softcover.core.database.model.UserBookReadEntity
import nl.rhaydus.softcover.core.database.queryPlan
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.UserBook
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BookDaoInProgressTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: SoftcoverDatabase
    private lateinit var dao: BookDao

    private val reading = BookStatus.Reading.code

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
        status: BookStatus,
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
        userBook = UserBook(
            id = id * 10,
            status = status,
            dateAdded = "2024-01-01",
            createdAt = null,
            privacySettingId = 1,
            reviewHasSpoilers = false,
            editionId = null,
            lastReadDate = null,
            rating = null,
            referrerUserId = null,
            reviewedAt = null,
            updatedAt = null,
            journals = emptyList(),
            reads = emptyList(),
        ),
    )

    private suspend fun shelve(
        id: Int,
        status: BookStatus = BookStatus.Reading,
    ) = dao.cacheBook(
        book = book(
            id = id,
            status = status,
        ),
    )

    private suspend fun journal(
        bookId: Int,
        event: String,
        actionAt: String,
    ) = dao.insertJournals(
        listOf(
            ReadingJournalEntity(
                userBookId = bookId * 10,
                event = event,
                actionAt = actionAt,
            ),
        ),
    )

    private suspend fun read(
        id: Int,
        bookId: Int,
        progress: Float?,
        finishedAt: String? = null,
    ) = dao.insertUserBookRead(
        UserBookReadEntity(
            id = id,
            userBookId = bookId * 10,
            currentPage = null,
            currentSeconds = null,
            progress = progress,
            startedAt = null,
            finishedAt = finishedAt,
            finishedAtPrecision = null,
            editionPages = null,
        ),
    )

    /**
     * Shelves books 1–4 as currently reading, ordered 2, 1, 4, 3 (book 3's only event is not a progress
     * event, so it ties with the journal-less book 4 and both fall back to the newer user book), and book 5
     * as paused.
     */
    private suspend fun seedShelf() {
        (1..4).forEach { shelve(id = it) }

        shelve(
            id = 5,
            status = BookStatus.Paused,
        )

        journal(
            bookId = 1,
            event = "progress_updated",
            actionAt = "2024-03-01",
        )

        journal(
            bookId = 2,
            event = "user_book_read_started",
            actionAt = "2024-05-01",
        )

        journal(
            bookId = 3,
            event = "rated",
            actionAt = "2024-09-01",
        )

        journal(
            bookId = 5,
            event = "progress_updated",
            actionAt = "2024-12-01",
        )
    }

    private suspend fun <T : Any> PagingSource<Int, T>.loadAll(): List<T> = load(
        PagingSource.LoadParams.Refresh(
            key = null,
            loadSize = 100,
            placeholdersEnabled = false,
        ),
    ).shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, T>>().data

    @Nested
    inner class InProgressPagingSource {
        @Test
        fun `pages the status's books by their latest progress or read start, newest first`() = runTest(testDispatcher) {
            // ----- Arrange -----
            seedShelf()

            // ----- Act -----
            val ids = dao.inProgressPagingSource(
                statusCode = reading,
                skip = 0,
            ).loadAll().map { it.book.book.id }

            // ----- Assert -----
            ids.shouldContainExactly(
                2,
                1,
                4,
                3,
            )
        }

        @Test
        fun `leaves out the books the shelf already shows above it`() = runTest(testDispatcher) {
            // ----- Arrange -----
            seedShelf()

            // ----- Act -----
            val ids = dao.inProgressPagingSource(
                statusCode = reading,
                skip = 1,
            ).loadAll().map { it.book.book.id }

            // ----- Assert -----
            ids.shouldContainExactly(
                1,
                4,
                3,
            )
        }
    }

    @Nested
    inner class ObserveInProgressBooks {
        @Test
        fun `lists the first books of the shelf up to the limit`() = runTest(testDispatcher) {
            // ----- Arrange -----
            seedShelf()

            // ----- Act -----
            val ids = dao.observeInProgressBooks(
                statusCode = reading,
                limit = 2,
            ).first().map { it.book.book.id }

            // ----- Assert -----
            ids.shouldContainExactly(
                2,
                1,
            )
        }
    }

    @Nested
    inner class ObserveInProgressSummary {
        @Test
        fun `averages each book's current read, counting only books with a read`() = runTest(testDispatcher) {
            // ----- Arrange -----
            (1..4).forEach { shelve(id = it) }

            read(
                id = 1,
                bookId = 1,
                progress = 40f,
            )

            read(
                id = 2,
                bookId = 2,
                progress = 100f,
                finishedAt = "2023-01-01",
            )

            read(
                id = 3,
                bookId = 2,
                progress = 20f,
            )

            read(
                id = 4,
                bookId = 3,
                progress = null,
            )

            // ----- Act -----
            val summary = dao.observeInProgressSummary(statusCode = reading).first()

            // ----- Assert -----
            summary shouldBe InProgressSummaryRow(
                bookCount = 4,
                averageProgress = 20f,
            )
        }

        @Test
        fun `a shelf with none of the status's books counts nothing and has no average`() = runTest(testDispatcher) {
            // ----- Arrange -----
            shelve(
                id = 5,
                status = BookStatus.Paused,
            )

            read(
                id = 1,
                bookId = 5,
                progress = 60f,
            )

            // ----- Act -----
            val summary = dao.observeInProgressSummary(statusCode = reading).first()

            // ----- Assert -----
            summary shouldBe InProgressSummaryRow(
                bookCount = 0,
                averageProgress = null,
            )
        }
    }

    @Nested
    inner class ObserveInProgressSpot {
        @Test
        fun `without a preferred book, points at the first book of the shelf`() = runTest(testDispatcher) {
            // ----- Arrange -----
            seedShelf()

            // ----- Act -----
            val spot = dao.observeInProgressSpot(
                statusCode = reading,
                preferredBookId = null,
            ).first()

            // ----- Assert -----
            spot shouldBe ShelfSpotRow(
                bookId = 2,
                position = 0,
                total = 4,
            )
        }

        @Test
        fun `points at the preferred book and its position on the shelf`() = runTest(testDispatcher) {
            // ----- Arrange -----
            seedShelf()

            // ----- Act -----
            val spot = dao.observeInProgressSpot(
                statusCode = reading,
                preferredBookId = 4,
            ).first()

            // ----- Assert -----
            spot shouldBe ShelfSpotRow(
                bookId = 4,
                position = 2,
                total = 4,
            )
        }

        @Test
        fun `falls back to the first book when the preferred book is not on the shelf`() = runTest(testDispatcher) {
            // ----- Arrange -----
            seedShelf()

            // ----- Act -----
            val spot = dao.observeInProgressSpot(
                statusCode = reading,
                preferredBookId = 5,
            ).first()

            // ----- Assert -----
            spot shouldBe ShelfSpotRow(
                bookId = 2,
                position = 0,
                total = 4,
            )
        }

        @Test
        fun `a shelf with none of the status's books has no spot`() = runTest(testDispatcher) {
            // ----- Arrange -----
            shelve(
                id = 5,
                status = BookStatus.Paused,
            )

            // ----- Act -----
            val spot = dao.observeInProgressSpot(
                statusCode = reading,
                preferredBookId = null,
            ).first()

            // ----- Assert -----
            spot shouldBe null
        }
    }

    @Nested
    inner class GetInProgressBookIdAt {
        @Test
        fun `returns the book at each position of the shelf`() = runTest(testDispatcher) {
            // ----- Arrange -----
            seedShelf()

            // ----- Act -----
            val ids = (0..3).map {
                dao.getInProgressBookIdAt(
                    statusCode = reading,
                    position = it,
                )
            }

            // ----- Assert -----
            ids.shouldContainExactly(
                2,
                1,
                4,
                3,
            )
        }

        @Test
        fun `returns null past the end of the shelf`() = runTest(testDispatcher) {
            // ----- Arrange -----
            seedShelf()

            // ----- Act -----
            val id = dao.getInProgressBookIdAt(
                statusCode = reading,
                position = 4,
            )

            // ----- Assert -----
            id shouldBe null
        }
    }

    @Nested
    inner class QueryPlans {
        @Test
        fun `reads the shelf's books without a full table scan`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val sql = """
                SELECT b.*
                FROM (
                    SELECT
                        ub.id AS userBookId,
                        ub.bookId AS bookId,
                        COALESCE(
                            (SELECT MAX(rj.actionAt) FROM reading_journals rj
                                WHERE rj.userBookId = ub.id
                                    AND rj.event IN ('progress_updated', 'user_book_read_started')),
                            ''
                        ) AS sortKey
                    FROM user_books ub
                    WHERE ub.statusCode = :statusCode
                ) s
                INNER JOIN books b ON b.id = s.bookId
                ORDER BY s.sortKey DESC, s.userBookId DESC
            """

            // ----- Act -----
            val scans = database.queryPlan(sql = sql).fullScans()

            // ----- Assert -----
            scans.shouldBeEmpty()
        }

        @Test
        fun `summarises the shelf without a full table scan`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val sql = """
                SELECT
                    COUNT(*) AS bookCount,
                    AVG(
                        (SELECT COALESCE(r.progress, 0) FROM user_book_reads r
                            WHERE r.userBookId = ub.id
                            ORDER BY (r.finishedAt IS NULL) DESC, (r.id < 0) DESC, r.id DESC
                            LIMIT 1)
                    ) AS averageProgress
                FROM user_books ub
                WHERE ub.statusCode = :statusCode
            """

            // ----- Act -----
            val scans = database.queryPlan(sql = sql).fullScans()

            // ----- Assert -----
            scans.shouldBeEmpty()
        }
    }
}

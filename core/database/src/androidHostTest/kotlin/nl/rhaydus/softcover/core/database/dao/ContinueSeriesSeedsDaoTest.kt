package nl.rhaydus.softcover.core.database.dao

import android.content.Context
import androidx.room.Room
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.database.fullScans
import nl.rhaydus.softcover.core.database.model.BookSeriesEntity
import nl.rhaydus.softcover.core.database.model.BookSeriesMembershipEntity
import nl.rhaydus.softcover.core.database.model.ContinueSeriesSeedRow
import nl.rhaydus.softcover.core.database.model.DismissedContinueSeriesBookEntity
import nl.rhaydus.softcover.core.database.model.DismissedContinueSeriesEntity
import nl.rhaydus.softcover.core.database.queryPlan
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

private const val READING = 2
private const val READ = 3
private const val PAUSED = 4
private const val DID_NOT_FINISH = 5
private const val WANT_TO_READ = 1

class ContinueSeriesSeedsDaoTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: SoftcoverDatabase
    private lateinit var bookDao: BookDao
    private lateinit var dao: DismissedContinueSeriesDao

    @BeforeEach
    fun setUp() {
        val context: Context = mockk(relaxed = true)

        database = SoftcoverDatabase.build(
            builder = Room.inMemoryDatabaseBuilder(context = context),
            queryContext = testDispatcher,
        )

        bookDao = database.bookDao()
        dao = database.dismissedContinueSeriesDao()
    }

    @AfterEach
    fun tearDown() {
        database.close()
    }

    private suspend fun series(
        id: Int,
        amountOfBooks: Int = 10,
    ) {
        bookDao.insertBookSeries(
            listOf(
                BookSeriesEntity(
                    id = id,
                    name = "Series $id",
                    amountOfBooks = amountOfBooks,
                ),
            ),
        )
    }

    private suspend fun shelvedInSeries(
        bookId: Int,
        seriesId: Int,
        positions: String,
        statusCode: Int = READ,
        lastReadDate: String? = null,
    ) {
        bookDao.insertShelvedBook(
            id = bookId,
            statusCode = statusCode,
            lastReadDate = lastReadDate,
        )

        bookDao.insertBookSeriesMemberships(
            listOf(
                BookSeriesMembershipEntity(
                    bookId = bookId,
                    seriesId = seriesId,
                    positions = positions,
                ),
            ),
        )
    }

    private suspend fun seeds(limit: Int = 20): List<ContinueSeriesSeedRow> = dao.observeContinueSeriesSeeds(
        progressedStatusCodes = listOf(READING, PAUSED, READ),
        didNotFinishStatusCode = DID_NOT_FINISH,
        limit = limit,
    ).first()

    @Nested
    inner class ContinueSeriesSeeds {
        @Test
        fun `seeds each series after the last position of its furthest progressed book`() = runTest(testDispatcher) {
            // ----- Arrange -----
            series(id = 1)

            shelvedInSeries(
                bookId = 1,
                seriesId = 1,
                positions = "1.0",
            )

            shelvedInSeries(
                bookId = 2,
                seriesId = 1,
                positions = "2.0,3.0",
                statusCode = PAUSED,
            )

            shelvedInSeries(
                bookId = 3,
                seriesId = 1,
                positions = "7.0",
                statusCode = WANT_TO_READ,
            )

            // ----- Act -----
            val result = seeds()

            // ----- Assert -----
            result shouldBe listOf(
                ContinueSeriesSeedRow(
                    seriesId = 1,
                    afterPosition = 3.0,
                ),
            )
        }

        @Test
        fun `moves the cursor past the highest dismissed book of the series`() = runTest(testDispatcher) {
            // ----- Arrange -----
            series(id = 1)

            shelvedInSeries(
                bookId = 1,
                seriesId = 1,
                positions = "2.0",
            )

            dao.dismissBook(
                DismissedContinueSeriesBookEntity(
                    bookId = 50,
                    seriesId = 1,
                    seriesPosition = 4.0,
                ),
            )

            // ----- Act -----
            val result = seeds()

            // ----- Assert -----
            result shouldBe listOf(
                ContinueSeriesSeedRow(
                    seriesId = 1,
                    afterPosition = 4.0,
                ),
            )
        }

        @Test
        fun `leaves out dismissed, abandoned and finished series`() = runTest(testDispatcher) {
            // ----- Arrange -----
            series(id = 1)
            series(id = 2)

            series(
                id = 3,
                amountOfBooks = 3,
            )

            series(id = 4)

            shelvedInSeries(
                bookId = 1,
                seriesId = 1,
                positions = "1.0",
            )

            shelvedInSeries(
                bookId = 2,
                seriesId = 2,
                positions = "1.0",
            )

            shelvedInSeries(
                bookId = 3,
                seriesId = 2,
                positions = "2.0",
                statusCode = DID_NOT_FINISH,
            )

            shelvedInSeries(
                bookId = 4,
                seriesId = 3,
                positions = "3.0",
            )

            shelvedInSeries(
                bookId = 5,
                seriesId = 4,
                positions = "1.0",
            )

            dao.dismissSeries(DismissedContinueSeriesEntity(seriesId = 1))

            // ----- Act -----
            val result = seeds()

            // ----- Assert -----
            result.map { it.seriesId } shouldContainExactly listOf(4)
        }

        @Test
        fun `orders series by their latest read and keeps the limit`() = runTest(testDispatcher) {
            // ----- Arrange -----
            series(id = 1)
            series(id = 2)
            series(id = 3)

            shelvedInSeries(
                bookId = 1,
                seriesId = 1,
                positions = "1.0",
                lastReadDate = "2024-01-01",
            )

            shelvedInSeries(
                bookId = 2,
                seriesId = 2,
                positions = "1.0",
                lastReadDate = "2024-06-01",
            )

            shelvedInSeries(
                bookId = 3,
                seriesId = 2,
                positions = "2.0",
                lastReadDate = "2023-01-01",
            )

            shelvedInSeries(
                bookId = 4,
                seriesId = 3,
                positions = "1.0",
                statusCode = READING,
            )

            // ----- Act -----
            val result = seeds(limit = 2)

            // ----- Assert -----
            result.map { it.seriesId } shouldContainExactly listOf(2, 1)
        }
    }

    @Nested
    inner class SeedEdges {
        @Test
        fun `a book in two series seeds each series from its own position`() = runTest(testDispatcher) {
            // ----- Arrange -----
            series(id = 1)
            series(id = 2)

            shelvedInSeries(
                bookId = 1,
                seriesId = 1,
                positions = "2.0",
                lastReadDate = "2024-02-01",
            )

            bookDao.insertBookSeriesMemberships(
                listOf(
                    BookSeriesMembershipEntity(
                        bookId = 1,
                        seriesId = 2,
                        positions = "5.0",
                    ),
                ),
            )

            // ----- Act -----
            val result = seeds()

            // ----- Assert -----
            result shouldContainExactly listOf(
                ContinueSeriesSeedRow(
                    seriesId = 1,
                    afterPosition = 2.0,
                ),
                ContinueSeriesSeedRow(
                    seriesId = 2,
                    afterPosition = 5.0,
                ),
            )
        }

        @Test
        fun `a series with no read date sorts after series with one`() = runTest(testDispatcher) {
            // ----- Arrange -----
            series(id = 1)
            series(id = 2)

            shelvedInSeries(
                bookId = 1,
                seriesId = 1,
                positions = "1.0",
                statusCode = READING,
            )

            shelvedInSeries(
                bookId = 2,
                seriesId = 2,
                positions = "1.0",
                lastReadDate = "2020-01-01",
            )

            // ----- Act -----
            val result = seeds()

            // ----- Assert -----
            result.map { it.seriesId } shouldContainExactly listOf(2, 1)
        }

        @Test
        fun `memberships without a position do not seed`() = runTest(testDispatcher) {
            // ----- Arrange -----
            series(id = 1)

            shelvedInSeries(
                bookId = 1,
                seriesId = 1,
                positions = "",
            )

            // ----- Act -----
            val result = seeds()

            // ----- Assert -----
            result shouldBe emptyList()
        }

        @Test
        fun `a dismissal under another series or without a series leaves the cursor alone`() = runTest(testDispatcher) {
            // ----- Arrange -----
            series(id = 1)

            shelvedInSeries(
                bookId = 1,
                seriesId = 1,
                positions = "2.0",
            )

            dao.dismissBook(
                DismissedContinueSeriesBookEntity(
                    bookId = 50,
                    seriesId = 9,
                    seriesPosition = 6.0,
                ),
            )

            dao.dismissBook(DismissedContinueSeriesBookEntity(bookId = 51))

            // ----- Act -----
            val result = seeds()

            // ----- Assert -----
            result shouldBe listOf(
                ContinueSeriesSeedRow(
                    seriesId = 1,
                    afterPosition = 2.0,
                ),
            )
        }

        @Test
        fun `a dismissal at the end of the series drops the series`() = runTest(testDispatcher) {
            // ----- Arrange -----
            series(
                id = 1,
                amountOfBooks = 5,
            )

            shelvedInSeries(
                bookId = 1,
                seriesId = 1,
                positions = "2.0",
            )

            dao.dismissBook(
                DismissedContinueSeriesBookEntity(
                    bookId = 50,
                    seriesId = 1,
                    seriesPosition = 5.0,
                ),
            )

            // ----- Act -----
            val result = seeds()

            // ----- Assert -----
            result shouldBe emptyList()
        }
    }

    @Nested
    inner class QueryPlan {
        @Test
        fun `reaches the progressed books and their series by index`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val sql = """
                SELECT s.id, MAX(ub.lastReadDate),
                    (SELECT MAX(d.seriesPosition) FROM dismissed_continue_series_books d WHERE d.seriesId = s.id)
                FROM user_books ub
                INNER JOIN book_series_membership m ON m.bookId = ub.bookId
                INNER JOIN book_series s ON s.id = m.seriesId
                WHERE ub.statusCode IN (2, 3, 4)
                  AND m.positions != ''
                  AND s.id NOT IN (SELECT seriesId FROM dismissed_continue_series)
                  AND NOT EXISTS (
                      SELECT 1 FROM user_books dnf
                      INNER JOIN book_series_membership dm ON dm.bookId = dnf.bookId
                      WHERE dm.seriesId = s.id AND dnf.statusCode = 5
                  )
                GROUP BY s.id
            """

            // ----- Act -----
            val scans = database.queryPlan(sql = sql).fullScans()

            // ----- Assert -----
            scans.shouldBeEmpty()
        }
    }

    @Nested
    inner class DismissedBookIdsAmong {
        @Test
        fun `returns only the asked books that are dismissed`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.dismissBook(DismissedContinueSeriesBookEntity(bookId = 1))
            dao.dismissBook(DismissedContinueSeriesBookEntity(bookId = 2))

            // ----- Act -----
            val result = dao.observeDismissedBookIdsAmong(bookIds = listOf(1, 3)).first()

            // ----- Assert -----
            result shouldContainExactly listOf(1)
        }
    }

    @Nested
    inner class MissingMetadata {
        @Test
        fun `returns only rows missing metadata, up to the limit`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.dismissBook(DismissedContinueSeriesBookEntity(bookId = 1))

            dao.dismissBook(
                DismissedContinueSeriesBookEntity(
                    bookId = 2,
                    bookTitle = "Done",
                    seriesPosition = 2.0,
                ),
            )

            dao.dismissBook(
                DismissedContinueSeriesBookEntity(
                    bookId = 3,
                    bookTitle = "No position",
                ),
            )

            dao.dismissSeries(DismissedContinueSeriesEntity(seriesId = 1))

            dao.dismissSeries(
                DismissedContinueSeriesEntity(
                    seriesId = 2,
                    seriesName = "Done",
                    authorText = "A",
                    bookCount = 3,
                ),
            )

            dao.dismissSeries(
                DismissedContinueSeriesEntity(
                    seriesId = 3,
                    seriesName = "Named only",
                ),
            )

            // ----- Act -----
            val books = dao.getBooksMissingMetadata(limit = 1)
            val allBooks = dao.getBooksMissingMetadata(limit = 10)
            val series = dao.getSeriesMissingMetadata(limit = 10)

            // ----- Assert -----
            books.size shouldBe 1
            allBooks.map { it.bookId }.sorted() shouldContainExactly listOf(1, 3)
            series.map { it.seriesId }.sorted() shouldContainExactly listOf(1, 3)
        }
    }
}

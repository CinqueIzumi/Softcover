package nl.rhaydus.softcover.core.database.dao

import android.content.Context
import androidx.paging.PagingSource
import androidx.room.Room
import app.cash.turbine.test
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.mockk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.database.model.DismissedContinueSeriesBookEntity
import nl.rhaydus.softcover.core.database.model.DismissedContinueSeriesEntity
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class DismissedContinueSeriesDaoTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: SoftcoverDatabase
    private lateinit var dao: DismissedContinueSeriesDao

    @BeforeEach
    fun setUp() {
        val context: Context = mockk(relaxed = true)

        database = SoftcoverDatabase.build(
            builder = Room.inMemoryDatabaseBuilder(context = context),
            queryContext = testDispatcher,
        )

        dao = database.dismissedContinueSeriesDao()
    }

    @AfterEach
    fun tearDown() {
        database.close()
    }

    private suspend fun <T : Any> PagingSource<Int, T>.loadAll(): List<T> = load(
        PagingSource.LoadParams.Refresh(
            key = null,
            loadSize = 100,
            placeholdersEnabled = false,
        ),
    ).shouldBeInstanceOf<PagingSource.LoadResult.Page<Int, T>>().data

    @Nested
    inner class DismissBookAndObserve {
        @Test
        fun `dismissBook persists metadata and the books paging source returns it`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val entity = DismissedContinueSeriesBookEntity(
                bookId = 1,
                bookTitle = "Dune",
                coverUrl = "https://example.com/dune.jpg",
                authorText = "Frank Herbert",
                seriesName = "Dune Saga",
                seriesId = 5,
                seriesPosition = 2.0,
            )

            // ----- Act -----
            dao.dismissBook(entity)

            // ----- Assert -----
            dao.dismissedBooksPagingSource().loadAll() shouldBe listOf(entity)
        }

        @Test
        fun `undoBookDismissal removes the row`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.dismissBook(DismissedContinueSeriesBookEntity(bookId = 4))

            // ----- Act -----
            dao.undoBookDismissal(bookId = 4)

            // ----- Assert -----
            dao.dismissedBooksPagingSource().loadAll() shouldBe emptyList()
        }
    }

    @Nested
    inner class DismissSeriesAndObserve {
        @Test
        fun `dismissSeries persists metadata and the series paging source returns it`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val entity = DismissedContinueSeriesEntity(
                seriesId = 10,
                seriesName = "Foundation",
                coverUrl = "https://example.com/foundation.jpg",
                authorText = "Isaac Asimov",
                bookCount = 7,
            )

            // ----- Act -----
            dao.dismissSeries(entity)

            // ----- Assert -----
            dao.dismissedSeriesPagingSource().loadAll() shouldBe listOf(entity)
        }

        @Test
        fun `observeDismissedSeriesIdsAmong returns only the asked series that are dismissed`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.dismissSeries(
                DismissedContinueSeriesEntity(
                    seriesId = 20,
                    seriesName = "Culture Series",
                ),
            )

            dao.dismissSeries(DismissedContinueSeriesEntity(seriesId = 21))

            // ----- Act & Assert -----
            dao.observeDismissedSeriesIdsAmong(seriesIds = listOf(20, 30)).test {
                awaitItem() shouldBe listOf(20)
            }
        }

        @Test
        fun `undoSeriesDismissal removes the row`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.dismissSeries(DismissedContinueSeriesEntity(seriesId = 40))

            // ----- Act -----
            dao.undoSeriesDismissal(seriesId = 40)

            // ----- Assert -----
            dao.dismissedSeriesPagingSource().loadAll() shouldBe emptyList()
        }
    }

    @Nested
    inner class Counts {
        @Test
        fun `counts dismissed books and dismissed series separately`() = runTest(testDispatcher) {
            // ----- Arrange -----
            listOf(1, 2, 3).forEach { bookId ->
                dao.dismissBook(DismissedContinueSeriesBookEntity(bookId = bookId))
            }

            dao.dismissSeries(DismissedContinueSeriesEntity(seriesId = 10))

            // ----- Act & Assert -----
            dao.observeDismissedBooksCount().test {
                awaitItem() shouldBe 3
            }

            dao.observeDismissedSeriesCount().test {
                awaitItem() shouldBe 1
            }
        }

        @Test
        fun `drop when a dismissal is undone`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.dismissBook(DismissedContinueSeriesBookEntity(bookId = 1))
            dao.dismissSeries(DismissedContinueSeriesEntity(seriesId = 10))

            // ----- Act -----
            dao.undoBookDismissal(bookId = 1)
            dao.undoSeriesDismissal(seriesId = 10)

            // ----- Assert -----
            dao.observeDismissedBooksCount().test {
                awaitItem() shouldBe 0
            }

            dao.observeDismissedSeriesCount().test {
                awaitItem() shouldBe 0
            }
        }
    }

    @Nested
    inner class PagingSources {
        @Test
        fun `page dismissed books and series in id order`() = runTest(testDispatcher) {
            // ----- Arrange -----
            listOf(9, 2, 5).forEach { id ->
                dao.dismissBook(DismissedContinueSeriesBookEntity(bookId = id))
                dao.dismissSeries(DismissedContinueSeriesEntity(seriesId = id))
            }

            // ----- Act -----
            val books = dao.dismissedBooksPagingSource().loadAll()
            val series = dao.dismissedSeriesPagingSource().loadAll()

            // ----- Assert -----
            books.map { it.bookId } shouldBe listOf(2, 5, 9)
            series.map { it.seriesId } shouldBe listOf(2, 5, 9)
        }
    }
}

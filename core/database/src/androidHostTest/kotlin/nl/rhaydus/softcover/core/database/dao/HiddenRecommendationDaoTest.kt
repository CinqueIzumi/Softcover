package nl.rhaydus.softcover.core.database.dao

import android.content.Context
import androidx.paging.PagingSource
import androidx.room.Room
import app.cash.turbine.test
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.mockk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.database.model.HiddenRecommendationEntity
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class HiddenRecommendationDaoTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: SoftcoverDatabase
    private lateinit var dao: HiddenRecommendationDao

    @BeforeEach
    fun setUp() {
        val context: Context = mockk(relaxed = true)

        database = SoftcoverDatabase.build(
            builder = Room.inMemoryDatabaseBuilder(context = context),
            queryContext = testDispatcher,
        )

        dao = database.hiddenRecommendationDao()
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
    inner class Hide {
        @Test
        fun `a hidden book is paged back with its metadata`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val entity = HiddenRecommendationEntity(
                bookId = 7,
                bookTitle = "Dune",
                coverUrl = "https://example.com/dune.jpg",
                authorText = "Frank Herbert",
            )

            // ----- Act -----
            dao.hide(entity)

            // ----- Assert -----
            dao.hiddenRecommendationsPagingSource().loadAll() shouldBe listOf(entity)
        }
    }

    @Nested
    inner class Restore {
        @Test
        fun `restore removes only the requested book`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.hide(HiddenRecommendationEntity(bookId = 1))
            dao.hide(HiddenRecommendationEntity(bookId = 2))

            // ----- Act -----
            dao.restore(bookId = 1)

            // ----- Assert -----
            dao.hiddenRecommendationsPagingSource().loadAll().map { it.bookId } shouldContainExactly listOf(2)
        }
    }

    @Nested
    inner class DeleteAllLocalData {
        @Test
        fun `clearing local data empties the hidden recommendations`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.hide(HiddenRecommendationEntity(bookId = 1))
            dao.hide(HiddenRecommendationEntity(bookId = 2))

            // ----- Act -----
            database.bookDao().deleteAllLocalData()

            // ----- Assert -----
            dao.hiddenRecommendationsPagingSource().loadAll() shouldBe emptyList()
        }
    }

    @Nested
    inner class HiddenBookIdsAmong {
        @Test
        fun `returns only the given ids that are hidden`() = runTest(testDispatcher) {
            // ----- Arrange -----
            listOf(7, 8).forEach { bookId ->
                dao.hide(HiddenRecommendationEntity(bookId = bookId))
            }

            // ----- Act & Assert -----
            dao.observeHiddenBookIdsAmong(bookIds = listOf(7, 9)).test {
                awaitItem() shouldContainExactly listOf(7)
            }
        }
    }

    @Nested
    inner class HiddenRecommendationsPagingSource {
        @Test
        fun `pages hidden books in book id order`() = runTest(testDispatcher) {
            // ----- Arrange -----
            listOf(9, 2, 5).forEach { bookId ->
                dao.hide(HiddenRecommendationEntity(bookId = bookId))
            }

            // ----- Act -----
            val rows = dao.hiddenRecommendationsPagingSource().loadAll()

            // ----- Assert -----
            rows.map { it.bookId } shouldContainExactly listOf(2, 5, 9)
        }
    }

    @Nested
    inner class ObserveHiddenRecommendationsCount {
        @Test
        fun `counts every hidden book`() = runTest(testDispatcher) {
            // ----- Arrange -----
            listOf(1, 2, 3).forEach { bookId ->
                dao.hide(HiddenRecommendationEntity(bookId = bookId))
            }

            // ----- Act & Assert -----
            dao.observeHiddenRecommendationsCount().test {
                awaitItem() shouldBe 3
            }
        }

        @Test
        fun `drops when a book is restored`() = runTest(testDispatcher) {
            // ----- Arrange -----
            listOf(1, 2).forEach { bookId ->
                dao.hide(HiddenRecommendationEntity(bookId = bookId))
            }

            // ----- Act -----
            dao.restore(bookId = 1)

            // ----- Assert -----
            dao.observeHiddenRecommendationsCount().test {
                awaitItem() shouldBe 1
            }
        }
    }
}

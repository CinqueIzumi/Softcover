package nl.rhaydus.softcover.core.database.dao

import android.content.Context
import androidx.room.Room
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.database.mapper.toModel
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.UserBook
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BookDaoFullyFetchedTest {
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

    private fun book(
        id: Int,
        userBookId: Int,
        isFullyFetched: Boolean,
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
            id = userBookId,
            status = BookStatus.Read,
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
            isFullyFetched = isFullyFetched,
        ),
    )

    @Nested
    inner class UnfetchedUserBooks {
        @Test
        fun `lists and counts only the user books not fully fetched`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.cacheBook(
                book = book(
                    id = 1,
                    userBookId = 10,
                    isFullyFetched = true,
                ),
            )

            dao.cacheBook(
                book = book(
                    id = 2,
                    userBookId = 20,
                    isFullyFetched = false,
                ),
            )

            dao.cacheBook(
                book = book(
                    id = 3,
                    userBookId = 30,
                    isFullyFetched = false,
                ),
            )

            // ----- Act -----
            val ids = dao.getUnfetchedUserBookIds()
            val count = dao.observeUnfetchedUserBookCount().first()

            // ----- Assert -----
            ids.sorted() shouldContainExactly listOf(20, 30)
            count shouldBe 2
        }

        @Test
        fun `a fully fetched user book reads back fully fetched`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.cacheBook(
                book = book(
                    id = 1,
                    userBookId = 10,
                    isFullyFetched = true,
                ),
            )

            // ----- Act -----
            val cached = dao.observeBookById(id = 1).first().shouldNotBeNull().toModel()

            // ----- Assert -----
            cached.userBook.shouldNotBeNull().isFullyFetched shouldBe true
        }
    }
}

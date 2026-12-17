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
import nl.rhaydus.softcover.core.database.model.BookEntity
import nl.rhaydus.softcover.core.database.model.UserBookEntity
import nl.rhaydus.softcover.core.domain.model.BookEdition
import nl.rhaydus.softcover.core.domain.model.BookStatus
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BookDaoLargeIdSetTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: SoftcoverDatabase
    private lateinit var dao: BookDao

    private val manyIds: List<Int> = (1..40_000).toList()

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

    private suspend fun insertBook(id: Int) {
        dao.insertBook(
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
    }

    private fun edition(
        id: Int,
        isLanguageFetched: Boolean,
    ): BookEdition = BookEdition(
        id = id,
        canonicalId = null,
        bookId = 1,
        publisher = null,
        title = null,
        url = null,
        localImagePath = null,
        isbn10 = null,
        isbn13 = null,
        pages = null,
        audioSeconds = null,
        authors = emptyList(),
        releaseYear = 2020,
        format = "Paperback",
        owned = false,
        language = if (isLanguageFetched) "Dutch" else null,
        isLanguageFetched = isLanguageFetched,
    )

    private suspend fun insertEditions() {
        dao.cacheEditions(
            editions = listOf(
                edition(
                    id = 10,
                    isLanguageFetched = false,
                ),
                edition(
                    id = 20_000,
                    isLanguageFetched = true,
                ),
                edition(
                    id = 39_999,
                    isLanguageFetched = false,
                ),
            ),
        )
    }

    @Nested
    inner class GetExistingBookIds {
        @Test
        fun `finds the stored books among 40,000 ids`() = runTest(testDispatcher) {
            // ----- Arrange -----
            insertBook(id = 1)
            insertBook(id = 39_999)

            // ----- Act -----
            val result = dao.getExistingBookIds(bookIds = manyIds)

            // ----- Assert -----
            result shouldContainExactlyInAnyOrder listOf(
                1,
                39_999,
            )
        }

        @Test
        fun `answers a repeated id once`() = runTest(testDispatcher) {
            // ----- Arrange -----
            insertBook(id = 1)

            // ----- Act -----
            val result = dao.getExistingBookIds(
                bookIds = listOf(
                    1,
                    1,
                ),
            )

            // ----- Assert -----
            result shouldBe listOf(1)
        }

        @Test
        fun `returns nothing for no ids`() = runTest(testDispatcher) {
            // ----- Arrange -----
            insertBook(id = 1)

            // ----- Act -----
            val result = dao.getExistingBookIds(bookIds = emptyList())

            // ----- Assert -----
            result shouldBe emptyList()
        }
    }

    @Nested
    inner class GetBooksByUserBookIds {
        private suspend fun insertUserBook(
            id: Int,
            bookId: Int,
        ) {
            dao.insertUserBook(
                userBook = UserBookEntity(
                    id = id,
                    bookId = bookId,
                    statusCode = BookStatus.Read.code,
                    dateAdded = "2024-01-01",
                    privacySettingId = 1,
                    reviewHasSpoilers = false,
                    editionId = null,
                    lastReadDate = null,
                    rating = null,
                    referrerUserId = null,
                    reviewedAt = null,
                    updatedAt = null,
                    createdAt = null,
                ),
            )
        }

        @Test
        fun `loads only the books whose user book is asked for, among 40,000 ids`() = runTest(testDispatcher) {
            // ----- Arrange -----
            insertBook(id = 1)
            insertBook(id = 2)
            insertBook(id = 3)

            insertUserBook(
                id = 10,
                bookId = 1,
            )

            insertUserBook(
                id = 39_999,
                bookId = 2,
            )

            insertUserBook(
                id = 40_001,
                bookId = 3,
            )

            // ----- Act -----
            val result = dao.getBooksByUserBookIds(userBookIds = manyIds)

            // ----- Assert -----
            result.map { it.userBookWithJournals?.userBook?.id } shouldContainExactlyInAnyOrder listOf(
                10,
                39_999,
            )
        }

        @Test
        fun `skips a book id that is not a user-book id`() = runTest(testDispatcher) {
            // ----- Arrange -----
            insertBook(id = 1)
            insertBook(id = 2)

            insertUserBook(
                id = 20,
                bookId = 2,
            )

            // ----- Act -----
            val result = dao.getBooksByUserBookIds(userBookIds = listOf(1))

            // ----- Assert -----
            result shouldBe emptyList()
        }
    }

    @Nested
    inner class GetExistingEditionIds {
        @Test
        fun `finds the stored editions among 40,000 ids`() = runTest(testDispatcher) {
            // ----- Arrange -----
            insertBook(id = 1)
            insertEditions()

            // ----- Act -----
            val result = dao.getExistingEditionIds(editionIds = manyIds)

            // ----- Assert -----
            result shouldContainExactlyInAnyOrder listOf(
                10,
                20_000,
                39_999,
            )
        }
    }

    @Nested
    inner class GetEditionIdsWithoutFetchedLanguage {
        @Test
        fun `finds the unfetched editions among 40,000 ids`() = runTest(testDispatcher) {
            // ----- Arrange -----
            insertBook(id = 1)
            insertEditions()

            // ----- Act -----
            val result = dao.getEditionIdsWithoutFetchedLanguage(editionIds = manyIds)

            // ----- Assert -----
            result shouldContainExactlyInAnyOrder listOf(
                10,
                39_999,
            )
        }
    }

    @Nested
    inner class GetEditionImageRefsByEditionIds {
        @Test
        fun `finds the stored editions' image refs among 40,000 ids`() = runTest(testDispatcher) {
            // ----- Arrange -----
            insertBook(id = 1)
            insertEditions()

            // ----- Act -----
            val result = dao.getEditionImageRefsByEditionIds(editionIds = manyIds)

            // ----- Assert -----
            result.map { it.id } shouldContainExactlyInAnyOrder listOf(
                10,
                20_000,
                39_999,
            )
        }
    }

    @Nested
    inner class ObserveLibraryBookIdsAmong {
        @Test
        fun `returns empty list when bookIds is empty`() = runTest(testDispatcher) {
            // ----- Arrange -----
            // (no rows required)

            // ----- Act -----
            val result = dao.observeLibraryBookIdsAmong(bookIds = emptyList()).first()

            // ----- Assert -----
            result shouldBe emptyList()
        }

        @Test
        fun `finds shelved and listed book ids across multiple chunks`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val shelvedBookId = 10
            val listedBookId = 500
            val bothBookId = 950

            dao.insertShelvedBook(
                id = shelvedBookId,
                statusCode = 2,
            )

            dao.insertShelvedBook(
                id = bothBookId,
                statusCode = 3,
            )

            dao.insertListEntry(
                listBookId = 2001,
                listId = 1,
                bookId = listedBookId,
            )

            dao.insertListEntry(
                listBookId = 2002,
                listId = 1,
                bookId = bothBookId,
            )

            // ----- Act -----
            val result = dao.observeLibraryBookIdsAmong(bookIds = (1..1_000).toList()).first()

            // ----- Assert -----
            result shouldContainExactlyInAnyOrder listOf(
                shelvedBookId,
                listedBookId,
                bothBookId,
            )
        }
    }
}

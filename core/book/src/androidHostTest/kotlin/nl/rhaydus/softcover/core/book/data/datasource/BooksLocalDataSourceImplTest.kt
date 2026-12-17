package nl.rhaydus.softcover.core.book.data.datasource

import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import androidx.paging.PagingSource
import androidx.paging.PagingState
import app.cash.turbine.test
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.matchers.types.shouldNotBeSameInstanceAs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.book.data.storage.EditionImageStorage
import nl.rhaydus.softcover.core.database.dao.BookDao
import nl.rhaydus.softcover.core.database.mapper.toModel
import nl.rhaydus.softcover.core.database.model.BookEditionEntity
import nl.rhaydus.softcover.core.database.model.BookEditionView
import nl.rhaydus.softcover.core.database.model.BookEditionWithAuthors
import nl.rhaydus.softcover.core.database.model.BookEntity
import nl.rhaydus.softcover.core.database.model.BookFullEntity
import nl.rhaydus.softcover.core.database.model.EditionImageRef
import nl.rhaydus.softcover.core.database.model.InProgressSummaryRow
import nl.rhaydus.softcover.core.database.model.ShelfBookFull
import nl.rhaydus.softcover.core.database.model.StatusCountRow
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookDeadline
import nl.rhaydus.softcover.core.domain.model.BookEdition
import nl.rhaydus.softcover.core.domain.model.BookShelf
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.DeadlineUnit
import nl.rhaydus.softcover.core.domain.model.InProgressSummary
import nl.rhaydus.softcover.core.domain.model.LibrarySortMode
import nl.rhaydus.softcover.core.domain.model.LibrarySortSettings
import nl.rhaydus.softcover.core.domain.model.ShelfBook
import nl.rhaydus.softcover.core.domain.model.ShelfQuery
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BooksLocalDataSourceImplTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var dao: BookDao
    private lateinit var editionImageStorage: EditionImageStorage
    private lateinit var dataSource: BooksLocalDataSourceImpl

    @BeforeEach
    fun setUp() {
        dao = mockk(relaxed = true)
        editionImageStorage = mockk(relaxed = true)

        dataSource = BooksLocalDataSourceImpl(
            dao = dao,
            editionImageStorage = editionImageStorage,
            appDispatchers = AppDispatchers(
                main = testDispatcher,
                io = testDispatcher,
                default = testDispatcher,
            ),
        )
    }

    private fun stubBookEntity(id: Int = 1): BookEntity = BookEntity(
        id = id,
        title = "Test Book $id",
        defaultEditionId = null,
        rating = 4.0,
        headline = "",
        description = "Description",
        releaseYear = 2020,
        releaseDate = null,
        pages = null,
        coverUrl = "https://example.com/cover.jpg",
        usersCount = 100,
        ratingsCount = 0,
        positionsInSeries = "",
        isCompilation = false,
        seriesId = null,
    )

    private fun stubEditionEntity(
        id: Int = 10,
        bookId: Int = 1,
    ): BookEditionEntity = BookEditionEntity(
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
        format = "Paperback",
        readingFormatId = null,
    )

    private fun stubEditionWithAuthors(
        id: Int = 10,
        bookId: Int = 1,
    ): BookEditionWithAuthors = BookEditionWithAuthors(
        edition = BookEditionView(
            edition = stubEditionEntity(
                id = id,
                bookId = bookId,
            ),
            isOwned = false,
        ),
        authors = emptyList(),
    )

    private fun stubBookFullEntity(id: Int = 1): BookFullEntity = BookFullEntity(
        book = stubBookEntity(id = id),
        bookAuthors = emptyList(),
        series = null,
        seriesMemberships = emptyList(),
        editions = listOf(stubEditionWithAuthors(bookId = id)),
        userBookWithJournals = null,
        tags = emptyList(),
    )

    private fun deadline(
        bookId: Int,
        date: LocalDate,
    ) = BookDeadline(
        bookId = bookId,
        deadlineDate = date,
        setAt = LocalDate.parse("2026-12-01"),
        initialPerDay = 10f,
        unit = DeadlineUnit.PAGES,
    )

    @Nested
    inner class ObserveUserBook {
        @Test
        fun `emits the mapped domain book for the observed row`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val entity = stubBookFullEntity(id = 7)

            every {
                dao.observeBookById(id = 7)
            } returns flowOf(entity)

            // ----- Act & Assert -----
            dataSource.observeUserBook(id = 7).test {
                awaitItem() shouldBe entity.toModel()
                awaitComplete()
            }
        }

        @Test
        fun `emits null when the row is absent`() = runTest(testDispatcher) {
            // ----- Arrange -----
            every {
                dao.observeBookById(id = 7)
            } returns flowOf(null)

            // ----- Act & Assert -----
            dataSource.observeUserBook(id = 7).test {
                awaitItem() shouldBe null
                awaitComplete()
            }
        }

        @Test
        fun `does not re-emit when the row is unchanged`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val entity = stubBookFullEntity(id = 7)

            every {
                dao.observeBookById(id = 7)
            } returns flowOf(
                entity,
                entity.copy(),
            )

            // ----- Act & Assert -----
            dataSource.observeUserBook(id = 7).test {
                awaitItem() shouldBe entity.toModel()
                awaitComplete()
            }
        }

        @Test
        fun `emits again when the row changes`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val first = stubBookFullEntity(id = 7)
            val second = first.copy(book = first.book.copy(title = "Changed"))

            every {
                dao.observeBookById(id = 7)
            } returns flowOf(
                first,
                second,
            )

            // ----- Act & Assert -----
            dataSource.observeUserBook(id = 7).test {
                awaitItem() shouldBe first.toModel()
                awaitItem() shouldBe second.toModel()
                awaitComplete()
            }
        }
    }

    @Nested
    inner class ObserveShelfBooks {
        @Test
        fun `observeNewestWantToReadBooks asks the dao for that many want to read books`() = runTest(testDispatcher) {
            // ----- Arrange -----
            every {
                dao.observeNewestBooksWithStatus(
                    statusCode = UserBookStatus.WANT_TO_READ.code,
                    limit = 3,
                )
            } returns flowOf(emptyList())

            // ----- Act & Assert -----
            dataSource.observeNewestWantToReadBooks(limit = 3).test {
                awaitItem() shouldBe emptyList<Book>()
                awaitComplete()
            }
        }

        @Test
        fun `an in-progress book picks up a deadline that is set and cleared`() = runTest(testDispatcher) {
            // ----- Arrange -----
            every {
                dao.observeInProgressBooks(
                    statusCode = UserBookStatus.PAUSED.code,
                    limit = 3,
                )
            } returns flowOf(
                listOf(
                    ShelfBookFull(
                        book = stubBookFullEntity(id = 1),
                        userTags = emptyList(),
                    ),
                ),
            )

            val deadline = deadline(
                bookId = 1,
                date = LocalDate.parse("2027-01-01"),
            )

            val deadlines = MutableStateFlow(emptyMap<Int, BookDeadline>())

            // ----- Act & Assert -----
            dataSource.observeInProgressBooks(
                status = UserBookStatus.PAUSED,
                limit = 3,
                deadlines = deadlines,
            ).test {
                awaitItem().map { it.deadline } shouldBe listOf(null)

                deadlines.value = mapOf(1 to deadline)
                awaitItem().map { it.deadline } shouldBe listOf(deadline)

                deadlines.value = emptyMap()
                awaitItem().map { it.deadline } shouldBe listOf(null)
            }
        }

        @Test
        fun `observeInProgressSummary carries the status's book count and average progress`() = runTest(testDispatcher) {
            // ----- Arrange -----
            every {
                dao.observeInProgressSummary(statusCode = UserBookStatus.CURRENTLY_READING.code)
            } returns flowOf(
                InProgressSummaryRow(
                    bookCount = 4,
                    averageProgress = 37.5f,
                ),
            )

            // ----- Act & Assert -----
            dataSource.observeInProgressSummary(status = UserBookStatus.CURRENTLY_READING).test {
                awaitItem() shouldBe InProgressSummary(
                    bookCount = 4,
                    averageProgress = 37.5f,
                )

                awaitComplete()
            }
        }
    }

    @Nested
    inner class ObserveLibraryStatusCounts {
        @Test
        fun `maps status codes to statuses and counts list-only books under None`() = runTest(testDispatcher) {
            // ----- Arrange -----
            every {
                dao.observeLibraryStatusCounts()
            } returns flowOf(
                listOf(
                    StatusCountRow(
                        statusCode = BookStatus.Read.code,
                        bookCount = 4,
                    ),
                    StatusCountRow(
                        statusCode = null,
                        bookCount = 2,
                    ),
                ),
            )

            // ----- Act -----
            val counts = dataSource.observeLibraryStatusCounts().first()

            // ----- Assert -----
            counts shouldBe mapOf(
                BookStatus.Read to 4,
                BookStatus.None to 2,
            )
        }
    }

    @Nested
    inner class GetUserBookIdsByStatuses {
        @Test
        fun `queries the dao with the status codes of every given status`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val statuses = setOf(UserBookStatus.CURRENTLY_READING, UserBookStatus.PAUSED)

            coEvery {
                dao.getUserBookIdsByStatuses(statusCodes = any())
            } returns listOf(4, 8)

            // ----- Act -----
            val result = dataSource.getUserBookIdsByStatuses(statuses = statuses)

            // ----- Assert -----
            result shouldBe listOf(4, 8)

            coVerify(exactly = 1) {
                dao.getUserBookIdsByStatuses(
                    statusCodes = match {
                        it.toSet() == setOf(UserBookStatus.CURRENTLY_READING.code, UserBookStatus.PAUSED.code)
                    },
                )
            }
        }
    }

    @Nested
    inner class CacheEditions {
        @Test
        fun `deletes stale cover files returned by the DAO`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val editions = listOf<BookEdition>(mockk())

            coEvery {
                dao.cacheEditions(editions = editions)
            } returns listOf("p1", "p2")

            // ----- Act -----
            dataSource.cacheEditions(editions = editions)

            // ----- Assert -----
            coVerify { editionImageStorage.delete(path = "p1") }
            coVerify { editionImageStorage.delete(path = "p2") }
        }

        @Test
        fun `does not call editionImageStorage delete when DAO returns empty stale list`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val editions = listOf<BookEdition>(mockk())

            coEvery {
                dao.cacheEditions(editions = editions)
            } returns emptyList()

            // ----- Act -----
            dataSource.cacheEditions(editions = editions)

            // ----- Assert -----
            coVerify(exactly = 0) { editionImageStorage.delete(path = any()) }
        }
    }

    @Nested
    inner class CacheBook {
        @Test
        fun `deletes stale cover files returned by the DAO`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val book: Book = mockk()

            coEvery {
                dao.cacheBook(book = book)
            } returns listOf("p1", "p2")

            // ----- Act -----
            dataSource.cacheBook(book = book)

            // ----- Assert -----
            coVerify { editionImageStorage.delete(path = "p1") }
            coVerify { editionImageStorage.delete(path = "p2") }
        }

        @Test
        fun `does not call editionImageStorage delete when DAO returns empty stale list`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val book: Book = mockk()

            coEvery {
                dao.cacheBook(book = book)
            } returns emptyList()

            // ----- Act -----
            dataSource.cacheBook(book = book)

            // ----- Assert -----
            coVerify(exactly = 0) { editionImageStorage.delete(path = any()) }
        }
    }

    @Nested
    inner class CacheBooks {
        @Test
        fun `deletes stale cover files returned by the DAO`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val books = listOf<Book>(mockk())

            coEvery {
                dao.cacheBooks(books = books)
            } returns listOf("p1", "p2")

            // ----- Act -----
            dataSource.cacheBooks(books = books)

            // ----- Assert -----
            coVerify { editionImageStorage.delete(path = "p1") }
            coVerify { editionImageStorage.delete(path = "p2") }
        }

        @Test
        fun `does not call editionImageStorage delete when DAO returns empty stale list`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val books = listOf<Book>(mockk())

            coEvery {
                dao.cacheBooks(books = books)
            } returns emptyList()

            // ----- Act -----
            dataSource.cacheBooks(books = books)

            // ----- Assert -----
            coVerify(exactly = 0) { editionImageStorage.delete(path = any()) }
        }
    }

    @Nested
    inner class RemoveUserBooksById {
        @Test
        fun `deletes image files for each non-null localImagePath after DB removal`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val userBookId = 5
            val bookId = 100
            val imagePath = "/data/user/0/edition_images/10"

            coEvery {
                dao.getBookIdByUserBookId(userBookId = userBookId)
            } returns bookId

            coEvery {
                dao.getEditionImageRefsByBookId(bookId = bookId)
            } returns listOf(
                EditionImageRef(
                    id = 10,
                    localImagePath = imagePath,
                    localImageUrl = null,
                ),
            )

            // ----- Act -----
            dataSource.removeUserBooksById(ids = listOf(userBookId))

            // ----- Assert -----
            coVerifyOrder {
                dao.getBookIdByUserBookId(userBookId = userBookId)
                dao.getEditionImageRefsByBookId(bookId = bookId)
                dao.deleteUserBooksByIds(listOf(userBookId))
                editionImageStorage.delete(path = imagePath)
            }
        }

        @Test
        fun `does not call editionImageStorage delete for null localImagePath entries`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val userBookId = 7
            val bookId = 200

            coEvery {
                dao.getBookIdByUserBookId(userBookId = userBookId)
            } returns bookId

            coEvery {
                dao.getEditionImageRefsByBookId(bookId = bookId)
            } returns listOf(
                EditionImageRef(
                    id = 20,
                    localImagePath = null,
                    localImageUrl = null,
                ),
            )

            // ----- Act -----
            dataSource.removeUserBooksById(ids = listOf(userBookId))

            // ----- Assert -----
            coVerify(exactly = 0) {
                editionImageStorage.delete(path = any())
            }
        }

        @Test
        fun `skips editionImageStorage delete when getBookIdByUserBookId returns null`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val userBookId = 9

            coEvery {
                dao.getBookIdByUserBookId(userBookId = userBookId)
            } returns null

            // ----- Act -----
            dataSource.removeUserBooksById(ids = listOf(userBookId))

            // ----- Assert -----
            coVerify(exactly = 0) {
                editionImageStorage.delete(path = any())
            }
        }
    }

    @Nested
    inner class RemoveAllBooks {
        @Test
        fun `deletes image files for each non-null path after DB removal`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val path1 = "/data/user/0/edition_images/1"
            val path2 = "/data/user/0/edition_images/2"

            coEvery {
                dao.getAllEditionImageRefs()
            } returns listOf(
                EditionImageRef(
                    id = 1,
                    localImagePath = path1,
                    localImageUrl = null,
                ),
                EditionImageRef(
                    id = 2,
                    localImagePath = path2,
                    localImageUrl = null,
                ),
            )

            // ----- Act -----
            dataSource.removeAllBooks()

            // ----- Assert -----
            coVerifyOrder {
                dao.getAllEditionImageRefs()
                dao.deleteAllLocalData()
                editionImageStorage.delete(path = path1)
                editionImageStorage.delete(path = path2)
            }
        }

        @Test
        fun `does not call editionImageStorage delete for null localImagePath entries`() = runTest(testDispatcher) {
            // ----- Arrange -----
            coEvery {
                dao.getAllEditionImageRefs()
            } returns listOf(
                EditionImageRef(
                    id = 3,
                    localImagePath = null,
                    localImageUrl = null,
                ),
            )

            // ----- Act -----
            dataSource.removeAllBooks()

            // ----- Assert -----
            coVerify(exactly = 0) {
                editionImageStorage.delete(path = any())
            }
        }
    }

    @Nested
    inner class PersistEditionImage {
        @Test
        fun `writes bytes and updates the DAO with stored path and url`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val editionId = 55
            val url = "https://example.com/cover55.jpg"
            val bytes = byteArrayOf(4, 5, 6)
            val storedPath = "/data/user/0/edition_images/55"

            every {
                editionImageStorage.write(
                    editionId = editionId,
                    bytes = bytes,
                )
            } returns storedPath

            // ----- Act -----
            dataSource.persistEditionImage(
                editionId = editionId,
                url = url,
                bytes = bytes,
            )

            // ----- Assert -----
            coVerify {
                editionImageStorage.write(
                    editionId = editionId,
                    bytes = bytes,
                )
            }

            coVerify {
                dao.updateEditionLocalImage(
                    editionId = editionId,
                    path = storedPath,
                    url = url,
                )
            }
        }
    }

    @Nested
    inner class ObserveShelfPage {
        private val shelf = BookShelf.Status(status = UserBookStatus.READ)

        private val query = ShelfQuery(sort = LibrarySortSettings.defaultFor(mode = LibrarySortMode.DEADLINE_URGENCY))

        private fun pageOf(rows: List<ShelfBookFull>) = object : PagingSource<Int, ShelfBookFull>() {
            override fun getRefreshKey(state: PagingState<Int, ShelfBookFull>): Int? = null

            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, ShelfBookFull> = LoadResult.Page(
                data = rows,
                prevKey = null,
                nextKey = null,
            )
        }

        @Test
        fun `setting and clearing a deadline updates the open shelf and its order`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val noDeadline = LocalDate.parse("9999-12-31")

            val rows = listOf(1, 2).map { id ->
                ShelfBookFull(
                    book = stubBookFullEntity(id = id),
                    userTags = emptyList(),
                )
            }

            every {
                dao.shelfBooksPagingSource(
                    shelf = shelf,
                    query = query,
                    deadlines = any(),
                )
            } answers {
                val bound = thirdArg<Map<Int, BookDeadline>>()

                pageOf(rows = rows.sortedBy { row -> bound[row.book.book.id]?.deadlineDate ?: noDeadline })
            }

            val deadlines = MutableStateFlow(emptyMap<Int, BookDeadline>())

            val secondBookDeadline = deadline(
                bookId = 2,
                date = LocalDate.parse("2027-01-01"),
            )

            val presenter = object : PagingDataPresenter<ShelfBook>(mainContext = testDispatcher) {
                override suspend fun presentPagingDataEvent(event: PagingDataEvent<ShelfBook>) = Unit
            }

            fun shown() = presenter.snapshot().items.map { it.book.id to it.deadline }

            backgroundScope.launch {
                dataSource.observeShelfPage(
                    shelf = shelf,
                    query = query,
                    deadlines = deadlines,
                ).collectLatest { page -> presenter.collectFrom(page) }
            }

            runCurrent()
            val before = shown()

            // ----- Act -----
            deadlines.value = mapOf(2 to secondBookDeadline)
            runCurrent()
            val afterSet = shown()

            deadlines.value = emptyMap()
            runCurrent()
            val afterClear = shown()

            // ----- Assert -----
            before shouldBe listOf(1 to null, 2 to null)
            afterSet shouldBe listOf(2 to secondBookDeadline, 1 to null)
            afterClear shouldBe before
        }
    }

    @Nested
    inner class ApplyShelfManualOrderRange {
        @Test
        fun `forwards the shelf, query and range to the DAO`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val shelf = BookShelf.Status(status = UserBookStatus.READ)
            val query = ShelfQuery(sort = LibrarySortSettings.defaultFor(mode = LibrarySortMode.MANUAL))
            val bookIds = listOf(3, 1, 2)

            // ----- Act -----
            dataSource.applyShelfManualOrderRange(
                shelf = shelf,
                query = query,
                deadlines = emptyMap(),
                startPosition = 4,
                orderedBookIds = bookIds,
            )

            // ----- Assert -----
            coVerify {
                dao.applyShelfManualOrderRange(
                    status = shelf,
                    query = query,
                    deadlines = emptyMap(),
                    startPosition = 4,
                    orderedBookIds = bookIds,
                )
            }
        }
    }

    @Nested
    inner class RemoveUserBooksByIdWithManualOrder {
        @Test
        fun `calls deleteShelfManualOrderForBookIds with resolved bookIds when bookIds is non-empty`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val userBookId = 5
            val bookId = 100

            coEvery {
                dao.getBookIdByUserBookId(userBookId = userBookId)
            } returns bookId

            coEvery {
                dao.getEditionImageRefsByBookId(bookId = bookId)
            } returns emptyList()

            // ----- Act -----
            dataSource.removeUserBooksById(ids = listOf(userBookId))

            // ----- Assert -----
            coVerify {
                dao.deleteShelfManualOrderForBookIds(bookIds = listOf(bookId))
            }
        }

        @Test
        fun `does not call deleteShelfManualOrderForBookIds when all userBookId lookups return null`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val userBookId = 9

            coEvery {
                dao.getBookIdByUserBookId(userBookId = userBookId)
            } returns null

            // ----- Act -----
            dataSource.removeUserBooksById(ids = listOf(userBookId))

            // ----- Assert -----
            coVerify(exactly = 0) {
                dao.deleteShelfManualOrderForBookIds(bookIds = any())
            }
        }
    }

    @Nested
    inner class ObserveBooksByIds {
        @Test
        fun `emits the DAO entities mapped to books for the requested ids`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val first = stubBookFullEntity(id = 1)
            val second = stubBookFullEntity(id = 2)

            every {
                dao.observeBooksByIds(ids = listOf(1, 2))
            } returns flowOf(listOf(first, second))

            // ----- Act -----
            val emissions = dataSource.observeBooksByIds(ids = listOf(1, 2)).toList()

            // ----- Assert -----
            emissions shouldBe listOf(listOf(first.toModel(), second.toModel()))
        }

        @Test
        fun `an equal re-emission from the DAO does not re-emit downstream`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val entity = stubBookFullEntity(id = 1)

            every {
                dao.observeBooksByIds(ids = listOf(1))
            } returns flowOf(
                listOf(entity),
                listOf(entity.copy()),
            )

            // ----- Act -----
            val emissions = dataSource.observeBooksByIds(ids = listOf(1)).toList()

            // ----- Assert -----
            emissions.size shouldBe 1
        }

        @Test
        fun `an unchanged row keeps its Book instance while a changed row is re-mapped`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val untouched = stubBookFullEntity(id = 1)
            val changing = stubBookFullEntity(id = 2)
            val changed = changing.copy(book = changing.book.copy(title = "Changed"))

            every {
                dao.observeBooksByIds(ids = listOf(1, 2))
            } returns flowOf(
                listOf(untouched, changing),
                listOf(untouched.copy(), changed),
            )

            // ----- Act -----
            val emissions = dataSource.observeBooksByIds(ids = listOf(1, 2)).toList()

            // ----- Assert -----
            emissions.size shouldBe 2
            emissions[1][0] shouldBeSameInstanceAs emissions[0][0]
            emissions[1][1] shouldNotBeSameInstanceAs emissions[0][1]
            emissions[1][1] shouldBe changed.toModel()
        }
    }

    @Nested
    inner class ReusingUnchangedBooks {
        @Test
        fun `an unchanged entity across two emissions yields the same Book instance`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val first = stubBookFullEntity(id = 1)
            val second = stubBookFullEntity(id = 2)

            every {
                dao.observeBooksByIds(ids = any())
            } returns flowOf(
                listOf(first),
                listOf(first.copy(), second),
            )

            // ----- Act -----
            val emissions = dataSource.observeBooksByIds(ids = listOf(1, 2)).toList()

            // ----- Assert -----
            emissions.size shouldBe 2
            emissions[1][0] shouldBeSameInstanceAs emissions[0][0]
        }

        @Test
        fun `a changed entity yields a new instance while untouched rows keep theirs`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val untouched = stubBookFullEntity(id = 1)
            val changing = stubBookFullEntity(id = 2)
            val changed = changing.copy(book = changing.book.copy(title = "Changed"))

            every {
                dao.observeBooksByIds(ids = any())
            } returns flowOf(
                listOf(untouched, changing),
                listOf(untouched, changed),
            )

            // ----- Act -----
            val emissions = dataSource.observeBooksByIds(ids = listOf(1, 2)).toList()

            // ----- Assert -----
            emissions[1][0] shouldBeSameInstanceAs emissions[0][0]
            emissions[1][1] shouldNotBeSameInstanceAs emissions[0][1]
            emissions[1][1] shouldBe changed.toModel()
        }

        @Test
        fun `a row removed then re-added is mapped fresh`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val removed = stubBookFullEntity(id = 1)
            val kept = stubBookFullEntity(id = 2)

            every {
                dao.observeBooksByIds(ids = any())
            } returns flowOf(
                listOf(removed, kept),
                listOf(kept),
                listOf(removed, kept),
            )

            // ----- Act -----
            val emissions = dataSource.observeBooksByIds(ids = listOf(1, 2)).toList()

            // ----- Assert -----
            emissions[2][0] shouldNotBeSameInstanceAs emissions[0][0]
            emissions[2][0] shouldBe emissions[0][0]
            emissions[2][1] shouldBeSameInstanceAs emissions[0][1]
        }

        @Test
        fun `two separate collections do not share cache state`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val entity = stubBookFullEntity(id = 1)

            every {
                dao.observeBooksByIds(ids = any())
            } returns flowOf(listOf(entity))

            // ----- Act -----
            val firstCollection = dataSource.observeBooksByIds(ids = listOf(1, 2)).toList()
            val secondCollection = dataSource.observeBooksByIds(ids = listOf(1, 2)).toList()

            // ----- Assert -----
            secondCollection[0][0] shouldNotBeSameInstanceAs firstCollection[0][0]
            secondCollection[0][0] shouldBe firstCollection[0][0]
        }
    }
}

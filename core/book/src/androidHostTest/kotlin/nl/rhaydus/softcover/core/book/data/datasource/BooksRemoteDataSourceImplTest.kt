package nl.rhaydus.softcover.core.book.data.datasource

import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.Optional
import com.apollographql.apollo.api.Query
import com.apollographql.cache.normalized.FetchPolicy
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.CapturingSlot
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.CreateBookMutation
import nl.rhaydus.softcover.EnsureSystemVibesMutation
import nl.rhaydus.softcover.GetBookByIdQuery
import nl.rhaydus.softcover.GetBookIdByEditionIdQuery
import nl.rhaydus.softcover.GetBooksByIdsQuery
import nl.rhaydus.softcover.GetEditionsByBookIdQuery
import nl.rhaydus.softcover.GetEditionsByIdsQuery
import nl.rhaydus.softcover.GetEditionsByIsbnsQuery
import nl.rhaydus.softcover.GetLatestUnfinishedReadQuery
import nl.rhaydus.softcover.GetSystemVibeBookIdsQuery
import nl.rhaydus.softcover.GetTrendingBookIdsQuery
import nl.rhaydus.softcover.GetUserBookIdsByIdsQuery
import nl.rhaydus.softcover.GetUserBooksQuery
import nl.rhaydus.softcover.InsertUserBookWithStatusMutation
import nl.rhaydus.softcover.MarkBookAsReadMutation
import nl.rhaydus.softcover.MarkBookAsWantToReadMutation
import nl.rhaydus.softcover.RemoveUserBookMutation
import nl.rhaydus.softcover.UpdateBookEditionMutation
import nl.rhaydus.softcover.UpdateReadingProgressMutation
import nl.rhaydus.softcover.UpdateReadingProgressMutation.Data.Update_user_book_read.User_book_read.Companion.userBookReadFragment
import nl.rhaydus.softcover.UpdateUserBookRatingMutation
import nl.rhaydus.softcover.UpdateUserBookReviewMutation
import nl.rhaydus.softcover.UpdateUserBookStatusMutation
import nl.rhaydus.softcover.core.book.baseBook
import nl.rhaydus.softcover.core.book.data.mapper.toBook
import nl.rhaydus.softcover.core.book.data.mapper.toBookEdition
import nl.rhaydus.softcover.core.book.domain.model.BookImport
import nl.rhaydus.softcover.core.book.domain.model.IsbnEditionMatch
import nl.rhaydus.softcover.core.domain.exception.NoUserIdFoundException
import nl.rhaydus.softcover.core.domain.exception.UnexpectedApiException
import nl.rhaydus.softcover.core.domain.model.Author
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookEdition
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.ReadingJournal
import nl.rhaydus.softcover.core.domain.model.ReviewDocument
import nl.rhaydus.softcover.core.domain.model.ReviewParagraph
import nl.rhaydus.softcover.core.domain.model.ReviewRun
import nl.rhaydus.softcover.core.domain.model.SystemVibe
import nl.rhaydus.softcover.core.domain.model.SystemVibeDetails
import nl.rhaydus.softcover.core.domain.model.TagCategory
import nl.rhaydus.softcover.core.domain.model.TrendingPeriod
import nl.rhaydus.softcover.core.domain.model.UserBook
import nl.rhaydus.softcover.core.domain.model.UserBookRead
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import nl.rhaydus.softcover.core.network.helper.safeMutation
import nl.rhaydus.softcover.core.network.helper.safeQuery
import nl.rhaydus.softcover.type.TrendingDuration
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.time.Clock
import kotlin.time.Instant

class BooksRemoteDataSourceImplTest {
    companion object {
        @JvmStatic
        @BeforeAll
        fun mockSharedStatics() {
            mockkStatic("nl.rhaydus.softcover.core.network.helper.ApolloExtensionsKt")
            mockkStatic("nl.rhaydus.softcover.core.book.data.mapper.BookMapperKt")
            mockkObject(UpdateReadingProgressMutation.Data.Update_user_book_read.User_book_read.Companion)
            mockkObject(GetBooksByIdsQuery.Data.Book.Companion)
            mockkObject(GetEditionsByBookIdQuery.Data.Edition.Companion)
            mockkObject(GetEditionsByIdsQuery.Data.Edition.Companion)
        }

        @JvmStatic
        @AfterAll
        fun unmockSharedStatics() {
            unmockkAll()
        }
    }

    private lateinit var apolloClient: ApolloClient
    private lateinit var appDispatchers: AppDispatchers
    private lateinit var userIdentityRepository: UserIdentityRepository
    private lateinit var dataSource: BooksRemoteDataSourceImpl

    @BeforeEach
    fun setUp() {
        apolloClient = mockk()
        userIdentityRepository = mockk()

        val dispatcher = UnconfinedTestDispatcher()

        appDispatchers = AppDispatchers(
            main = dispatcher,
            io = dispatcher,
            default = dispatcher,
        )

        dataSource = BooksRemoteDataSourceImpl(
            apolloClient = apolloClient,
            appDispatchers = appDispatchers,
            userIdentityRepository = userIdentityRepository,
        )

        clearAllMocks(objectMocks = false)
    }

    private fun stubBook(
        id: Int = 1,
        canonicalId: Int? = null,
        userBook: UserBook? = null,
        currentRead: UserBookRead? = null,
    ): Book = mockk {
        every {
            this@mockk.id
        } returns id

        every {
            this@mockk.canonicalId
        } returns canonicalId

        every {
            this@mockk.userBook
        } returns userBook

        every {
            this@mockk.currentRead
        } returns currentRead
    }

    private fun stubUserBook(
        id: Int = 1,
        journals: List<ReadingJournal> = emptyList(),
    ): UserBook = mockk(relaxed = true) {
        every {
            this@mockk.id
        } returns id

        every {
            this@mockk.journals
        } returns journals
    }

    private fun stubUserBookRead(
        id: Int = 1,
        startedAt: String? = null,
        finishedAt: String? = null,
        currentSeconds: Int? = null,
    ): UserBookRead = mockk {
        every {
            this@mockk.id
        } returns id

        every {
            this@mockk.startedAt
        } returns startedAt

        every {
            this@mockk.finishedAt
        } returns finishedAt

        every {
            this@mockk.currentSeconds
        } returns currentSeconds
    }

    private fun stubBookEdition(id: Int = 10): BookEdition = mockk {
        every {
            this@mockk.id
        } returns id
    }

    @Nested
    inner class FetchBookById {
        @Test
        fun `returns mapped book when safeQuery succeeds and canonicalId is null`() = runTest {
            // ----- Arrange -----
            val bookId = 42

            val expectedBook = stubBook(
                id = bookId,
                canonicalId = null,
            )

            val queryData = mockk<GetBookByIdQuery.Data>()
            val dataBook = mockk<GetBookByIdQuery.Data.Book>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetBookByIdQuery>(),
                    fetchPolicy = any(),
                )
            } returns queryData

            every {
                queryData.books
            } returns listOf(dataBook)

            every {
                dataBook.toBook()
            } returns expectedBook

            // ----- Act -----
            val result = dataSource.fetchBookById(id = bookId)

            // ----- Assert -----
            result shouldBe expectedBook
        }

        @Test
        fun `refetches canonical book when canonicalId differs from id and clears canonicalId`() = runTest {
            // ----- Arrange -----
            val bookId = 42
            val canonicalId = 99

            val firstBook = stubBook(
                id = bookId,
                canonicalId = canonicalId,
            )

            val canonicalBook = stubBook(
                id = canonicalId,
                canonicalId = null,
            )

            val canonicalBookCleared = stubBook(
                id = canonicalId,
                canonicalId = null,
            )

            val firstQueryData = mockk<GetBookByIdQuery.Data>()
            val canonicalQueryData = mockk<GetBookByIdQuery.Data>()
            val firstDataBook = mockk<GetBookByIdQuery.Data.Book>()
            val canonicalDataBook = mockk<GetBookByIdQuery.Data.Book>()

            coEvery {
                apolloClient.safeQuery(
                    query = GetBookByIdQuery(id = bookId),
                    fetchPolicy = any(),
                )
            } returns firstQueryData

            coEvery {
                apolloClient.safeQuery(
                    query = GetBookByIdQuery(id = canonicalId),
                    fetchPolicy = any(),
                )
            } returns canonicalQueryData

            every {
                firstQueryData.books
            } returns listOf(firstDataBook)

            every {
                canonicalQueryData.books
            } returns listOf(canonicalDataBook)

            every {
                firstDataBook.toBook()
            } returns firstBook

            every {
                canonicalDataBook.toBook()
            } returns canonicalBook

            every {
                canonicalBook.copy(canonicalId = null)
            } returns canonicalBookCleared

            // ----- Act -----
            val result = dataSource.fetchBookById(id = bookId)

            // ----- Assert -----
            result shouldBe canonicalBookCleared

            coVerify {
                apolloClient.safeQuery(
                    query = GetBookByIdQuery(id = canonicalId),
                    fetchPolicy = any(),
                )
            }
        }

        @Test
        fun `does not refetch when canonicalId equals book id`() = runTest {
            // ----- Arrange -----
            val bookId = 42

            val book = stubBook(
                id = bookId,
                canonicalId = bookId,
            )

            val queryData = mockk<GetBookByIdQuery.Data>()
            val dataBook = mockk<GetBookByIdQuery.Data.Book>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetBookByIdQuery>(),
                    fetchPolicy = any(),
                )
            } returns queryData

            every {
                queryData.books
            } returns listOf(dataBook)

            every {
                dataBook.toBook()
            } returns book

            // ----- Act -----
            val result = dataSource.fetchBookById(id = bookId)

            // ----- Assert -----
            result shouldBe book

            coVerify(exactly = 1) {
                apolloClient.safeQuery(
                    query = any<GetBookByIdQuery>(),
                    fetchPolicy = any(),
                )
            }
        }

        @Test
        fun `throws when toBook maps the fragment to null`() = runTest {
            // ----- Arrange -----
            val queryData = mockk<GetBookByIdQuery.Data>()
            val dataBook = mockk<GetBookByIdQuery.Data.Book>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetBookByIdQuery>(),
                    fetchPolicy = any(),
                )
            } returns queryData

            every {
                queryData.books
            } returns listOf(dataBook)

            every {
                dataBook.toBook()
            } returns null

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.fetchBookById(id = 1)
            }
        }

        @Test
        fun `throws BookNotFoundException when books list is empty`() = runTest {
            // ----- Arrange -----
            val bookId = 1
            val queryData = mockk<GetBookByIdQuery.Data>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetBookByIdQuery>(),
                    fetchPolicy = any(),
                )
            } returns queryData

            every {
                queryData.books
            } returns emptyList()

            // ----- Act & Assert -----
            val thrown = shouldThrow<BookNotFoundException> {
                dataSource.fetchBookById(id = bookId)
            }

            thrown.bookId shouldBe bookId
        }
    }

    @Nested
    inner class FetchBookIdForEdition {
        @Test
        fun `returns book_id from the first edition row`() = runTest {
            // ----- Arrange -----
            val editionId = 42
            val expectedBookId = 7

            val queryData = mockk<GetBookIdByEditionIdQuery.Data>()
            val editionRow = mockk<GetBookIdByEditionIdQuery.Data.Edition>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetBookIdByEditionIdQuery>(),
                    fetchPolicy = FetchPolicy.NetworkFirst,
                )
            } returns queryData

            every {
                queryData.editions
            } returns listOf(editionRow)

            every {
                editionRow.book_id
            } returns expectedBookId

            // ----- Act -----
            val result = dataSource.fetchBookIdForEdition(editionId = editionId)

            // ----- Assert -----
            result shouldBe expectedBookId

            coVerify(exactly = 1) {
                apolloClient.safeQuery(
                    query = any<GetBookIdByEditionIdQuery>(),
                    fetchPolicy = FetchPolicy.NetworkFirst,
                )
            }
        }

        @Test
        fun `returns null when the editions list is empty`() = runTest {
            // ----- Arrange -----
            val editionId = 42
            val queryData = mockk<GetBookIdByEditionIdQuery.Data>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetBookIdByEditionIdQuery>(),
                    fetchPolicy = FetchPolicy.NetworkFirst,
                )
            } returns queryData

            every {
                queryData.editions
            } returns emptyList()

            // ----- Act -----
            val result = dataSource.fetchBookIdForEdition(editionId = editionId)

            // ----- Assert -----
            result shouldBe null
        }
    }

    @Nested
    inner class FetchLatestUnfinishedRead {
        @Test
        fun `maps the id and startedAt of the first unfinished read`() = runTest {
            // ----- Arrange -----
            val queryData = mockk<GetLatestUnfinishedReadQuery.Data>()
            val readRow = mockk<GetLatestUnfinishedReadQuery.Data.User_book_read>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetLatestUnfinishedReadQuery>(),
                    fetchPolicy = FetchPolicy.NetworkFirst,
                )
            } returns queryData

            every {
                queryData.user_book_reads
            } returns listOf(readRow)

            every {
                readRow.id
            } returns 77

            every {
                readRow.started_at
            } returns "2026-03-04"

            // ----- Act -----
            val result = dataSource.fetchLatestUnfinishedRead(userBookId = 5)

            // ----- Assert -----
            val read = result.shouldNotBeNull()
            read.id shouldBe 77
            read.startedAt shouldBe "2026-03-04"
        }

        @Test
        fun `keeps a null startedAt as null`() = runTest {
            // ----- Arrange -----
            val queryData = mockk<GetLatestUnfinishedReadQuery.Data>()
            val readRow = mockk<GetLatestUnfinishedReadQuery.Data.User_book_read>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetLatestUnfinishedReadQuery>(),
                    fetchPolicy = FetchPolicy.NetworkFirst,
                )
            } returns queryData

            every {
                queryData.user_book_reads
            } returns listOf(readRow)

            every {
                readRow.id
            } returns 78

            every {
                readRow.started_at
            } returns null

            // ----- Act -----
            val result = dataSource.fetchLatestUnfinishedRead(userBookId = 5)

            // ----- Assert -----
            val read = result.shouldNotBeNull()
            read.id shouldBe 78
            read.startedAt shouldBe null
        }

        @Test
        fun `returns null when there is no unfinished read`() = runTest {
            // ----- Arrange -----
            val queryData = mockk<GetLatestUnfinishedReadQuery.Data>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetLatestUnfinishedReadQuery>(),
                    fetchPolicy = FetchPolicy.NetworkFirst,
                )
            } returns queryData

            every {
                queryData.user_book_reads
            } returns emptyList()

            // ----- Act -----
            val result = dataSource.fetchLatestUnfinishedRead(userBookId = 5)

            // ----- Assert -----
            result shouldBe null
        }
    }

    @Nested
    inner class FetchBooksByIds {
        @Test
        fun `returns empty list immediately when ids input is empty`() = runTest {
            // ----- Arrange -----
            // (no Apollo call expected — short-circuit path)

            // ----- Act -----
            val result = dataSource.fetchBooksByIds(ids = emptyList())

            // ----- Assert -----
            result shouldBe emptyList()

            coVerify(exactly = 0) {
                apolloClient.safeQuery(
                    query = any<GetBooksByIdsQuery>(),
                    fetchPolicy = any(),
                )
            }
        }

        @Test
        fun `returns mapped books for each entry returned by the query`() = runTest {
            // ----- Arrange -----
            val ids = listOf(1, 2)
            val expectedBook1 = stubBook(id = 1)
            val expectedBook2 = stubBook(id = 2)
            val queryData = mockk<GetBooksByIdsQuery.Data>()
            val bookEntry1 = mockk<GetBooksByIdsQuery.Data.Book>()
            val bookEntry2 = mockk<GetBooksByIdsQuery.Data.Book>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetBooksByIdsQuery>(),
                    fetchPolicy = any(),
                )
            } returns queryData

            every {
                queryData.books
            } returns listOf(bookEntry1, bookEntry2)

            every {
                with(GetBooksByIdsQuery.Data.Book.Companion) { bookEntry1.bookDetailFragment() }
            } returns mockk {
                every {
                    toBook()
                } returns expectedBook1
            }

            every {
                with(GetBooksByIdsQuery.Data.Book.Companion) { bookEntry2.bookDetailFragment() }
            } returns mockk {
                every {
                    toBook()
                } returns expectedBook2
            }

            // ----- Act -----
            val result = dataSource.fetchBooksByIds(ids = ids)

            // ----- Assert -----
            result shouldBe listOf(expectedBook1, expectedBook2)
        }

        @Test
        fun `filters out entries whose bookDetailFragment returns null`() = runTest {
            // ----- Arrange -----
            val ids = listOf(1, 2)
            val queryData = mockk<GetBooksByIdsQuery.Data>()
            val bookEntry = mockk<GetBooksByIdsQuery.Data.Book>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetBooksByIdsQuery>(),
                    fetchPolicy = any(),
                )
            } returns queryData

            every {
                queryData.books
            } returns listOf(bookEntry)

            every {
                with(GetBooksByIdsQuery.Data.Book.Companion) { bookEntry.bookDetailFragment() }
            } returns null

            // ----- Act -----
            val result = dataSource.fetchBooksByIds(ids = ids)

            // ----- Assert -----
            result shouldBe emptyList()
        }

        @Test
        fun `splits more than 200 ids into one request per 200 ids`() = runTest {
            // ----- Arrange -----
            val ids = (1..201).toList()
            val queryData = mockk<GetBooksByIdsQuery.Data>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetBooksByIdsQuery>(),
                    fetchPolicy = any(),
                )
            } returns queryData

            every {
                queryData.books
            } returns emptyList()

            // ----- Act -----
            dataSource.fetchBooksByIds(ids = ids)

            // ----- Assert -----
            coVerify(exactly = 1) {
                apolloClient.safeQuery(
                    query = match<GetBooksByIdsQuery> { it.ids == ids.take(200) },
                    fetchPolicy = any(),
                )
            }

            coVerify(exactly = 1) {
                apolloClient.safeQuery(
                    query = match<GetBooksByIdsQuery> { it.ids == listOf(201) },
                    fetchPolicy = any(),
                )
            }
        }

        @Test
        fun `concatenates the books of every batch in request order`() = runTest {
            // ----- Arrange -----
            val ids = (1..201).toList()
            val expectedBook1 = stubBook(id = 1)
            val expectedBook201 = stubBook(id = 201)
            val firstBatchData = mockk<GetBooksByIdsQuery.Data>()
            val secondBatchData = mockk<GetBooksByIdsQuery.Data>()
            val firstEntry = mockk<GetBooksByIdsQuery.Data.Book>()
            val secondEntry = mockk<GetBooksByIdsQuery.Data.Book>()

            coEvery {
                apolloClient.safeQuery(
                    query = match<GetBooksByIdsQuery> { it.ids.size == 200 },
                    fetchPolicy = any(),
                )
            } returns firstBatchData

            coEvery {
                apolloClient.safeQuery(
                    query = match<GetBooksByIdsQuery> { it.ids.size == 1 },
                    fetchPolicy = any(),
                )
            } returns secondBatchData

            every {
                firstBatchData.books
            } returns listOf(firstEntry)

            every {
                secondBatchData.books
            } returns listOf(secondEntry)

            every {
                with(GetBooksByIdsQuery.Data.Book.Companion) { firstEntry.bookDetailFragment() }
            } returns mockk {
                every {
                    toBook()
                } returns expectedBook1
            }

            every {
                with(GetBooksByIdsQuery.Data.Book.Companion) { secondEntry.bookDetailFragment() }
            } returns mockk {
                every {
                    toBook()
                } returns expectedBook201
            }

            // ----- Act -----
            val result = dataSource.fetchBooksByIds(ids = ids)

            // ----- Assert -----
            result shouldBe listOf(expectedBook1, expectedBook201)
        }
    }

    @Nested
    inner class GetEditionsByBookId {
        @Test
        fun `returns mapped editions for each edition entry returned by the query`() = runTest {
            // ----- Arrange -----
            val bookId = 5
            val expectedEdition = stubBookEdition(id = 10)
            val queryData = mockk<GetEditionsByBookIdQuery.Data>()
            val editionEntry = mockk<GetEditionsByBookIdQuery.Data.Edition>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetEditionsByBookIdQuery>(),
                    fetchPolicy = any(),
                )
            } returns queryData

            every {
                queryData.editions
            } returns listOf(editionEntry)

            every {
                with(GetEditionsByBookIdQuery.Data.Edition.Companion) {
                    editionEntry.editionDetailFragment()
                }
            } returns mockk {
                every {
                    toBookEdition()
                } returns expectedEdition
            }

            // ----- Act -----
            val result = dataSource.getEditionsByBookId(bookId = bookId)

            // ----- Assert -----
            result shouldBe listOf(expectedEdition)
        }

        @Test
        fun `filters out editions whose editionDetailFragment companion extension returns null`() = runTest {
            // ----- Arrange -----
            val bookId = 5
            val queryData = mockk<GetEditionsByBookIdQuery.Data>()
            val editionEntry = mockk<GetEditionsByBookIdQuery.Data.Edition>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetEditionsByBookIdQuery>(),
                    fetchPolicy = any(),
                )
            } returns queryData

            every {
                queryData.editions
            } returns listOf(editionEntry)

            every {
                with(GetEditionsByBookIdQuery.Data.Edition.Companion) {
                    editionEntry.editionDetailFragment()
                }
            } returns null

            // ----- Act -----
            val result = dataSource.getEditionsByBookId(bookId = bookId)

            // ----- Assert -----
            result shouldBe emptyList()
        }
    }

    @Nested
    inner class FetchEditionsByIds {
        @Test
        fun `returns empty list immediately when ids input is empty`() = runTest {
            // ----- Arrange -----
            // (no Apollo call expected — short-circuit path)

            // ----- Act -----
            val result = dataSource.fetchEditionsByIds(ids = emptyList())

            // ----- Assert -----
            result shouldBe emptyList()

            coVerify(exactly = 0) {
                apolloClient.safeQuery(
                    query = any<GetEditionsByIdsQuery>(),
                    fetchPolicy = any(),
                )
            }
        }

        @Test
        fun `returns mapped editions for each edition entry returned by the query`() = runTest {
            // ----- Arrange -----
            val ids = listOf(10, 20)
            val expectedEdition1 = stubBookEdition(id = 10)
            val expectedEdition2 = stubBookEdition(id = 20)
            val queryData = mockk<GetEditionsByIdsQuery.Data>()
            val editionEntry1 = mockk<GetEditionsByIdsQuery.Data.Edition>()
            val editionEntry2 = mockk<GetEditionsByIdsQuery.Data.Edition>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetEditionsByIdsQuery>(),
                    fetchPolicy = any(),
                )
            } returns queryData

            every {
                queryData.editions
            } returns listOf(editionEntry1, editionEntry2)

            every {
                with(GetEditionsByIdsQuery.Data.Edition.Companion) {
                    editionEntry1.editionDetailFragment()
                }
            } returns mockk {
                every {
                    toBookEdition()
                } returns expectedEdition1
            }

            every {
                with(GetEditionsByIdsQuery.Data.Edition.Companion) {
                    editionEntry2.editionDetailFragment()
                }
            } returns mockk {
                every {
                    toBookEdition()
                } returns expectedEdition2
            }

            // ----- Act -----
            val result = dataSource.fetchEditionsByIds(ids = ids)

            // ----- Assert -----
            result shouldBe listOf(expectedEdition1, expectedEdition2)
        }

        @Test
        fun `filters out entries whose editionDetailFragment companion extension returns null`() = runTest {
            // ----- Arrange -----
            val ids = listOf(10)
            val queryData = mockk<GetEditionsByIdsQuery.Data>()
            val editionEntry = mockk<GetEditionsByIdsQuery.Data.Edition>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetEditionsByIdsQuery>(),
                    fetchPolicy = any(),
                )
            } returns queryData

            every {
                queryData.editions
            } returns listOf(editionEntry)

            every {
                with(GetEditionsByIdsQuery.Data.Edition.Companion) {
                    editionEntry.editionDetailFragment()
                }
            } returns null

            // ----- Act -----
            val result = dataSource.fetchEditionsByIds(ids = ids)

            // ----- Assert -----
            result shouldBe emptyList()
        }

        @Test
        fun `splits more than 200 ids into one request per 200 ids`() = runTest {
            // ----- Arrange -----
            val ids = (1..201).toList()
            val queryData = mockk<GetEditionsByIdsQuery.Data>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetEditionsByIdsQuery>(),
                    fetchPolicy = any(),
                )
            } returns queryData

            every {
                queryData.editions
            } returns emptyList()

            // ----- Act -----
            dataSource.fetchEditionsByIds(ids = ids)

            // ----- Assert -----
            coVerify(exactly = 1) {
                apolloClient.safeQuery(
                    query = match<GetEditionsByIdsQuery> { it.ids == ids.take(200) },
                    fetchPolicy = any(),
                )
            }

            coVerify(exactly = 1) {
                apolloClient.safeQuery(
                    query = match<GetEditionsByIdsQuery> { it.ids == listOf(201) },
                    fetchPolicy = any(),
                )
            }
        }
    }

    @Nested
    inner class FetchTrendingBookIds {
        private fun trendingIdsData(ids: List<Int?>?): GetTrendingBookIdsQuery.Data {
            val trending = ids?.let { idsValue ->
                mockk<GetTrendingBookIdsQuery.Data.Books_trending> {
                    every {
                        this@mockk.ids
                    } returns idsValue
                }
            }

            return mockk {
                every {
                    books_trending
                } returns trending
            }
        }

        private fun stubTrendingIdsQuery(data: GetTrendingBookIdsQuery.Data) {
            coEvery {
                apolloClient.safeQuery(
                    query = match<Query<GetTrendingBookIdsQuery.Data>> { it is GetTrendingBookIdsQuery },
                    fetchPolicy = any(),
                )
            } returns data
        }

        @Test
        fun `returns an empty list when there is no trending set`() = runTest {
            // ----- Arrange -----
            stubTrendingIdsQuery(trendingIdsData(ids = null))

            // ----- Act -----
            val result = dataSource.fetchTrendingBookIds(period = TrendingPeriod.Week)

            // ----- Assert -----
            result shouldBe emptyList()
        }

        @Test
        fun `drops null ids while keeping the order of the rest`() = runTest {
            // ----- Arrange -----
            stubTrendingIdsQuery(trendingIdsData(ids = listOf(30, null, 10, null, 20)))

            // ----- Act -----
            val result = dataSource.fetchTrendingBookIds(period = TrendingPeriod.Week)

            // ----- Assert -----
            result shouldBe listOf(30, 10, 20)
        }

        @Test
        fun `sends the requested period as the query duration`() = runTest {
            // ----- Arrange -----
            val querySlot = slot<Query<GetTrendingBookIdsQuery.Data>>()

            coEvery {
                apolloClient.safeQuery(
                    query = capture(querySlot),
                    fetchPolicy = any(),
                )
            } returns trendingIdsData(ids = emptyList())

            // ----- Act -----
            dataSource.fetchTrendingBookIds(period = TrendingPeriod.ThreeMonths)

            // ----- Assert -----
            val query = querySlot.captured.shouldBeInstanceOf<GetTrendingBookIdsQuery>()
            query.duration shouldBe TrendingDuration.three_month
        }
    }

    @Nested
    inner class FetchSystemVibeRanking {
        private val details = SystemVibeDetails(
            title = "Recommendations",
            description = "Books picked for you based on your reading history.",
        )

        private fun vibeData(
            cachedBookIds: Any,
            booksGeneratedAt: String? = "2026-12-08T08:27:24.000000+00:00",
        ): GetSystemVibeBookIdsQuery.Data {
            val row = mockk<GetSystemVibeBookIdsQuery.Data.Vibe> {
                every {
                    cached_book_ids
                } returns cachedBookIds

                every {
                    books_generated_at
                } returns booksGeneratedAt

                every {
                    title
                } returns details.title

                every {
                    description
                } returns details.description
            }

            return mockk {
                every {
                    vibes
                } returns listOf(row)
            }
        }

        private fun noVibeData(): GetSystemVibeBookIdsQuery.Data = mockk {
            every {
                vibes
            } returns emptyList()
        }

        @BeforeEach
        fun setUpUser() {
            coEvery {
                userIdentityRepository.requireActiveUserId()
            } returns 42
        }

        @Test
        fun `returns Missing when the reader has no row for the vibe`() = runTest {
            // ----- Arrange -----
            coEvery {
                apolloClient.safeQuery(
                    query = match<Query<GetSystemVibeBookIdsQuery.Data>> { it is GetSystemVibeBookIdsQuery },
                    fetchPolicy = any(),
                )
            } returns noVibeData()

            // ----- Act -----
            val result = dataSource.fetchSystemVibeRanking(
                vibe = SystemVibe.Recommendations,
                limit = 10,
            )

            // ----- Assert -----
            result shouldBe SystemVibeRanking.Missing
        }

        @Test
        fun `returns Generating with the vibe's details while Hardcover has not generated the books yet`() = runTest {
            // ----- Arrange -----
            coEvery {
                apolloClient.safeQuery(
                    query = match<Query<GetSystemVibeBookIdsQuery.Data>> { it is GetSystemVibeBookIdsQuery },
                    fetchPolicy = any(),
                )
            } returns vibeData(
                cachedBookIds = emptyList<Int>(),
                booksGeneratedAt = null,
            )

            // ----- Act -----
            val result = dataSource.fetchSystemVibeRanking(
                vibe = SystemVibe.Recommendations,
                limit = 10,
            )

            // ----- Assert -----
            result shouldBe SystemVibeRanking.Generating(details = details)
        }

        @Test
        fun `returns the parsed ids capped at the limit with the vibe's details`() = runTest {
            // ----- Arrange -----
            coEvery {
                apolloClient.safeQuery(
                    query = match<Query<GetSystemVibeBookIdsQuery.Data>> { it is GetSystemVibeBookIdsQuery },
                    fetchPolicy = any(),
                )
            } returns vibeData(cachedBookIds = listOf(9, "8", 9, "x", 7))

            // ----- Act -----
            val result = dataSource.fetchSystemVibeRanking(
                vibe = SystemVibe.Recommendations,
                limit = 2,
            )

            // ----- Assert -----
            result shouldBe SystemVibeRanking.Ready(
                bookIds = listOf(9, 8),
                details = details,
            )
        }

        @Test
        fun `queries with the signed-in user id`() = runTest {
            // ----- Arrange -----
            val querySlot = slot<Query<GetSystemVibeBookIdsQuery.Data>>()

            coEvery {
                apolloClient.safeQuery(
                    query = capture(querySlot),
                    fetchPolicy = any(),
                )
            } returns noVibeData()

            // ----- Act -----
            dataSource.fetchSystemVibeRanking(
                vibe = SystemVibe.Recommendations,
                limit = 10,
            )

            // ----- Assert -----
            val query = querySlot.captured.shouldBeInstanceOf<GetSystemVibeBookIdsQuery>()
            query.userId shouldBe 42
        }

        @Test
        fun `throws when no user is signed in`() = runTest {
            // ----- Arrange -----
            coEvery {
                userIdentityRepository.requireActiveUserId()
            } throws NoUserIdFoundException()

            // ----- Act & Assert -----
            shouldThrow<NoUserIdFoundException> {
                dataSource.fetchSystemVibeRanking(
                    vibe = SystemVibe.Recommendations,
                    limit = 10,
                )
            }
        }
    }

    @Nested
    inner class EnsureSystemVibes {
        @Test
        fun `sends the ensure mutation`() = runTest {
            // ----- Arrange -----
            coEvery {
                apolloClient.safeMutation(mutation = any<EnsureSystemVibesMutation>())
            } returns mockk()

            // ----- Act -----
            dataSource.ensureSystemVibes()

            // ----- Assert -----
            coVerify(exactly = 1) {
                apolloClient.safeMutation(mutation = any<EnsureSystemVibesMutation>())
            }
        }
    }

    @Nested
    inner class MarkBookAsWantToRead {
        @Test
        fun `throws when mutation returns null insert_user_book wrapper`() = runTest {
            // ----- Arrange -----
            val mutationData = mockk<MarkBookAsWantToReadMutation.Data>()

            coEvery {
                apolloClient.safeMutation(mutation = any<MarkBookAsWantToReadMutation>())
            } returns mutationData

            every {
                mutationData.insert_user_book
            } returns null

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.markBookAsWantToRead(bookId = 5)
            }
        }

        @Test
        fun `returns mapped book when mutation succeeds`() = runTest {
            // ----- Arrange -----
            val expectedBook = stubBook()
            val mutationData = mockk<MarkBookAsWantToReadMutation.Data>()
            val insertUserBook = mockk<MarkBookAsWantToReadMutation.Data.Insert_user_book>()
            val userBookEntry = mockk<MarkBookAsWantToReadMutation.Data.Insert_user_book.User_book>()

            coEvery {
                apolloClient.safeMutation(mutation = any<MarkBookAsWantToReadMutation>())
            } returns mutationData

            every {
                mutationData.insert_user_book
            } returns insertUserBook

            every {
                insertUserBook.user_book
            } returns userBookEntry

            every {
                userBookEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            val result = dataSource.markBookAsWantToRead(bookId = 5)

            // ----- Assert -----
            result shouldBe expectedBook
        }

        @Test
        fun `sets edition_id to Optional presentIfNotNull when editionId is non-null`() = runTest {
            // ----- Arrange -----
            val bookId = 5
            val editionId = 42
            val expectedBook = stubBook()
            val mutationData = mockk<MarkBookAsWantToReadMutation.Data>()
            val insertUserBook = mockk<MarkBookAsWantToReadMutation.Data.Insert_user_book>()
            val userBookEntry = mockk<MarkBookAsWantToReadMutation.Data.Insert_user_book.User_book>()

            coEvery {
                apolloClient.safeMutation(mutation = any<MarkBookAsWantToReadMutation>())
            } returns mutationData

            every {
                mutationData.insert_user_book
            } returns insertUserBook

            every {
                insertUserBook.user_book
            } returns userBookEntry

            every {
                userBookEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            dataSource.markBookAsWantToRead(
                bookId = bookId,
                editionId = editionId,
            )

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<MarkBookAsWantToReadMutation> {
                        it.`object`.edition_id == Optional.presentIfNotNull(editionId)
                    },
                )
            }
        }

        @Test
        fun `sets edition_id to Optional Absent when editionId is null`() = runTest {
            // ----- Arrange -----
            val bookId = 5
            val expectedBook = stubBook()
            val mutationData = mockk<MarkBookAsWantToReadMutation.Data>()
            val insertUserBook = mockk<MarkBookAsWantToReadMutation.Data.Insert_user_book>()
            val userBookEntry = mockk<MarkBookAsWantToReadMutation.Data.Insert_user_book.User_book>()

            coEvery {
                apolloClient.safeMutation(mutation = any<MarkBookAsWantToReadMutation>())
            } returns mutationData

            every {
                mutationData.insert_user_book
            } returns insertUserBook

            every {
                insertUserBook.user_book
            } returns userBookEntry

            every {
                userBookEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            dataSource.markBookAsWantToRead(
                bookId = bookId,
                editionId = null,
            )

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<MarkBookAsWantToReadMutation> {
                        it.`object`.edition_id == Optional.Absent
                    },
                )
            }
        }
    }

    private fun stubUpdateUserBookStatus(result: Book = stubBook()) {
        val mutationData = mockk<UpdateUserBookStatusMutation.Data>()
        val updateUserBook = mockk<UpdateUserBookStatusMutation.Data.Update_user_book>()
        val userBookEntry = mockk<UpdateUserBookStatusMutation.Data.Update_user_book.User_book>()

        coEvery {
            apolloClient.safeMutation(mutation = any<UpdateUserBookStatusMutation>())
        } returns mutationData

        every {
            mutationData.update_user_book
        } returns updateUserBook

        every {
            updateUserBook.user_book
        } returns userBookEntry

        every {
            userBookEntry.toBook()
        } returns result
    }

    @Nested
    inner class MarkBookAsReading {
        @Test
        fun `returns mapped book when mutation succeeds`() = runTest {
            // ----- Arrange -----
            val userBook = stubUserBook(id = 7)
            val book = stubBook(userBook = userBook)
            val expectedBook = stubBook()
            val mutationData = mockk<UpdateUserBookStatusMutation.Data>()
            val updateUserBook = mockk<UpdateUserBookStatusMutation.Data.Update_user_book>()
            val userBookEntry = mockk<UpdateUserBookStatusMutation.Data.Update_user_book.User_book>()

            every {
                book.currentEdition
            } returns stubBookEdition()

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateUserBookStatusMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book
            } returns updateUserBook

            every {
                updateUserBook.user_book
            } returns userBookEntry

            every {
                userBookEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            val result = dataSource.markBookAsReading(book = book)

            // ----- Assert -----
            result shouldBe expectedBook
        }

        @Test
        fun `creates a new user_book via insert_user_book when book has no userBook`() = runTest {
            // ----- Arrange -----
            val book = stubBook(userBook = null)
            val expectedBook = stubBook()
            val mutationData = mockk<InsertUserBookWithStatusMutation.Data>()
            val insertUserBook = mockk<InsertUserBookWithStatusMutation.Data.Insert_user_book>()
            val userBookEntry = mockk<InsertUserBookWithStatusMutation.Data.Insert_user_book.User_book>()

            coEvery {
                apolloClient.safeMutation(mutation = any<InsertUserBookWithStatusMutation>())
            } returns mutationData

            every {
                mutationData.insert_user_book
            } returns insertUserBook

            every {
                insertUserBook.user_book
            } returns userBookEntry

            every {
                userBookEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            val result = dataSource.markBookAsReading(book = book)

            // ----- Assert -----
            result shouldBe expectedBook
        }

        @Test
        fun `throws when insert mutation returns null insert_user_book wrapper`() = runTest {
            // ----- Arrange -----
            val book = stubBook(userBook = null)
            val mutationData = mockk<InsertUserBookWithStatusMutation.Data>()

            coEvery {
                apolloClient.safeMutation(mutation = any<InsertUserBookWithStatusMutation>())
            } returns mutationData

            every {
                mutationData.insert_user_book
            } returns null

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.markBookAsReading(book = book)
            }
        }

        @Test
        fun `inserts with CURRENTLY_READING status and a user_date when book has no userBook`() = runTest {
            // ----- Arrange -----
            val book = stubBook(userBook = null)
            val expectedBook = stubBook()
            val mutationData = mockk<InsertUserBookWithStatusMutation.Data>()
            val insertUserBook = mockk<InsertUserBookWithStatusMutation.Data.Insert_user_book>()
            val userBookEntry = mockk<InsertUserBookWithStatusMutation.Data.Insert_user_book.User_book>()

            coEvery {
                apolloClient.safeMutation(mutation = any<InsertUserBookWithStatusMutation>())
            } returns mutationData

            every {
                mutationData.insert_user_book
            } returns insertUserBook

            every {
                insertUserBook.user_book
            } returns userBookEntry

            every {
                userBookEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            dataSource.markBookAsReading(book = book)

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<InsertUserBookWithStatusMutation> {
                        it.userBookCreateInput.status_id == Optional.present(UserBookStatus.CURRENTLY_READING.code) &&
                            it.userBookCreateInput.user_date != Optional.Absent
                    },
                )
            }
        }

        @Test
        fun `sets edition_id to Optional presentIfNotNull when editionId is non-null and book has no userBook`() = runTest {
            // ----- Arrange -----
            val book = stubBook(userBook = null)
            val editionId = 42
            val expectedBook = stubBook()
            val mutationData = mockk<InsertUserBookWithStatusMutation.Data>()
            val insertUserBook = mockk<InsertUserBookWithStatusMutation.Data.Insert_user_book>()

            val userBookEntry =
                mockk<InsertUserBookWithStatusMutation.Data.Insert_user_book.User_book>()

            coEvery {
                apolloClient.safeMutation(mutation = any<InsertUserBookWithStatusMutation>())
            } returns mutationData

            every {
                mutationData.insert_user_book
            } returns insertUserBook

            every {
                insertUserBook.user_book
            } returns userBookEntry

            every {
                userBookEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            dataSource.markBookAsReading(
                book = book,
                editionId = editionId,
            )

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<InsertUserBookWithStatusMutation> {
                        it.userBookCreateInput.edition_id == Optional.presentIfNotNull(editionId)
                    },
                )
            }
        }

        @Test
        fun `updates an existing user_book with CURRENTLY_READING status and a user_date`() = runTest {
            // ----- Arrange -----
            val userBook = stubUserBook(id = 7)
            val book = stubBook(userBook = userBook)

            every {
                book.currentEdition
            } returns stubBookEdition()

            stubUpdateUserBookStatus()

            // ----- Act -----
            dataSource.markBookAsReading(book = book)

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<UpdateUserBookStatusMutation> {
                        it.id == 7 &&
                            it.`object`.status_id == Optional.present(UserBookStatus.CURRENTLY_READING.code) &&
                            it.`object`.user_date != Optional.Absent
                    },
                )
            }
        }

        @Test
        fun `update path sends the passed editionId rather than the book's current edition`() = runTest {
            // ----- Arrange -----
            val userBook = stubUserBook(id = 7)
            val book = stubBook(userBook = userBook)
            val editionId = 42

            every {
                book.currentEdition
            } returns stubBookEdition(id = 10)

            stubUpdateUserBookStatus()

            // ----- Act -----
            dataSource.markBookAsReading(
                book = book,
                editionId = editionId,
            )

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<UpdateUserBookStatusMutation> {
                        it.`object`.edition_id == Optional.presentIfNotNull(editionId)
                    },
                )
            }
        }

        @Test
        fun `throws when mutation returns null update_user_book wrapper`() = runTest {
            // ----- Arrange -----
            val userBook = stubUserBook(id = 7)
            val book = stubBook(userBook = userBook)
            val mutationData = mockk<UpdateUserBookStatusMutation.Data>()

            every {
                book.currentEdition
            } returns stubBookEdition()

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateUserBookStatusMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book
            } returns null

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.markBookAsReading(book = book)
            }
        }
    }

    @Nested
    inner class MarkBookAsPaused {
        @Test
        fun `updates an existing user_book with PAUSED status and a user_date`() = runTest {
            // ----- Arrange -----
            val userBook = stubUserBook(id = 7)
            val book = stubBook(userBook = userBook)
            val expectedBook = stubBook()

            every {
                book.currentEdition
            } returns stubBookEdition()

            stubUpdateUserBookStatus(result = expectedBook)

            // ----- Act -----
            val result = dataSource.markBookAsPaused(book = book)

            // ----- Assert -----
            result shouldBe expectedBook

            coVerify {
                apolloClient.safeMutation(
                    mutation = match<UpdateUserBookStatusMutation> {
                        it.id == 7 &&
                            it.`object`.status_id == Optional.present(UserBookStatus.PAUSED.code) &&
                            it.`object`.user_date != Optional.Absent
                    },
                )
            }
        }

        @Test
        fun `inserts with PAUSED status and a user_date when book has no userBook`() = runTest {
            // ----- Arrange -----
            val bookId = 5

            val book = stubBook(
                id = bookId,
                userBook = null,
            )

            val expectedBook = stubBook()
            val mutationData = mockk<InsertUserBookWithStatusMutation.Data>()
            val insertUserBook = mockk<InsertUserBookWithStatusMutation.Data.Insert_user_book>()
            val userBookEntry = mockk<InsertUserBookWithStatusMutation.Data.Insert_user_book.User_book>()

            coEvery {
                apolloClient.safeMutation(mutation = any<InsertUserBookWithStatusMutation>())
            } returns mutationData

            every {
                mutationData.insert_user_book
            } returns insertUserBook

            every {
                insertUserBook.user_book
            } returns userBookEntry

            every {
                userBookEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            val result = dataSource.markBookAsPaused(book = book)

            // ----- Assert -----
            result shouldBe expectedBook

            coVerify {
                apolloClient.safeMutation(
                    mutation = match<InsertUserBookWithStatusMutation> {
                        it.userBookCreateInput.book_id == bookId &&
                            it.userBookCreateInput.status_id == Optional.present(UserBookStatus.PAUSED.code) &&
                            it.userBookCreateInput.user_date != Optional.Absent
                    },
                )
            }
        }

        @Test
        fun `passes the editionId to the insert when book has no userBook`() = runTest {
            // ----- Arrange -----
            val book = stubBook(userBook = null)
            val editionId = 42
            val mutationData = mockk<InsertUserBookWithStatusMutation.Data>()
            val insertUserBook = mockk<InsertUserBookWithStatusMutation.Data.Insert_user_book>()
            val userBookEntry = mockk<InsertUserBookWithStatusMutation.Data.Insert_user_book.User_book>()

            coEvery {
                apolloClient.safeMutation(mutation = any<InsertUserBookWithStatusMutation>())
            } returns mutationData

            every {
                mutationData.insert_user_book
            } returns insertUserBook

            every {
                insertUserBook.user_book
            } returns userBookEntry

            every {
                userBookEntry.toBook()
            } returns stubBook()

            // ----- Act -----
            dataSource.markBookAsPaused(
                book = book,
                editionId = editionId,
            )

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<InsertUserBookWithStatusMutation> {
                        it.userBookCreateInput.edition_id == Optional.presentIfNotNull(editionId)
                    },
                )
            }
        }

        @Test
        fun `throws when update mutation returns null update_user_book wrapper`() = runTest {
            // ----- Arrange -----
            val book = stubBook(userBook = stubUserBook(id = 7))
            val mutationData = mockk<UpdateUserBookStatusMutation.Data>()

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateUserBookStatusMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book
            } returns null

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.markBookAsPaused(book = book)
            }
        }

        @Test
        fun `throws when insert mutation returns null insert_user_book wrapper`() = runTest {
            // ----- Arrange -----
            val book = stubBook(userBook = null)
            val mutationData = mockk<InsertUserBookWithStatusMutation.Data>()

            coEvery {
                apolloClient.safeMutation(mutation = any<InsertUserBookWithStatusMutation>())
            } returns mutationData

            every {
                mutationData.insert_user_book
            } returns null

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.markBookAsPaused(book = book)
            }
        }
    }

    @Nested
    inner class UpdateBookRating {
        @Test
        fun `returns the mapped book and issues UpdateUserBookRatingMutation for the user book id`() = runTest {
            // ----- Arrange -----
            val userBookId = 42
            val userBook = stubUserBook(id = userBookId)
            val expectedBook = stubBook()
            val mutationData = mockk<UpdateUserBookRatingMutation.Data>()
            val updateUserBook = mockk<UpdateUserBookRatingMutation.Data.Update_user_book>()
            val userBookEntry = mockk<UpdateUserBookRatingMutation.Data.Update_user_book.User_book>()

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateUserBookRatingMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book
            } returns updateUserBook

            every {
                updateUserBook.user_book
            } returns userBookEntry

            every {
                userBookEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            val result = dataSource.updateBookRating(
                userBook = userBook,
                rating = 4.5,
            )

            // ----- Assert -----
            result shouldBe expectedBook

            coVerify {
                apolloClient.safeMutation(
                    mutation = match<UpdateUserBookRatingMutation> { it.id == userBookId },
                )
            }
        }

        @Test
        fun `throws when mutation returns null update_user_book wrapper`() = runTest {
            // ----- Arrange -----
            val userBook = stubUserBook(id = 7)
            val mutationData = mockk<UpdateUserBookRatingMutation.Data>()

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateUserBookRatingMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book
            } returns null

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.updateBookRating(
                    userBook = userBook,
                    rating = 4.5,
                )
            }
        }
    }

    @Nested
    inner class RemoveBookFromLibrary {
        @Test
        fun `calls safeMutation with the user book id from the given book`() = runTest {
            // ----- Arrange -----
            val userBookId = 99
            val userBook = stubUserBook(id = userBookId)
            val book = stubBook(userBook = userBook)
            val mutationData = mockk<RemoveUserBookMutation.Data>()

            coEvery {
                apolloClient.safeMutation(mutation = any<RemoveUserBookMutation>())
            } returns mutationData

            // ----- Act -----
            dataSource.removeBookFromLibrary(book = book)

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(mutation = RemoveUserBookMutation(id = userBookId))
            }
        }

        @Test
        fun `throws when book has no userBook`() = runTest {
            // ----- Arrange -----
            val book = stubBook(userBook = null)

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.removeBookFromLibrary(book = book)
            }
        }
    }

    @Nested
    inner class InitializeBooks {
        @Test
        fun `returns mapped books for each user_book entry returned by the query`() = runTest {
            // ----- Arrange -----
            val userId = 1
            val expectedBook = stubBook()
            stubUserBookEntries(entries = listOf(stubUserBookEntry(book = expectedBook)))

            // ----- Act -----
            val result = dataSource.initializeBooks(userId = userId)

            // ----- Assert -----
            result.books shouldBe listOf(expectedBook)
        }

        @Test
        fun `throws when me list is empty`() = runTest {
            // ----- Arrange -----
            val queryData = mockk<GetUserBooksQuery.Data>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetUserBooksQuery>(),
                    fetchPolicy = any(),
                )
            } returns queryData

            every {
                queryData.me
            } returns emptyList()

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.initializeBooks(userId = 1)
            }
        }

        @Test
        fun `filters out entries whose toBook maps to null`() = runTest {
            // ----- Arrange -----
            val userId = 1
            stubUserBookEntries(entries = listOf(stubUserBookEntry(book = null)))

            // ----- Act -----
            val result = dataSource.initializeBooks(userId = userId)

            // ----- Assert -----
            result.books shouldBe emptyList()
        }

        @Test
        fun `skips GetBooksByIdsQuery call when no user book has a differing canonicalId`() = runTest {
            // ----- Arrange -----
            val userId = 1

            val bookWithoutCanonical = stubBook(
                id = 10,
                canonicalId = null,
            )

            stubUserBookEntries(entries = listOf(stubUserBookEntry(book = bookWithoutCanonical)))

            // ----- Act -----
            val result = dataSource.initializeBooks(userId = userId)

            // ----- Assert -----
            result.books shouldBe listOf(bookWithoutCanonical)

            coVerify(exactly = 0) {
                apolloClient.safeQuery(
                    query = match<Query<GetBooksByIdsQuery.Data>> { it is GetBooksByIdsQuery },
                    fetchPolicy = any(),
                )
            }
        }

        @Test
        fun `points a merged book's editions and default edition at the canonical book id`() = runTest {
            // ----- Arrange -----
            fun edition(id: Int) = BookEdition(
                id = id,
                canonicalId = null,
                bookId = 10,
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
            )

            val original = baseBook.copy(
                id = 10,
                canonicalId = 20,
                editions = listOf(edition(id = 1), edition(id = 2)),
                defaultEdition = edition(id = 1),
            )

            val canonical = baseBook.copy(
                id = 20,
                userBook = null,
            )

            stubUserBooksQuery(userBooks = listOf(original))
            stubCanonicalBooksQuery(canonicalBooks = listOf(canonical))

            // ----- Act -----
            val result = dataSource.initializeBooks(userId = 1).books.single()

            // ----- Assert -----
            result.editions.map { it.bookId } shouldBe listOf(20, 20)
            result.defaultEdition?.bookId shouldBe 20
        }

        @Test
        fun `replaces a merged book's metadata with the canonical book's and keeps the user's own data`() = runTest {
            // ----- Arrange -----
            val original = baseBook.copy(
                id = 10,
                canonicalId = 20,
                bookTitle = "Original Title",
                ratingsCount = 5,
            )

            val canonical = baseBook.copy(
                id = 20,
                bookTitle = "Canonical Title",
                rating = 4.5,
                description = "Canonical description",
                releaseYear = 2020,
                coverUrl = "https://covers.example.com/canonical.jpg",
                authors = listOf(
                    Author(
                        id = 2,
                        name = "Canonical Author",
                    ),
                ),
                nonPrimaryAuthorIds = setOf(2),
                usersCount = 500,
                ratingsCount = 999,
                positionsInSeries = listOf(1.0),
                isCompilation = true,
                userBook = null,
            )

            stubUserBooksQuery(userBooks = listOf(original))
            stubCanonicalBooksQuery(canonicalBooks = listOf(canonical))

            // ----- Act -----
            val result = dataSource.initializeBooks(userId = 1).books.single()

            // ----- Assert -----
            result.id shouldBe canonical.id
            result.canonicalId shouldBe null
            result.bookTitle shouldBe canonical.bookTitle
            result.rating shouldBe canonical.rating
            result.description shouldBe canonical.description
            result.releaseYear shouldBe canonical.releaseYear
            result.coverUrl shouldBe canonical.coverUrl
            result.authors shouldBe canonical.authors
            result.nonPrimaryAuthorIds shouldBe canonical.nonPrimaryAuthorIds
            result.usersCount shouldBe canonical.usersCount
            result.ratingsCount shouldBe canonical.ratingsCount
            result.positionsInSeries shouldBe canonical.positionsInSeries
            result.isCompilation shouldBe canonical.isCompilation
            result.userBook shouldBe original.userBook
        }

        @Test
        fun `fetches the distinct canonical ids in one batch and merges only the books that have one`() = runTest {
            // ----- Arrange -----
            val first = baseBook.copy(
                id = 10,
                canonicalId = 20,
                userBook = baseBook.userBook?.copy(id = 10),
            )

            val plain = baseBook.copy(
                id = 11,
                canonicalId = null,
                userBook = baseBook.userBook?.copy(id = 11),
            )

            val second = baseBook.copy(
                id = 12,
                canonicalId = 20,
                userBook = baseBook.userBook?.copy(id = 12),
            )

            val third = baseBook.copy(
                id = 13,
                canonicalId = 30,
                userBook = baseBook.userBook?.copy(id = 13),
            )

            val canonical20 = baseBook.copy(id = 20)
            val canonical30 = baseBook.copy(id = 30)

            stubUserBooksQuery(userBooks = listOf(first, plain, second, third))
            stubCanonicalBooksQuery(canonicalBooks = listOf(canonical20, canonical30))

            // ----- Act -----
            val result = dataSource.initializeBooks(userId = 1)

            // ----- Assert -----
            result.books.map { it.id } shouldBe listOf(20, 11, 20, 30)

            coVerify(exactly = 1) {
                apolloClient.safeQuery(
                    query = match<Query<GetBooksByIdsQuery.Data>> {
                        it is GetBooksByIdsQuery && it.ids == listOf(20, 30)
                    },
                    fetchPolicy = any(),
                )
            }
        }

        @Test
        fun `keeps the pre-merge book when its canonical is missing from the response`() = runTest {
            // ----- Arrange -----
            val book = baseBook.copy(
                id = 10,
                canonicalId = 20,
            )

            stubUserBooksQuery(userBooks = listOf(book))
            stubCanonicalBooksQuery(canonicalBooks = emptyList())

            // ----- Act -----
            val result = dataSource.initializeBooks(userId = 1)

            // ----- Assert -----
            result.books shouldBe listOf(book)
        }

        @Test
        fun `maps each book's taggings by category, name and spoiler flag, keyed by book id`() = runTest {
            // ----- Arrange -----
            val first = baseBook.copy(id = 10)
            val second = baseBook.copy(id = 11)

            stubUserBookEntries(
                entries = listOf(
                    stubUserBookEntry(
                        book = first,
                        taggings = listOf(
                            tagging(
                                name = "Cozy",
                                category = "Mood",
                            ),
                            tagging(
                                name = "Violence",
                                category = "Content Warning",
                                spoiler = true,
                            ),
                        ),
                    ),
                    stubUserBookEntry(
                        book = second,
                        taggings = listOf(
                            tagging(
                                name = "Fantasy",
                                category = "Genre",
                            ),
                        ),
                    ),
                ),
            )

            // ----- Act -----
            val result = dataSource.initializeBooks(userId = 1)

            // ----- Assert -----
            result.userTagsByBookId.keys shouldBe setOf(10, 11)

            result.userTagsByBookId[10].shouldNotBeNull().map { tag ->
                Triple(
                    tag.category,
                    tag.name,
                    tag.spoiler,
                )
            } shouldBe listOf(
                Triple(
                    TagCategory.MOOD,
                    "Cozy",
                    false,
                ),
                Triple(
                    TagCategory.CONTENT_WARNING,
                    "Violence",
                    true,
                ),
            )

            result.userTagsByBookId[11].shouldNotBeNull().map { tag ->
                Triple(
                    tag.category,
                    tag.name,
                    tag.spoiler,
                )
            } shouldBe listOf(
                Triple(
                    TagCategory.GENRE,
                    "Fantasy",
                    false,
                ),
            )
        }

        @Test
        fun `maps a book without taggings to an empty list`() = runTest {
            // ----- Arrange -----
            val untagged = baseBook.copy(id = 10)

            stubUserBooksQuery(userBooks = listOf(untagged))

            // ----- Act -----
            val result = dataSource.initializeBooks(userId = 1)

            // ----- Assert -----
            result.userTagsByBookId shouldBe mapOf(10 to emptyList())
        }

        @Test
        fun `a merged book takes the canonical book's taggings under the canonical id`() = runTest {
            // ----- Arrange -----
            val original = baseBook.copy(
                id = 10,
                canonicalId = 20,
            )

            val canonical = baseBook.copy(id = 20)

            stubUserBookEntries(
                entries = listOf(
                    stubUserBookEntry(
                        book = original,
                        taggings = listOf(
                            tagging(
                                name = "Own copy tag",
                                category = "Tag",
                            ),
                        ),
                        canonicalTaggings = listOf(
                            canonicalTagging(
                                name = "Slow burn",
                                category = "Mood",
                                spoiler = true,
                            ),
                        ),
                    ),
                ),
            )

            stubCanonicalBooksQuery(canonicalBooks = listOf(canonical))

            // ----- Act -----
            val result = dataSource.initializeBooks(userId = 1)

            // ----- Assert -----
            result.userTagsByBookId.keys shouldBe setOf(20)

            result.userTagsByBookId[20].shouldNotBeNull().map { tag ->
                Triple(
                    tag.category,
                    tag.name,
                    tag.spoiler,
                )
            } shouldBe listOf(
                Triple(
                    TagCategory.MOOD,
                    "Slow burn",
                    true,
                ),
            )
        }

        @Test
        fun `a book whose canonical is missing from the response keeps its own taggings`() = runTest {
            // ----- Arrange -----
            val book = baseBook.copy(
                id = 10,
                canonicalId = 20,
            )

            stubUserBookEntries(
                entries = listOf(
                    stubUserBookEntry(
                        book = book,
                        taggings = listOf(
                            tagging(
                                name = "Own copy tag",
                                category = "Tag",
                            ),
                        ),
                        canonicalTaggings = listOf(
                            canonicalTagging(
                                name = "Slow burn",
                                category = "Mood",
                            ),
                        ),
                    ),
                ),
            )

            stubCanonicalBooksQuery(canonicalBooks = emptyList())

            // ----- Act -----
            val result = dataSource.initializeBooks(userId = 1)

            // ----- Assert -----
            result.userTagsByBookId[10].shouldNotBeNull().map { it.name } shouldBe listOf("Own copy tag")
        }

        @Test
        fun `returns the rows of every page when the library spans several pages`() = runTest {
            // ----- Arrange -----
            val firstPage = userBooksWithIds(ids = 1..50)
            val secondPage = userBooksWithIds(ids = 51..100)
            val lastPage = userBooksWithIds(ids = 101..120)

            stubUserBooksPage(
                offset = 0,
                books = firstPage,
                total = 120,
            )

            stubUserBooksPage(
                offset = 50,
                books = secondPage,
                total = 120,
            )

            stubUserBooksPage(
                offset = 100,
                books = lastPage,
                total = 120,
            )

            // ----- Act -----
            val result = dataSource.initializeBooks(userId = 1)

            // ----- Assert -----
            result.books.map { it.userBook?.id } shouldBe (1..120).toList()
        }

        @Test
        fun `throws when a later page has no me instead of treating it as the end`() = runTest {
            // ----- Arrange -----
            stubUserBooksPage(
                offset = 0,
                books = userBooksWithIds(ids = 1..50),
                total = 120,
            )

            val emptyMeData = mockk<GetUserBooksQuery.Data> {
                every {
                    me
                } returns emptyList()
            }

            coEvery {
                apolloClient.safeQuery(
                    query = match<Query<GetUserBooksQuery.Data>> { it is GetUserBooksQuery && it.offset == 50 },
                    fetchPolicy = any(),
                )
            } returns emptyMeData

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.initializeBooks(userId = 1)
            }
        }

        @Test
        fun `keeps one row when the same user book id appears on two pages`() = runTest {
            // ----- Arrange -----
            val firstPage = userBooksWithIds(ids = 1..50)
            val secondPage = userBooksWithIds(ids = 50..60)

            stubUserBooksPage(
                offset = 0,
                books = firstPage,
                total = 60,
            )

            stubUserBooksPage(
                offset = 50,
                books = secondPage,
                total = 60,
            )

            // ----- Act -----
            val result = dataSource.initializeBooks(userId = 1)

            // ----- Assert -----
            result.books.map { it.userBook?.id } shouldBe (1..60).toList()
        }

        private fun userBooksWithIds(ids: IntRange): List<Book> = ids.map { id ->
            baseBook.copy(
                id = id,
                canonicalId = null,
                userBook = baseBook.userBook?.copy(id = id),
            )
        }

        private fun stubUserBooksPage(
            offset: Int,
            books: List<Book>,
            total: Int,
        ) {
            val entries = books.map { book ->
                stubUserBookEntry(book = book).also { entry ->
                    every {
                        entry.id
                    } returns checkNotNull(book.userBook?.id)
                }
            }

            val meEntry = mockk<GetUserBooksQuery.Data.Me> {
                every {
                    user_books
                } returns entries

                every {
                    this@mockk.total
                } returns totalOf(count = total)
            }

            val queryData = mockk<GetUserBooksQuery.Data> {
                every {
                    me
                } returns listOf(meEntry)
            }

            coEvery {
                apolloClient.safeQuery(
                    query = match<Query<GetUserBooksQuery.Data>> { it is GetUserBooksQuery && it.offset == offset },
                    fetchPolicy = any(),
                )
            } returns queryData
        }

        private fun stubUserBooksQuery(userBooks: List<Book>) {
            stubUserBookEntries(entries = userBooks.map { stubUserBookEntry(book = it) })
        }

        private fun stubUserBookEntry(
            book: Book?,
            taggings: List<GetUserBooksQuery.Data.Me.User_book.Book.Tagging> = emptyList(),
            canonicalTaggings: List<GetUserBooksQuery.Data.Me.User_book.Book.Canonical.Tagging>? = null,
        ): GetUserBooksQuery.Data.Me.User_book {
            val canonicalEntry: GetUserBooksQuery.Data.Me.User_book.Book.Canonical? = canonicalTaggings?.let {
                GetUserBooksQuery.Data.Me.User_book.Book.Canonical(
                    __typename = "books",
                    id = book?.canonicalId ?: 0,
                    taggings = it,
                )
            }

            val bookEntry = mockk<GetUserBooksQuery.Data.Me.User_book.Book> {
                every {
                    this@mockk.taggings
                } returns taggings

                every {
                    canonical
                } returns canonicalEntry
            }

            return mockk {
                every {
                    toBook()
                } returns book

                every {
                    this@mockk.book
                } returns bookEntry
            }
        }

        private fun stubUserBookEntries(entries: List<GetUserBooksQuery.Data.Me.User_book>) {
            val queryData = mockk<GetUserBooksQuery.Data>()
            val meEntry = mockk<GetUserBooksQuery.Data.Me>()

            coEvery {
                apolloClient.safeQuery(
                    query = match<Query<GetUserBooksQuery.Data>> { it is GetUserBooksQuery },
                    fetchPolicy = any(),
                )
            } returns queryData

            every {
                queryData.me
            } returns listOf(meEntry)

            entries.forEachIndexed { index, entry ->
                every {
                    entry.id
                } returns index
            }

            every {
                meEntry.user_books
            } returns entries

            every {
                meEntry.total
            } returns totalOf(count = entries.size)
        }

        private fun totalOf(count: Int): GetUserBooksQuery.Data.Me.Total = GetUserBooksQuery.Data.Me.Total(
            __typename = "user_books_aggregate",
            aggregate = GetUserBooksQuery.Data.Me.Total.Aggregate(
                __typename = "user_books_aggregate_fields",
                count = count,
            ),
        )

        private fun tagging(
            name: String,
            category: String?,
            spoiler: Boolean = false,
        ): GetUserBooksQuery.Data.Me.User_book.Book.Tagging = GetUserBooksQuery.Data.Me.User_book.Book.Tagging(
            __typename = "taggings",
            id = 1L,
            spoiler = spoiler,
            tag = GetUserBooksQuery.Data.Me.User_book.Book.Tagging.Tag(
                __typename = "tags",
                id = 1L,
                tag = name,
                count = 9,
                tag_category = GetUserBooksQuery.Data.Me.User_book.Book.Tagging.Tag.Tag_category(
                    __typename = "tag_categories",
                    category = category,
                ),
            ),
        )

        private fun canonicalTagging(
            name: String,
            category: String?,
            spoiler: Boolean = false,
        ): GetUserBooksQuery.Data.Me.User_book.Book.Canonical.Tagging = GetUserBooksQuery.Data.Me.User_book.Book.Canonical.Tagging(
            __typename = "taggings",
            id = 1L,
            spoiler = spoiler,
            tag = GetUserBooksQuery.Data.Me.User_book.Book.Canonical.Tagging.Tag(
                __typename = "tags",
                id = 1L,
                tag = name,
                count = 9,
                tag_category = GetUserBooksQuery.Data.Me.User_book.Book.Canonical.Tagging.Tag.Tag_category(
                    __typename = "tag_categories",
                    category = category,
                ),
            ),
        )

        private fun stubCanonicalBooksQuery(canonicalBooks: List<Book>) {
            val queryData = mockk<GetBooksByIdsQuery.Data>()

            val entries = canonicalBooks.map { canonical ->
                mockk<GetBooksByIdsQuery.Data.Book>().also { entry ->
                    every {
                        with(GetBooksByIdsQuery.Data.Book.Companion) { entry.bookDetailFragment() }
                    } returns mockk {
                        every {
                            toBook()
                        } returns canonical
                    }
                }
            }

            coEvery {
                apolloClient.safeQuery(
                    query = match<Query<GetBooksByIdsQuery.Data>> { it is GetBooksByIdsQuery },
                    fetchPolicy = any(),
                )
            } returns queryData

            every {
                queryData.books
            } returns entries
        }
    }

    @Nested
    inner class FetchExistingUserBookIds {
        @Test
        fun `splits the ids into requests of 200 and returns the union of the ids found`() = runTest {
            // ----- Arrange -----
            val ids = (1..450).toList()

            stubIdsLookup(
                requested = ids.subList(
                    0,
                    200,
                ),
                found = listOf(1, 200),
            )

            stubIdsLookup(
                requested = ids.subList(
                    200,
                    400,
                ),
                found = listOf(201),
            )

            stubIdsLookup(
                requested = ids.subList(
                    400,
                    450,
                ),
                found = listOf(450),
            )

            // ----- Act -----
            val result = dataSource.fetchExistingUserBookIds(ids = ids)

            // ----- Assert -----
            result shouldBe setOf(1, 200, 201, 450)
        }

        @Test
        fun `throws when the lookup has no me`() = runTest {
            // ----- Arrange -----
            val queryData = mockk<GetUserBookIdsByIdsQuery.Data> {
                every {
                    me
                } returns emptyList()
            }

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetUserBookIdsByIdsQuery>(),
                    fetchPolicy = any(),
                )
            } returns queryData

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.fetchExistingUserBookIds(ids = listOf(1, 2))
            }
        }

        private fun stubIdsLookup(
            requested: List<Int>,
            found: List<Int>,
        ) {
            val entries = found.map { id ->
                mockk<GetUserBookIdsByIdsQuery.Data.Me.User_book> {
                    every {
                        this@mockk.id
                    } returns id
                }
            }

            val meEntry = mockk<GetUserBookIdsByIdsQuery.Data.Me> {
                every {
                    user_books
                } returns entries
            }

            val queryData = mockk<GetUserBookIdsByIdsQuery.Data> {
                every {
                    me
                } returns listOf(meEntry)
            }

            coEvery {
                apolloClient.safeQuery(
                    query = match<Query<GetUserBookIdsByIdsQuery.Data>> {
                        it is GetUserBookIdsByIdsQuery && it.ids == requested
                    },
                    fetchPolicy = any(),
                )
            } returns queryData
        }
    }

    @Nested
    inner class UpdateBookProgress {
        @Test
        fun `throws when book has no userBook`() = runTest {
            // ----- Arrange -----
            val book = stubBook(
                userBook = null,
                currentRead = stubUserBookRead(),
            )

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.updateBookProgress(
                    book = book,
                    newPage = 50,
                )
            }
        }

        @Test
        fun `throws when book has no current read`() = runTest {
            // ----- Arrange -----
            val userBook = stubUserBook(id = 3)

            val book = stubBook(
                userBook = userBook,
                currentRead = null,
            )

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.updateBookProgress(
                    book = book,
                    newPage = 50,
                )
            }
        }

        @Test
        fun `throws UnexpectedApiException carrying the server message when the payload has an error`() = runTest {
            // ----- Arrange -----
            val userBook = stubUserBook(id = 3)

            val book = stubBook(
                userBook = userBook,
                currentRead = stubUserBookRead(id = 5),
            )

            val mutationData = mockk<UpdateReadingProgressMutation.Data>()
            val updateUserBookRead = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read>()

            every {
                userBook.editionId
            } returns 10

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateReadingProgressMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book_read
            } returns updateUserBookRead

            every {
                updateUserBookRead.error
            } returns "read is locked"

            // ----- Act & Assert -----
            val thrown = shouldThrow<UnexpectedApiException> {
                dataSource.updateBookProgress(
                    book = book,
                    newPage = 50,
                )
            }

            thrown.message.shouldNotBeNull() shouldContain "read is locked"
        }

        @Test
        fun `throws when mutation returns null userBookRead fragment`() = runTest {
            // ----- Arrange -----
            val userBook = stubUserBook(id = 3)
            val userBookRead = stubUserBookRead(id = 5)

            val book = stubBook(
                userBook = userBook,
                currentRead = userBookRead,
            )

            val mutationData = mockk<UpdateReadingProgressMutation.Data>()
            val updateUserBookRead = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read>()
            val userBookReadEntry = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read.User_book_read>()

            every {
                updateUserBookRead.error
            } returns null

            every {
                userBook.editionId
            } returns 10

            every {
                userBookRead.currentPage
            } returns 50

            every {
                userBookRead.progress
            } returns 0f

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateReadingProgressMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book_read
            } returns updateUserBookRead

            every {
                updateUserBookRead.user_book_read
            } returns userBookReadEntry

            every {
                userBookReadEntry.userBookReadFragment()
            } returns null

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.updateBookProgress(
                    book = book,
                    newPage = 50,
                )
            }
        }

        @Test
        fun `returns updated book copy with new page and appended journal entry on success`() = runTest {
            // ----- Arrange -----
            val newPage = 120

            val existingJournals = listOf(
                ReadingJournal(
                    actionAt = "2024-01-01T00:00:00.000000",
                    event = "status_updated",
                ),
            )

            val userBook = stubUserBook(
                id = 3,
                journals = existingJournals,
            )

            val userBookRead = stubUserBookRead(id = 5)

            val book = stubBook(
                userBook = userBook,
                currentRead = userBookRead,
            )

            val mutationData = mockk<UpdateReadingProgressMutation.Data>()
            val updateUserBookRead = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read>()
            val userBookReadEntry = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read.User_book_read>()
            val userBookGqlEntry = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read.User_book_read.User_book>()

            every {
                updateUserBookRead.error
            } returns null

            val expectedBook = stubBook()

            every {
                userBook.editionId
            } returns 10

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateReadingProgressMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book_read
            } returns updateUserBookRead

            every {
                updateUserBookRead.user_book_read
            } returns userBookReadEntry

            every {
                userBookReadEntry.user_book
            } returns userBookGqlEntry

            every {
                userBookGqlEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            val result = dataSource.updateBookProgress(
                book = book,
                newPage = newPage,
            )

            // ----- Assert -----
            result shouldBe expectedBook
        }

        @Test
        fun `omits progress_pages and sends progress_seconds when newSeconds is provided`() = runTest {
            // ----- Arrange -----
            val newSeconds = 3600
            val userBook = stubUserBook(id = 3)
            val userBookRead = stubUserBookRead(id = 5)

            val book = stubBook(
                userBook = userBook,
                currentRead = userBookRead,
            )

            val mutationData = mockk<UpdateReadingProgressMutation.Data>()
            val updateUserBookRead = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read>()
            val userBookReadEntry = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read.User_book_read>()
            val userBookGqlEntry = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read.User_book_read.User_book>()

            every {
                updateUserBookRead.error
            } returns null

            val expectedBook = stubBook()

            every {
                userBook.editionId
            } returns 10

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateReadingProgressMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book_read
            } returns updateUserBookRead

            every {
                updateUserBookRead.user_book_read
            } returns userBookReadEntry

            every {
                userBookReadEntry.user_book
            } returns userBookGqlEntry

            every {
                userBookGqlEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            dataSource.updateBookProgress(
                book = book,
                newSeconds = newSeconds,
            )

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<UpdateReadingProgressMutation> { mutation ->
                        val input = mutation.datesReadInput

                        input.progress_pages is Optional.Absent &&
                            input.progress_seconds.getOrNull() == newSeconds
                    },
                )
            }
        }

        @Test
        fun `sends progress_pages and omits progress_seconds when newPage is provided`() = runTest {
            // ----- Arrange -----
            val newPage = 75
            val userBook = stubUserBook(id = 3)
            val userBookRead = stubUserBookRead(id = 5)

            val book = stubBook(
                userBook = userBook,
                currentRead = userBookRead,
            )

            val mutationData = mockk<UpdateReadingProgressMutation.Data>()
            val updateUserBookRead = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read>()
            val userBookReadEntry = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read.User_book_read>()
            val userBookGqlEntry = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read.User_book_read.User_book>()

            every {
                updateUserBookRead.error
            } returns null

            val expectedBook = stubBook()

            every {
                userBook.editionId
            } returns 10

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateReadingProgressMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book_read
            } returns updateUserBookRead

            every {
                updateUserBookRead.user_book_read
            } returns userBookReadEntry

            every {
                userBookReadEntry.user_book
            } returns userBookGqlEntry

            every {
                userBookGqlEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            dataSource.updateBookProgress(
                book = book,
                newPage = newPage,
            )

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<UpdateReadingProgressMutation> { mutation ->
                        val input = mutation.datesReadInput

                        input.progress_pages.getOrNull() == newPage &&
                            input.progress_seconds is Optional.Absent
                    },
                )
            }
        }

        @Test
        fun `sends action_at and action when actionAt is provided`() = runTest {
            // ----- Arrange -----
            val actionAt = "2026-07-21T21:00:00Z"
            val userBook = stubUserBook(id = 3)
            val userBookRead = stubUserBookRead(id = 5)

            val book = stubBook(
                userBook = userBook,
                currentRead = userBookRead,
            )

            val mutationData = mockk<UpdateReadingProgressMutation.Data>()
            val updateUserBookRead = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read>()
            val userBookReadEntry = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read.User_book_read>()
            val userBookGqlEntry = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read.User_book_read.User_book>()

            every {
                updateUserBookRead.error
            } returns null

            val expectedBook = stubBook()

            every {
                userBook.editionId
            } returns 10

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateReadingProgressMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book_read
            } returns updateUserBookRead

            every {
                updateUserBookRead.user_book_read
            } returns userBookReadEntry

            every {
                userBookReadEntry.user_book
            } returns userBookGqlEntry

            every {
                userBookGqlEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            dataSource.updateBookProgress(
                book = book,
                newPage = 75,
                actionAt = actionAt,
            )

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<UpdateReadingProgressMutation> { mutation ->
                        val input = mutation.datesReadInput

                        input.action_at.getOrNull() == actionAt &&
                            input.action.getOrNull() == "progress_updated"
                    },
                )
            }
        }

        @Test
        fun `omits action_at and action when actionAt is not provided`() = runTest {
            // ----- Arrange -----
            val userBook = stubUserBook(id = 3)
            val userBookRead = stubUserBookRead(id = 5)

            val book = stubBook(
                userBook = userBook,
                currentRead = userBookRead,
            )

            val mutationData = mockk<UpdateReadingProgressMutation.Data>()
            val updateUserBookRead = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read>()
            val userBookReadEntry = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read.User_book_read>()
            val userBookGqlEntry = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read.User_book_read.User_book>()

            every {
                updateUserBookRead.error
            } returns null

            val expectedBook = stubBook()

            every {
                userBook.editionId
            } returns 10

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateReadingProgressMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book_read
            } returns updateUserBookRead

            every {
                updateUserBookRead.user_book_read
            } returns userBookReadEntry

            every {
                userBookReadEntry.user_book
            } returns userBookGqlEntry

            every {
                userBookGqlEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            dataSource.updateBookProgress(
                book = book,
                newPage = 75,
            )

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<UpdateReadingProgressMutation> { mutation ->
                        val input = mutation.datesReadInput
                        input.action_at is Optional.Absent && input.action is Optional.Absent
                    },
                )
            }
        }
    }

    @Nested
    inner class ReplayUpdateBookProgress {
        @Test
        fun `throws UnexpectedApiException carrying the server message when the payload has an error`() = runTest {
            // ----- Arrange -----
            val mutationData = mockk<UpdateReadingProgressMutation.Data>()
            val updateUserBookRead = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read>()

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateReadingProgressMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book_read
            } returns updateUserBookRead

            every {
                updateUserBookRead.error
            } returns "read is locked"

            // ----- Act & Assert -----
            val thrown = shouldThrow<UnexpectedApiException> {
                dataSource.replayUpdateBookProgress(
                    userBookReadId = 5,
                    editionId = 10,
                    progressPages = 75,
                    progressSeconds = null,
                    startedAt = "2026-01-01",
                    finishedAt = null,
                    actionAt = null,
                )
            }

            thrown.message.shouldNotBeNull() shouldContain "read is locked"
        }

        @Test
        fun `throws UnexpectedApiException when the payload has no user_book_read`() = runTest {
            // ----- Arrange -----
            val mutationData = mockk<UpdateReadingProgressMutation.Data>()
            val updateUserBookRead = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read>()

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateReadingProgressMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book_read
            } returns updateUserBookRead

            every {
                updateUserBookRead.error
            } returns null

            every {
                updateUserBookRead.user_book_read
            } returns null

            // ----- Act & Assert -----
            shouldThrow<UnexpectedApiException> {
                dataSource.replayUpdateBookProgress(
                    userBookReadId = 5,
                    editionId = 10,
                    progressPages = 75,
                    progressSeconds = null,
                    startedAt = "2026-01-01",
                    finishedAt = null,
                    actionAt = null,
                )
            }
        }

        @Test
        fun `sends action_at and action when actionAt is provided`() = runTest {
            // ----- Arrange -----
            val actionAt = "2026-07-21T21:00:00Z"

            val mutationData = mockk<UpdateReadingProgressMutation.Data>()
            val updateUserBookRead = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read>(relaxed = true)

            every {
                updateUserBookRead.error
            } returns null

            every {
                mutationData.update_user_book_read
            } returns updateUserBookRead

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateReadingProgressMutation>())
            } returns mutationData

            // ----- Act -----
            dataSource.replayUpdateBookProgress(
                userBookReadId = 5,
                editionId = 10,
                progressPages = 75,
                progressSeconds = null,
                startedAt = "2026-01-01",
                finishedAt = null,
                actionAt = actionAt,
            )

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<UpdateReadingProgressMutation> { mutation ->
                        val input = mutation.datesReadInput

                        input.action_at.getOrNull() == actionAt &&
                            input.action.getOrNull() == "progress_updated"
                    },
                )
            }
        }

        @Test
        fun `omits action_at and action when actionAt is not provided`() = runTest {
            // ----- Arrange -----
            val mutationData = mockk<UpdateReadingProgressMutation.Data>()
            val updateUserBookRead = mockk<UpdateReadingProgressMutation.Data.Update_user_book_read>(relaxed = true)

            every {
                updateUserBookRead.error
            } returns null

            every {
                mutationData.update_user_book_read
            } returns updateUserBookRead

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateReadingProgressMutation>())
            } returns mutationData

            // ----- Act -----
            dataSource.replayUpdateBookProgress(
                userBookReadId = 5,
                editionId = 10,
                progressPages = 75,
                progressSeconds = null,
                startedAt = "2026-01-01",
                finishedAt = null,
                actionAt = null,
            )

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<UpdateReadingProgressMutation> { mutation ->
                        val input = mutation.datesReadInput
                        input.action_at is Optional.Absent && input.action is Optional.Absent
                    },
                )
            }
        }
    }

    @Nested
    inner class MarkBookAsRead {
        @Test
        fun `throws when mutation returns null insert_user_book wrapper`() = runTest {
            // ----- Arrange -----
            val book = stubBook()
            val mutationData = mockk<MarkBookAsReadMutation.Data>()

            every {
                book.id
            } returns 11

            coEvery {
                apolloClient.safeMutation(mutation = any<MarkBookAsReadMutation>())
            } returns mutationData

            every {
                mutationData.insert_user_book
            } returns null

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.markBookAsRead(book = book)
            }
        }

        @Test
        fun `returns mapped book when mutation succeeds`() = runTest {
            // ----- Arrange -----
            val book = stubBook()
            val expectedBook = stubBook()
            val mutationData = mockk<MarkBookAsReadMutation.Data>()
            val insertUserBook = mockk<MarkBookAsReadMutation.Data.Insert_user_book>()
            val userBookEntry = mockk<MarkBookAsReadMutation.Data.Insert_user_book.User_book>()

            every {
                book.id
            } returns 11

            coEvery {
                apolloClient.safeMutation(mutation = any<MarkBookAsReadMutation>())
            } returns mutationData

            every {
                mutationData.insert_user_book
            } returns insertUserBook

            every {
                insertUserBook.user_book
            } returns userBookEntry

            every {
                userBookEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            val result = dataSource.markBookAsRead(book = book)

            // ----- Assert -----
            result shouldBe expectedBook
        }

        @Test
        fun `sets edition_id to Optional presentIfNotNull when editionId is non-null`() = runTest {
            // ----- Arrange -----
            val book = stubBook()
            val editionId = 77
            val expectedBook = stubBook()
            val mutationData = mockk<MarkBookAsReadMutation.Data>()
            val insertUserBook = mockk<MarkBookAsReadMutation.Data.Insert_user_book>()
            val userBookEntry = mockk<MarkBookAsReadMutation.Data.Insert_user_book.User_book>()

            every {
                book.id
            } returns 11

            coEvery {
                apolloClient.safeMutation(mutation = any<MarkBookAsReadMutation>())
            } returns mutationData

            every {
                mutationData.insert_user_book
            } returns insertUserBook

            every {
                insertUserBook.user_book
            } returns userBookEntry

            every {
                userBookEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            dataSource.markBookAsRead(
                book = book,
                editionId = editionId,
            )

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<MarkBookAsReadMutation> {
                        it.userBookCreateInput.edition_id == Optional.presentIfNotNull(editionId)
                    },
                )
            }
        }

        @Test
        fun `sets user_date to actionAt's local date and action_at present when actionAt is provided`() = runTest {
            // ----- Arrange -----
            val book = stubBook()
            val actionAt = "2026-07-21T21:00:00Z"
            val expectedUserDate = Instant.parse(actionAt).toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
            val expectedBook = stubBook()
            val mutationData = mockk<MarkBookAsReadMutation.Data>()
            val insertUserBook = mockk<MarkBookAsReadMutation.Data.Insert_user_book>()
            val userBookEntry = mockk<MarkBookAsReadMutation.Data.Insert_user_book.User_book>()

            every {
                book.id
            } returns 11

            coEvery {
                apolloClient.safeMutation(mutation = any<MarkBookAsReadMutation>())
            } returns mutationData

            every {
                mutationData.insert_user_book
            } returns insertUserBook

            every {
                insertUserBook.user_book
            } returns userBookEntry

            every {
                userBookEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            dataSource.markBookAsRead(
                book = book,
                actionAt = actionAt,
            )

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<MarkBookAsReadMutation> {
                        it.userBookCreateInput.user_date == Optional.present(expectedUserDate) &&
                            it.userBookCreateInput.action_at == Optional.present(actionAt)
                    },
                )
            }
        }

        @Test
        fun `sets user_date to today and action_at Absent when actionAt is not provided`() = runTest {
            // ----- Arrange -----
            val book = stubBook()
            val expectedUserDate = Clock.System.todayIn(TimeZone.currentSystemDefault()).toString()
            val expectedBook = stubBook()
            val mutationData = mockk<MarkBookAsReadMutation.Data>()
            val insertUserBook = mockk<MarkBookAsReadMutation.Data.Insert_user_book>()
            val userBookEntry = mockk<MarkBookAsReadMutation.Data.Insert_user_book.User_book>()

            every {
                book.id
            } returns 11

            coEvery {
                apolloClient.safeMutation(mutation = any<MarkBookAsReadMutation>())
            } returns mutationData

            every {
                mutationData.insert_user_book
            } returns insertUserBook

            every {
                insertUserBook.user_book
            } returns userBookEntry

            every {
                userBookEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            dataSource.markBookAsRead(book = book)

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<MarkBookAsReadMutation> {
                        it.userBookCreateInput.user_date == Optional.present(expectedUserDate) &&
                            it.userBookCreateInput.action_at is Optional.Absent
                    },
                )
            }
        }
    }

    @Nested
    inner class ReplayMarkBookAsRead {
        @Test
        fun `sets user_date to actionAt's local date and action_at present when actionAt is provided`() = runTest {
            // ----- Arrange -----
            val actionAt = "2026-07-21T21:00:00Z"
            val expectedUserDate = Instant.parse(actionAt).toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()

            coEvery {
                apolloClient.safeMutation(mutation = any<MarkBookAsReadMutation>())
            } returns mockk(relaxed = true)

            // ----- Act -----
            dataSource.replayMarkBookAsRead(
                bookId = 11,
                editionId = null,
                userDate = "2026-01-01",
                actionAt = actionAt,
            )

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<MarkBookAsReadMutation> {
                        it.userBookCreateInput.user_date == Optional.present(expectedUserDate) &&
                            it.userBookCreateInput.action_at == Optional.present(actionAt)
                    },
                )
            }
        }

        @Test
        fun `sets user_date to the given userDate and action_at Absent when actionAt is not provided`() = runTest {
            // ----- Arrange -----
            val userDate = "2026-01-01"

            coEvery {
                apolloClient.safeMutation(mutation = any<MarkBookAsReadMutation>())
            } returns mockk(relaxed = true)

            // ----- Act -----
            dataSource.replayMarkBookAsRead(
                bookId = 11,
                editionId = null,
                userDate = userDate,
                actionAt = null,
            )

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<MarkBookAsReadMutation> {
                        it.userBookCreateInput.user_date == Optional.present(userDate) &&
                            it.userBookCreateInput.action_at is Optional.Absent
                    },
                )
            }
        }

        @Test
        fun `sets edition_id to the given editionId`() = runTest {
            // ----- Arrange -----
            val editionId = 55

            coEvery {
                apolloClient.safeMutation(mutation = any<MarkBookAsReadMutation>())
            } returns mockk(relaxed = true)

            // ----- Act -----
            dataSource.replayMarkBookAsRead(
                bookId = 11,
                editionId = editionId,
                userDate = "2026-01-01",
            )

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<MarkBookAsReadMutation> {
                        it.userBookCreateInput.edition_id == Optional.presentIfNotNull(editionId)
                    },
                )
            }
        }

        @Test
        fun `leaves edition_id Absent when editionId is null`() = runTest {
            // ----- Arrange -----
            coEvery {
                apolloClient.safeMutation(mutation = any<MarkBookAsReadMutation>())
            } returns mockk(relaxed = true)

            // ----- Act -----
            dataSource.replayMarkBookAsRead(
                bookId = 11,
                editionId = null,
                userDate = "2026-01-01",
            )

            // ----- Assert -----
            coVerify {
                apolloClient.safeMutation(
                    mutation = match<MarkBookAsReadMutation> {
                        it.userBookCreateInput.edition_id is Optional.Absent
                    },
                )
            }
        }
    }

    @Nested
    inner class UpdateBookEdition {
        @Test
        fun `sends the user book's fields with the new edition id and returns the mapped book`() = runTest {
            // ----- Arrange -----
            val userBook = stubUserBook(id = 3)
            val newEditionId = 88
            val expectedBook = stubBook()
            val mutationData = mockk<UpdateBookEditionMutation.Data>()
            val updateUserBook = mockk<UpdateBookEditionMutation.Data.Update_user_book>()
            val userBookEntry = mockk<UpdateBookEditionMutation.Data.Update_user_book.User_book>()

            every {
                userBook.dateAdded
            } returns "2024-01-01"

            every {
                userBook.lastReadDate
            } returns null

            every {
                userBook.rating
            } returns null

            every {
                userBook.referrerUserId
            } returns null

            every {
                userBook.reviewHasSpoilers
            } returns false

            every {
                userBook.reviewedAt
            } returns null

            every {
                userBook.status
            } returns BookStatus.WantToRead

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateBookEditionMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book
            } returns updateUserBook

            every {
                updateUserBook.user_book
            } returns userBookEntry

            every {
                userBookEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            val result = dataSource.updateBookEdition(
                userBook = userBook,
                newEditionId = newEditionId,
            )

            // ----- Assert -----
            result shouldBe expectedBook

            coVerify(exactly = 1) {
                apolloClient.safeMutation(
                    mutation = match<UpdateBookEditionMutation> {
                        it.id == 3 &&
                            it.`object`.edition_id == Optional.present(newEditionId) &&
                            it.`object`.date_added == Optional.Present("2024-01-01") &&
                            it.`object`.status_id == Optional.present(1) &&
                            it.`object`.review_has_spoilers == Optional.Present(false)
                    },
                )
            }
        }

        @Test
        fun `throws when mutation returns null user book`() = runTest {
            // ----- Arrange -----
            val userBook = stubUserBook(id = 3)
            val newEditionId = 88
            val mutationData = mockk<UpdateBookEditionMutation.Data>()
            val updateUserBook = mockk<UpdateBookEditionMutation.Data.Update_user_book>()

            every {
                userBook.dateAdded
            } returns "2024-01-01"

            every {
                userBook.lastReadDate
            } returns null

            every {
                userBook.rating
            } returns null

            every {
                userBook.referrerUserId
            } returns null

            every {
                userBook.reviewHasSpoilers
            } returns false

            every {
                userBook.reviewedAt
            } returns null

            every {
                userBook.status
            } returns BookStatus.WantToRead

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateBookEditionMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book
            } returns updateUserBook

            every {
                updateUserBook.user_book
            } returns null

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.updateBookEdition(
                    userBook = userBook,
                    newEditionId = newEditionId,
                )
            }
        }

        @Test
        fun `omits status_id when the user book status is None`() = runTest {
            // ----- Arrange -----
            val userBook = stubUserBook(id = 3)
            val mutation = slot<UpdateBookEditionMutation>()

            every {
                userBook.status
            } returns BookStatus.None

            stubUpdateBookEditionMutation(mutation = mutation)

            // ----- Act -----
            dataSource.updateBookEdition(
                userBook = userBook,
                newEditionId = 88,
            )

            // ----- Assert -----
            mutation.captured.`object`.status_id shouldBe Optional.Absent
        }

        @Test
        fun `sends the status code as status_id for a real status`() = runTest {
            // ----- Arrange -----
            val userBook = stubUserBook(id = 3)
            val mutation = slot<UpdateBookEditionMutation>()

            every {
                userBook.status
            } returns BookStatus.Paused

            stubUpdateBookEditionMutation(mutation = mutation)

            // ----- Act -----
            dataSource.updateBookEdition(
                userBook = userBook,
                newEditionId = 88,
            )

            // ----- Assert -----
            mutation.captured.`object`.status_id shouldBe Optional.present(BookStatus.Paused.code)
        }

        private fun stubUpdateBookEditionMutation(mutation: CapturingSlot<UpdateBookEditionMutation>) {
            val mutationData = mockk<UpdateBookEditionMutation.Data>()
            val updateUserBook = mockk<UpdateBookEditionMutation.Data.Update_user_book>()
            val userBookEntry = mockk<UpdateBookEditionMutation.Data.Update_user_book.User_book>()

            coEvery {
                apolloClient.safeMutation(mutation = capture(mutation))
            } returns mutationData

            every {
                mutationData.update_user_book
            } returns updateUserBook

            every {
                updateUserBook.user_book
            } returns userBookEntry

            every {
                userBookEntry.toBook()
            } returns stubBook()
        }
    }

    @Nested
    inner class ReplayUpdateBookRating {
        @Test
        fun `issues UpdateUserBookRatingMutation with the correct userBookId and rating`() = runTest {
            // ----- Arrange -----
            val userBookId = 42
            val rating = 4.5

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateUserBookRatingMutation>())
            } returns mockk(relaxed = true)

            // ----- Act -----
            dataSource.replayUpdateBookRating(
                userBookId = userBookId,
                rating = rating,
            )

            // ----- Assert -----
            coVerify(exactly = 1) {
                apolloClient.safeMutation(
                    mutation = match<UpdateUserBookRatingMutation> { it.id == userBookId },
                )
            }
        }
    }

    @Nested
    inner class ReplayUpdateUserBookStatus {
        @Test
        fun `issues UpdateUserBookStatusMutation with the userBookId, status code and user_date`() = runTest {
            // ----- Arrange -----
            val userBookId = 42
            val userDate = "2026-07-21"

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateUserBookStatusMutation>())
            } returns mockk(relaxed = true)

            // ----- Act -----
            dataSource.replayUpdateUserBookStatus(
                userBookId = userBookId,
                statusCode = UserBookStatus.PAUSED.code,
                userDate = userDate,
            )

            // ----- Assert -----
            coVerify(exactly = 1) {
                apolloClient.safeMutation(
                    mutation = match<UpdateUserBookStatusMutation> {
                        it.id == userBookId &&
                            it.`object`.status_id == Optional.present(UserBookStatus.PAUSED.code) &&
                            it.`object`.user_date == Optional.present(userDate)
                    },
                )
            }
        }
    }

    @Nested
    inner class UpdateBookReview {
        @Test
        fun `returns the mapped book and issues UpdateUserBookReviewMutation for the user book id`() = runTest {
            // ----- Arrange -----
            val userBookId = 42
            val userBook = stubUserBook(id = userBookId)
            val expectedBook = stubBook()
            val mutationData = mockk<UpdateUserBookReviewMutation.Data>()
            val updateUserBook = mockk<UpdateUserBookReviewMutation.Data.Update_user_book>()
            val userBookEntry = mockk<UpdateUserBookReviewMutation.Data.Update_user_book.User_book>()

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateUserBookReviewMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book
            } returns updateUserBook

            every {
                updateUserBook.user_book
            } returns userBookEntry

            every {
                userBookEntry.toBook()
            } returns expectedBook

            // ----- Act -----
            val result = dataSource.updateBookReview(
                userBook = userBook,
                review = ReviewDocument(listOf(ReviewParagraph(listOf(ReviewRun("Great read"))))),
                hasSpoilers = false,
                reviewedAt = "2026-05-30",
            )

            // ----- Assert -----
            result shouldBe expectedBook

            coVerify {
                apolloClient.safeMutation(
                    mutation = match<UpdateUserBookReviewMutation> { it.id == userBookId },
                )
            }
        }

        @Test
        fun `throws when mutation returns null update_user_book wrapper`() = runTest {
            // ----- Arrange -----
            val userBook = stubUserBook(id = 7)
            val mutationData = mockk<UpdateUserBookReviewMutation.Data>()

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateUserBookReviewMutation>())
            } returns mutationData

            every {
                mutationData.update_user_book
            } returns null

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.updateBookReview(
                    userBook = userBook,
                    review = ReviewDocument(listOf(ReviewParagraph(listOf(ReviewRun("Great read"))))),
                    hasSpoilers = false,
                    reviewedAt = "2026-05-30",
                )
            }
        }
    }

    @Nested
    inner class FetchEditionMatchesForIsbns {
        @Test
        fun `no matching editions — returns emptyMap`() = runTest {
            // ----- Arrange -----
            val isbn = "0000000000000"
            val queryData = mockk<GetEditionsByIsbnsQuery.Data>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetEditionsByIsbnsQuery>(),
                    fetchPolicy = FetchPolicy.NetworkFirst,
                )
            } returns queryData

            every {
                queryData.editions
            } returns emptyList()

            // ----- Act -----
            val result = dataSource.fetchEditionMatchesForIsbns(isbns = listOf(isbn))

            // ----- Assert -----
            result shouldBe emptyMap()
        }

        @Test
        fun `multiple isbns — one matches on isbn13 and another on isbn10, both correctly keyed`() = runTest {
            // ----- Arrange -----
            val isbn13 = "9780451524935"
            val isbn10 = "0141439513"
            val queryData = mockk<GetEditionsByIsbnsQuery.Data>()
            val isbn13Row = mockk<GetEditionsByIsbnsQuery.Data.Edition>()
            val isbn10Row = mockk<GetEditionsByIsbnsQuery.Data.Edition>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetEditionsByIsbnsQuery>(),
                    fetchPolicy = FetchPolicy.NetworkFirst,
                )
            } returns queryData

            every {
                queryData.editions
            } returns listOf(isbn13Row, isbn10Row)

            every {
                isbn13Row.book_id
            } returns 10

            every {
                isbn13Row.id
            } returns 110

            every {
                isbn13Row.isbn_13
            } returns isbn13

            every {
                isbn13Row.isbn_10
            } returns null

            every {
                isbn10Row.book_id
            } returns 20

            every {
                isbn10Row.id
            } returns 220

            every {
                isbn10Row.isbn_13
            } returns null

            every {
                isbn10Row.isbn_10
            } returns isbn10

            // ----- Act -----
            val result = dataSource.fetchEditionMatchesForIsbns(isbns = listOf(isbn13, isbn10))

            // ----- Assert -----
            result shouldBe mapOf(
                isbn13 to IsbnEditionMatch(
                    bookId = 10,
                    editionId = 110,
                ),
                isbn10 to IsbnEditionMatch(
                    bookId = 20,
                    editionId = 220,
                ),
            )
        }

        @Test
        fun `unmatched requested isbn is absent while the other requested isbn is present`() = runTest {
            // ----- Arrange -----
            val matchedIsbn = "9780451524935"
            val unmatchedIsbn = "0000000000000"
            val queryData = mockk<GetEditionsByIsbnsQuery.Data>()
            val editionRow = mockk<GetEditionsByIsbnsQuery.Data.Edition>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetEditionsByIsbnsQuery>(),
                    fetchPolicy = FetchPolicy.NetworkFirst,
                )
            } returns queryData

            every {
                queryData.editions
            } returns listOf(editionRow)

            every {
                editionRow.book_id
            } returns 10

            every {
                editionRow.id
            } returns 110

            every {
                editionRow.isbn_13
            } returns matchedIsbn

            every {
                editionRow.isbn_10
            } returns null

            // ----- Act -----
            val result = dataSource.fetchEditionMatchesForIsbns(isbns = listOf(matchedIsbn, unmatchedIsbn))

            // ----- Assert -----
            result shouldBe mapOf(
                matchedIsbn to IsbnEditionMatch(
                    bookId = 10,
                    editionId = 110,
                ),
            )
        }

        @Test
        fun `isbn13 row wins over a separate isbn10 row matching the same requested isbn`() = runTest {
            // ----- Arrange -----
            val isbn = "9780451524935"
            val queryData = mockk<GetEditionsByIsbnsQuery.Data>()
            val isbn13Row = mockk<GetEditionsByIsbnsQuery.Data.Edition>()
            val isbn10Row = mockk<GetEditionsByIsbnsQuery.Data.Edition>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetEditionsByIsbnsQuery>(),
                    fetchPolicy = FetchPolicy.NetworkFirst,
                )
            } returns queryData

            every {
                queryData.editions
            } returns listOf(isbn10Row, isbn13Row)

            every {
                isbn13Row.book_id
            } returns 10

            every {
                isbn13Row.id
            } returns 110

            every {
                isbn13Row.isbn_13
            } returns isbn

            every {
                isbn13Row.isbn_10
            } returns null

            every {
                isbn10Row.book_id
            } returns 99

            every {
                isbn10Row.id
            } returns 999

            every {
                isbn10Row.isbn_13
            } returns null

            every {
                isbn10Row.isbn_10
            } returns isbn

            // ----- Act -----
            val result = dataSource.fetchEditionMatchesForIsbns(isbns = listOf(isbn))

            // ----- Assert -----
            result shouldBe mapOf(
                isbn to IsbnEditionMatch(
                    bookId = 10,
                    editionId = 110,
                ),
            )
        }

        @Test
        fun `single row matches on both isbn13 and isbn10 — both requested isbns map to the same edition`() = runTest {
            // ----- Arrange -----
            val isbn13 = "9780451524935"
            val isbn10 = "0141439513"
            val queryData = mockk<GetEditionsByIsbnsQuery.Data>()
            val editionRow = mockk<GetEditionsByIsbnsQuery.Data.Edition>()

            coEvery {
                apolloClient.safeQuery(
                    query = any<GetEditionsByIsbnsQuery>(),
                    fetchPolicy = FetchPolicy.NetworkFirst,
                )
            } returns queryData

            every {
                queryData.editions
            } returns listOf(editionRow)

            every {
                editionRow.book_id
            } returns 10

            every {
                editionRow.id
            } returns 110

            every {
                editionRow.isbn_13
            } returns isbn13

            every {
                editionRow.isbn_10
            } returns isbn10

            // ----- Act -----
            val result = dataSource.fetchEditionMatchesForIsbns(isbns = listOf(isbn13, isbn10))

            // ----- Assert -----
            result shouldBe mapOf(
                isbn13 to IsbnEditionMatch(
                    bookId = 10,
                    editionId = 110,
                ),
                isbn10 to IsbnEditionMatch(
                    bookId = 10,
                    editionId = 110,
                ),
            )
        }

        @Test
        fun `returns empty map immediately when isbns input is empty`() = runTest {
            // ----- Arrange -----
            // (no Apollo call expected — short-circuit path)

            // ----- Act -----
            val result = dataSource.fetchEditionMatchesForIsbns(isbns = emptyList())

            // ----- Assert -----
            result shouldBe emptyMap()

            coVerify(exactly = 0) {
                apolloClient.safeQuery(
                    query = any<GetEditionsByIsbnsQuery>(),
                    fetchPolicy = any(),
                )
            }
        }
    }

    @Nested
    inner class ReplayUpdateBookReview {
        @Test
        fun `issues UpdateUserBookReviewMutation with the correct userBookId`() = runTest {
            // ----- Arrange -----
            val userBookId = 42

            coEvery {
                apolloClient.safeMutation(mutation = any<UpdateUserBookReviewMutation>())
            } returns mockk(relaxed = true)

            // ----- Act -----
            dataSource.replayUpdateBookReview(
                userBookId = userBookId,
                review = ReviewDocument(listOf(ReviewParagraph(listOf(ReviewRun("Great read"))))),
                hasSpoilers = false,
                reviewedAt = "2026-05-30",
            )

            // ----- Assert -----
            coVerify(exactly = 1) {
                apolloClient.safeMutation(
                    mutation = match<UpdateUserBookReviewMutation> { it.id == userBookId },
                )
            }
        }
    }

    @Nested
    inner class AddBookByIsbn {
        @Test
        fun `returns CreatedBook with bookId and editionId when mutation succeeds`() = runTest {
            // ----- Arrange -----
            val isbn = "9780451524935"
            val mutationData = mockk<CreateBookMutation.Data>()
            val upsertBook = mockk<CreateBookMutation.Data.Upsert_book>()
            val bookEntry = mockk<CreateBookMutation.Data.Upsert_book.Book>()
            val editionEntry = mockk<CreateBookMutation.Data.Upsert_book.Edition>()

            coEvery {
                apolloClient.safeMutation(mutation = any<CreateBookMutation>())
            } returns mutationData

            every {
                mutationData.upsert_book
            } returns upsertBook

            every {
                upsertBook.errors
            } returns null

            every {
                upsertBook.book
            } returns bookEntry

            every {
                bookEntry.id
            } returns 42

            every {
                upsertBook.edition
            } returns editionEntry

            every {
                editionEntry.id
            } returns 110

            // ----- Act -----
            val result = dataSource.addBookByIsbn(isbn = isbn)

            // ----- Assert -----
            result shouldBe BookImport.Created(
                bookId = 42,
                editionId = 110,
            )
        }

        @Test
        fun `returns CreatedBook with null editionId when edition is absent from response`() = runTest {
            // ----- Arrange -----
            val isbn = "9780451524935"
            val mutationData = mockk<CreateBookMutation.Data>()
            val upsertBook = mockk<CreateBookMutation.Data.Upsert_book>()
            val bookEntry = mockk<CreateBookMutation.Data.Upsert_book.Book>()

            coEvery {
                apolloClient.safeMutation(mutation = any<CreateBookMutation>())
            } returns mutationData

            every {
                mutationData.upsert_book
            } returns upsertBook

            every {
                upsertBook.errors
            } returns null

            every {
                upsertBook.book
            } returns bookEntry

            every {
                bookEntry.id
            } returns 42

            every {
                upsertBook.edition
            } returns null

            every {
                upsertBook.edition_id
            } returns null

            // ----- Act -----
            val result = dataSource.addBookByIsbn(isbn = isbn)

            // ----- Assert -----
            result shouldBe BookImport.Created(
                bookId = 42,
                editionId = null,
            )
        }

        @Test
        fun `throws when errors list contains a non-blank string`() = runTest {
            // ----- Arrange -----
            val isbn = "9780451524935"
            val mutationData = mockk<CreateBookMutation.Data>()
            val upsertBook = mockk<CreateBookMutation.Data.Upsert_book>()

            coEvery {
                apolloClient.safeMutation(mutation = any<CreateBookMutation>())
            } returns mutationData

            every {
                mutationData.upsert_book
            } returns upsertBook

            every {
                upsertBook.errors
            } returns listOf("Book already exists")

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.addBookByIsbn(isbn = isbn)
            }
        }

        @Test
        fun `returns Fetching when status is fetching and no book or id is present`() = runTest {
            // ----- Arrange -----
            stubUpsertBook(
                upsertBook = upsertBookResponse(status = "fetching"),
            )

            // ----- Act -----
            val result = dataSource.addBookByIsbn(isbn = "9780451524935")

            // ----- Assert -----
            result shouldBe BookImport.Fetching
        }

        @Test
        fun `returns Created from the nested book and edition ids when a book is present`() = runTest {
            // ----- Arrange -----
            stubUpsertBook(
                upsertBook = upsertBookResponse(
                    id = 1,
                    topLevelEditionId = 2,
                    status = "fetching",
                    book = CreateBookMutation.Data.Upsert_book.Book(
                        __typename = "books",
                        id = 42,
                        slug = null,
                        title = null,
                    ),
                    edition = CreateBookMutation.Data.Upsert_book.Edition(
                        __typename = "editions",
                        id = 110,
                        title = null,
                    ),
                ),
            )

            // ----- Act -----
            val result = dataSource.addBookByIsbn(isbn = "9780451524935")

            // ----- Assert -----
            result shouldBe BookImport.Created(
                bookId = 42,
                editionId = 110,
            )
        }

        @Test
        fun `returns Created from top-level id and edition_id when book is absent`() = runTest {
            // ----- Arrange -----
            stubUpsertBook(
                upsertBook = upsertBookResponse(
                    id = 77,
                    topLevelEditionId = 88,
                    status = "success",
                ),
            )

            // ----- Act -----
            val result = dataSource.addBookByIsbn(isbn = "9780451524935")

            // ----- Assert -----
            result shouldBe BookImport.Created(
                bookId = 77,
                editionId = 88,
            )
        }

        @Test
        fun `ignores blank errors and still returns Fetching`() = runTest {
            // ----- Arrange -----
            stubUpsertBook(
                upsertBook = upsertBookResponse(
                    status = "fetching",
                    errors = listOf("", "  ", null),
                ),
            )

            // ----- Act -----
            val result = dataSource.addBookByIsbn(isbn = "9780451524935")

            // ----- Assert -----
            result shouldBe BookImport.Fetching
        }

        @Test
        fun `throws when errors are non-blank even if a book is present`() = runTest {
            // ----- Arrange -----
            stubUpsertBook(
                upsertBook = upsertBookResponse(
                    errors = listOf("Rejected"),
                    book = CreateBookMutation.Data.Upsert_book.Book(
                        __typename = "books",
                        id = 42,
                        slug = null,
                        title = null,
                    ),
                ),
            )

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.addBookByIsbn(isbn = "9780451524935")
            }
        }

        @Test
        fun `throws when no book is returned and the status is not fetching`() = runTest {
            // ----- Arrange -----
            stubUpsertBook(
                upsertBook = upsertBookResponse(status = "error"),
            )

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.addBookByIsbn(isbn = "9780451524935")
            }
        }

        @Test
        fun `throws when no book is returned and the status is null`() = runTest {
            // ----- Arrange -----
            stubUpsertBook(
                upsertBook = upsertBookResponse(status = null),
            )

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dataSource.addBookByIsbn(isbn = "9780451524935")
            }
        }

        private fun upsertBookResponse(
            id: Int? = null,
            topLevelEditionId: Int? = null,
            status: String? = null,
            errors: List<String?>? = null,
            book: CreateBookMutation.Data.Upsert_book.Book? = null,
            edition: CreateBookMutation.Data.Upsert_book.Edition? = null,
        ): CreateBookMutation.Data.Upsert_book = CreateBookMutation.Data.Upsert_book(
            __typename = "UpsertBookOutput",
            id = id,
            edition_id = topLevelEditionId,
            status = status,
            errors = errors,
            book = book,
            edition = edition,
        )

        private fun stubUpsertBook(upsertBook: CreateBookMutation.Data.Upsert_book) {
            coEvery {
                apolloClient.safeMutation(mutation = any<CreateBookMutation>())
            } returns CreateBookMutation.Data(upsert_book = upsertBook)
        }
    }
}

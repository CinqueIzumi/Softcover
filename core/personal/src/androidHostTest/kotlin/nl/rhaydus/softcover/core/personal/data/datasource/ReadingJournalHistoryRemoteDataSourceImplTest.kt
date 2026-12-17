package nl.rhaydus.softcover.core.personal.data.datasource

import com.apollographql.apollo.ApolloClient
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.GetAllReadingJournalHistoryQuery
import nl.rhaydus.softcover.GetReadingJournalChangesQuery
import nl.rhaydus.softcover.core.database.model.ProgressHistoryEntity
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import nl.rhaydus.softcover.core.network.helper.safeQuery
import nl.rhaydus.softcover.core.personal.data.mapper.parseJournalTimestamp
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class ReadingJournalHistoryRemoteDataSourceImplTest {
    private lateinit var apolloClient: ApolloClient
    private lateinit var userIdentityRepository: UserIdentityRepository
    private lateinit var dataSource: ReadingJournalHistoryRemoteDataSourceImpl

    companion object {
        private const val APOLLO_EXTENSIONS = "nl.rhaydus.softcover.core.network.helper.ApolloExtensionsKt"

        // Static-mocking the Apollo extensions is the expensive step, so it happens once per class.
        // Every test stubs against its own fresh ApolloClient mock, so no stub leaks between tests.
        @JvmStatic
        @BeforeAll
        fun mockApolloExtensions() {
            mockkStatic(APOLLO_EXTENSIONS)
        }

        @JvmStatic
        @AfterAll
        fun unmockApolloExtensions() {
            unmockkStatic(APOLLO_EXTENSIONS)
        }
    }

    @BeforeEach
    fun setUp() {
        apolloClient = mockk()
        userIdentityRepository = mockk()

        dataSource = ReadingJournalHistoryRemoteDataSourceImpl(
            apolloClient = apolloClient,
            userIdentityRepository = userIdentityRepository,
        )
    }

    private fun expectedEntity(
        bookId: Int,
        pages: Int,
    ): ProgressHistoryEntity = ProgressHistoryEntity(
        remoteId = pages.toLong(),
        bookId = bookId,
        actionAtEpochMillis = Instant.parse("2024-01-01T10:00:00Z").toEpochMilliseconds(),
        pages = pages,
        seconds = null,
        pending = false,
        pagesRead = pages,
    )

    private fun allRow(pages: Int): GetAllReadingJournalHistoryQuery.Data.Reading_journal =
        GetAllReadingJournalHistoryQuery.Data.Reading_journal(
            __typename = "reading_journals",
            id = pages.toLong(),
            book_id = 42,
            action_at = "2024-01-01T10:00:00+00:00",
            updated_at = "2024-01-02T10:00:00",
            metadata = mapOf("progress_pages" to pages),
        )

    private fun changeRow(
        pages: Int,
        updatedAt: String,
    ): GetReadingJournalChangesQuery.Data.Reading_journal = GetReadingJournalChangesQuery.Data.Reading_journal(
        __typename = "reading_journals",
        id = pages.toLong(),
        book_id = 42,
        action_at = "2024-01-01T10:00:00+00:00",
        updated_at = updatedAt,
        metadata = mapOf("progress_pages" to pages),
    )

    @Nested
    inner class GetAllReadingJournalHistory {
        @Test
        fun `never requests more than 100 rows per request`() = runTest {
            // ----- Arrange -----
            val requestedLimits = mutableListOf<Int>()
            val querySlot = slot<GetAllReadingJournalHistoryQuery>()

            coEvery {
                userIdentityRepository.requireActiveUserId()
            } returns 7

            coEvery {
                apolloClient.safeQuery(query = capture(querySlot))
            } answers {
                requestedLimits += querySlot.captured.limit
                GetAllReadingJournalHistoryQuery.Data(reading_journals = emptyList())
            }

            // ----- Act -----
            dataSource.getAllReadingJournalHistory()

            // ----- Assert -----
            requestedLimits.isNotEmpty() shouldBe true
            requestedLimits.all { it <= 100 } shouldBe true
        }

        @Test
        fun `returns every row when the server caps each page at 100 rows`() = runTest {
            // ----- Arrange -----
            val serverRows = (0 until 250).map { allRow(pages = it) }
            val querySlot = slot<GetAllReadingJournalHistoryQuery>()

            coEvery {
                userIdentityRepository.requireActiveUserId()
            } returns 7

            coEvery {
                apolloClient.safeQuery(query = capture(querySlot))
            } answers {
                val query = querySlot.captured

                GetAllReadingJournalHistoryQuery.Data(
                    reading_journals = serverRows
                        .drop(query.offset)
                        .take(
                            minOf(
                                query.limit,
                                100,
                            ),
                        ),
                )
            }

            // ----- Act -----
            val result = dataSource.getAllReadingJournalHistory()

            // ----- Assert -----
            result.entities shouldHaveSize 250

            result.newestUpdatedAtEpochMillis shouldBe Instant.parse("2024-01-02T10:00:00Z").toEpochMilliseconds()

            result.entities shouldBe (0 until 250).map {
                expectedEntity(
                    bookId = 42,
                    pages = it,
                )
            }
        }
    }

    @Nested
    inner class GetReadingJournalChanges {
        @Test
        fun `starts the keyset at the given time and returns every changed row across capped pages`() = runTest {
            // ----- Arrange -----
            val since = Instant.parse("2024-01-02T10:00:00Z").toEpochMilliseconds()

            // 150 rows share one updated_at, so the id tiebreak has to carry the cursor across that page edge.
            val serverRows = (1..150).map {
                changeRow(
                    pages = it,
                    updatedAt = "2024-01-02T10:00:00",
                )
            } +
                (151..230).map {
                    changeRow(
                        pages = it,
                        updatedAt = "2024-01-02T11:00:00.5",
                    )
                }

            val queries = mutableListOf<GetReadingJournalChangesQuery>()
            val querySlot = slot<GetReadingJournalChangesQuery>()

            coEvery {
                userIdentityRepository.requireActiveUserId()
            } returns 7

            coEvery {
                apolloClient.safeQuery(query = capture(querySlot))
            } answers {
                val query = querySlot.captured
                val afterUpdatedAt = parseJournalTimestamp(timestamp = query.afterUpdatedAt)

                queries += query

                GetReadingJournalChangesQuery.Data(
                    reading_journals = serverRows
                        .filter { row ->
                            val updatedAt = parseJournalTimestamp(timestamp = row.updated_at)

                            updatedAt > afterUpdatedAt || (updatedAt == afterUpdatedAt && row.id > query.afterId)
                        }
                        .take(
                            minOf(
                                query.limit,
                                100,
                            ),
                        ),
                )
            }

            // ----- Act -----
            val result = dataSource.getReadingJournalChanges(sinceEpochMillis = since)

            // ----- Assert -----
            parseJournalTimestamp(timestamp = queries.first().afterUpdatedAt) shouldBe since
            queries.first().afterId shouldBe 0L

            result.entities shouldBe (1..230).map {
                expectedEntity(
                    bookId = 42,
                    pages = it,
                )
            }

            result.newestUpdatedAtEpochMillis shouldBe Instant.parse("2024-01-02T11:00:00.5Z").toEpochMilliseconds()
        }

        @Test
        fun `returns no rows and no newest edit when nothing changed`() = runTest {
            // ----- Arrange -----
            coEvery {
                userIdentityRepository.requireActiveUserId()
            } returns 7

            coEvery {
                apolloClient.safeQuery(query = any<GetReadingJournalChangesQuery>())
            } returns GetReadingJournalChangesQuery.Data(reading_journals = emptyList())

            // ----- Act -----
            val result = dataSource.getReadingJournalChanges(sinceEpochMillis = 0L)

            // ----- Assert -----
            result.entities shouldBe emptyList()
            result.newestUpdatedAtEpochMillis shouldBe null
        }

        @Test
        fun `throws and never queries when userIdentityRepository throws`() = runTest {
            // ----- Arrange -----
            val idError = RuntimeException("no user id")

            coEvery {
                userIdentityRepository.requireActiveUserId()
            } throws idError

            // ----- Act -----
            val thrown = shouldThrow<RuntimeException> {
                dataSource.getReadingJournalChanges(sinceEpochMillis = 0L)
            }

            // ----- Assert -----
            thrown shouldBe idError

            coVerify(exactly = 0) {
                apolloClient.safeQuery(query = any<GetReadingJournalChangesQuery>())
            }
        }
    }
}

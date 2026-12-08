package nl.rhaydus.softcover.core.personal.data.repository

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.model.JournalSyncStateEntity
import nl.rhaydus.softcover.core.database.model.ProgressHistoryEntity
import nl.rhaydus.softcover.core.domain.model.JournalSyncMode
import nl.rhaydus.softcover.core.personal.data.datasource.ReadingJournalHistoryLocalDataSource
import nl.rhaydus.softcover.core.personal.data.datasource.ReadingJournalHistoryRemoteDataSource
import nl.rhaydus.softcover.core.personal.data.model.ReadingJournalPull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class ReadingJournalHistoryRepositoryImplTest {
    private class FakeLocal : ReadingJournalHistoryLocalDataSource {
        val rows = mutableListOf<ProgressHistoryEntity>()
        private var nextId = 1L

        fun add(entity: ProgressHistoryEntity): Long {
            val id = nextId++
            rows.add(entity.copy(localId = id))
            return id
        }

        override fun observeByBookId(bookId: Int) = flowOf(rows.filter { it.bookId == bookId })

        var syncState: JournalSyncStateEntity? = null

        override suspend fun getSyncState(): JournalSyncStateEntity? = syncState

        override suspend fun replaceAllSynced(
            entities: List<ProgressHistoryEntity>,
            syncState: JournalSyncStateEntity,
        ) {
            rows.removeAll { it.pending.not() }
            entities.forEach { add(entity = it) }
            this.syncState = syncState
        }

        override suspend fun mergeSynced(
            entities: List<ProgressHistoryEntity>,
            syncState: JournalSyncStateEntity,
        ) {
            rows.removeAll { it.pending.not() && it.remoteId == null }

            entities.forEach { entity ->
                rows.removeAll { it.remoteId == entity.remoteId }
                add(entity = entity)
            }

            this.syncState = syncState
        }
    }

    private class FixedClock(var now: Instant) : Clock {
        override fun now(): Instant = now
    }

    private lateinit var remote: ReadingJournalHistoryRemoteDataSource
    private lateinit var local: FakeLocal
    private lateinit var clock: FixedClock
    private lateinit var repository: ReadingJournalHistoryRepositoryImpl

    @BeforeEach
    fun setUp() {
        remote = mockk()
        local = FakeLocal()
        clock = FixedClock(now = Instant.fromEpochMilliseconds(NOW))

        repository = ReadingJournalHistoryRepositoryImpl(
            readingJournalHistoryRemoteDataSource = remote,
            readingJournalHistoryLocalDataSource = local,
            clock = clock,
        )
    }

    private fun entity(
        actionAtEpochMillis: Long,
        pages: Int?,
        pending: Boolean = false,
        localId: Long = 0L,
        remoteId: Long? = null,
    ): ProgressHistoryEntity = ProgressHistoryEntity(
        localId = localId,
        bookId = 5,
        actionAtEpochMillis = actionAtEpochMillis,
        pages = pages,
        seconds = null,
        pending = pending,
        remoteId = remoteId,
    )

    @Nested
    inner class ObserveReadingJournalHistory {
        @Test
        fun `maps stored rows to entries in the stored order`() = runTest {
            // ----- Arrange -----
            val rows = listOf(
                entity(
                    actionAtEpochMillis = 1_728_122_400_000L,
                    pages = 10,
                ),
                entity(
                    actionAtEpochMillis = 1_728_208_800_000L,
                    pages = 30,
                    pending = true,
                ),
            )

            local.rows.addAll(rows)

            // ----- Act -----
            val result = repository.observeReadingJournalHistory(bookId = 5).first()

            // ----- Assert -----
            result.map { it.pages } shouldBe listOf(
                10,
                30,
            )
        }

        @Test
        fun `emits an empty list when nothing is stored`() = runTest {
            // ----- Arrange -----
            // ----- Act -----
            val result = repository.observeReadingJournalHistory(bookId = 5).first()

            // ----- Assert -----
            result shouldBe emptyList()
        }
    }

    @Nested
    inner class SyncReadingJournal {
        private fun pull(
            vararg entities: ProgressHistoryEntity,
            newestUpdatedAtEpochMillis: Long? = null,
        ) = ReadingJournalPull(
            entities = entities.toList(),
            newestUpdatedAtEpochMillis = newestUpdatedAtEpochMillis,
        )

        private fun recentState(newestUpdatedAtEpochMillis: Long? = NEWEST_SEEN) = JournalSyncStateEntity(
            newestUpdatedAtEpochMillis = newestUpdatedAtEpochMillis,
            lastFullPassAtEpochMillis = NOW - 1.days.inWholeMilliseconds,
        )

        @Test
        fun `pulls everything and stores the state when nothing was synced before`() = runTest {
            // ----- Arrange -----
            coEvery {
                remote.getAllReadingJournalHistory()
            } returns pull(
                entity(
                    actionAtEpochMillis = 1_000L,
                    pages = 4,
                    remoteId = 1L,
                ),
                newestUpdatedAtEpochMillis = NEWEST_SEEN,
            )

            // ----- Act -----
            repository.syncReadingJournal(mode = JournalSyncMode.Auto)

            // ----- Assert -----
            local.rows.map { it.pages } shouldContainExactly listOf(4)

            local.syncState shouldBe JournalSyncStateEntity(
                newestUpdatedAtEpochMillis = NEWEST_SEEN,
                lastFullPassAtEpochMillis = NOW,
            )
        }

        @Test
        fun `fetches only the changes since an hour before the newest seen edit`() = runTest {
            // ----- Arrange -----
            local.syncState = recentState()

            coEvery {
                remote.getReadingJournalChanges(sinceEpochMillis = any())
            } returns pull()

            // ----- Act -----
            repository.syncReadingJournal(mode = JournalSyncMode.Auto)

            // ----- Assert -----
            coVerify(exactly = 1) {
                remote.getReadingJournalChanges(sinceEpochMillis = NEWEST_SEEN - 1.hours.inWholeMilliseconds)
            }

            coVerify(exactly = 0) { remote.getAllReadingJournalHistory() }
        }

        @Test
        fun `merges changed rows by remote id, keeps pending rows and drops synced rows without one`() = runTest {
            // ----- Arrange -----
            local.syncState = recentState()

            local.add(
                entity = entity(
                    actionAtEpochMillis = 1_000L,
                    pages = 10,
                    remoteId = 1L,
                ),
            )

            local.add(
                entity = entity(
                    actionAtEpochMillis = 2_000L,
                    pages = 20,
                    remoteId = 2L,
                ),
            )

            local.add(
                entity = entity(
                    actionAtEpochMillis = 3_000L,
                    pages = 30,
                ),
            )

            local.add(
                entity = entity(
                    actionAtEpochMillis = 4_000L,
                    pages = 40,
                    pending = true,
                ),
            )

            coEvery {
                remote.getReadingJournalChanges(sinceEpochMillis = any())
            } returns pull(
                entity(
                    actionAtEpochMillis = 2_000L,
                    pages = 25,
                    remoteId = 2L,
                ),
                entity(
                    actionAtEpochMillis = 3_000L,
                    pages = 30,
                    remoteId = 3L,
                ),
                newestUpdatedAtEpochMillis = NEWEST_SEEN + 500L,
            )

            // ----- Act -----
            repository.syncReadingJournal(mode = JournalSyncMode.Auto)

            // ----- Assert -----
            local.rows.map { it.pages to it.remoteId }.sortedBy { it.first } shouldContainExactly listOf(
                10 to 1L,
                25 to 2L,
                30 to 3L,
                40 to null,
            )

            local.syncState?.newestUpdatedAtEpochMillis shouldBe NEWEST_SEEN + 500L
        }

        @Test
        fun `syncing the same look-back window twice leaves the same rows`() = runTest {
            // ----- Arrange -----
            local.syncState = recentState()

            coEvery {
                remote.getReadingJournalChanges(sinceEpochMillis = any())
            } returns pull(
                entity(
                    actionAtEpochMillis = 1_000L,
                    pages = 10,
                    remoteId = 1L,
                ),
                newestUpdatedAtEpochMillis = NEWEST_SEEN,
            )

            repository.syncReadingJournal(mode = JournalSyncMode.Auto)

            val afterFirst = local.rows.map { it.pages to it.remoteId }

            // ----- Act -----
            repository.syncReadingJournal(mode = JournalSyncMode.Auto)

            // ----- Assert -----
            local.rows.map { it.pages to it.remoteId } shouldBe afterFirst
            local.syncState?.newestUpdatedAtEpochMillis shouldBe NEWEST_SEEN
        }

        @Test
        fun `keeps the newest seen edit when no changes arrive`() = runTest {
            // ----- Arrange -----
            local.syncState = recentState()

            coEvery {
                remote.getReadingJournalChanges(sinceEpochMillis = any())
            } returns pull()

            // ----- Act -----
            repository.syncReadingJournal(mode = JournalSyncMode.Auto)

            // ----- Assert -----
            local.syncState shouldBe recentState()
        }

        @Test
        fun `falls back to the last full pass when no edit was ever seen`() = runTest {
            // ----- Arrange -----
            val state = recentState(newestUpdatedAtEpochMillis = null)

            local.syncState = state

            coEvery {
                remote.getReadingJournalChanges(sinceEpochMillis = any())
            } returns pull()

            // ----- Act -----
            repository.syncReadingJournal(mode = JournalSyncMode.Auto)

            // ----- Assert -----
            coVerify(exactly = 1) {
                remote.getReadingJournalChanges(
                    sinceEpochMillis = state.lastFullPassAtEpochMillis - 1.hours.inWholeMilliseconds,
                )
            }

            local.syncState shouldBe state
        }

        @Test
        fun `pulls everything again once the last full pass is over seven days old`() = runTest {
            // ----- Arrange -----
            local.syncState = JournalSyncStateEntity(
                newestUpdatedAtEpochMillis = NEWEST_SEEN,
                lastFullPassAtEpochMillis = NOW - 8.days.inWholeMilliseconds,
            )

            coEvery {
                remote.getAllReadingJournalHistory()
            } returns pull(newestUpdatedAtEpochMillis = NEWEST_SEEN)

            // ----- Act -----
            repository.syncReadingJournal(mode = JournalSyncMode.Auto)

            // ----- Assert -----
            coVerify(exactly = 0) { remote.getReadingJournalChanges(sinceEpochMillis = any()) }
            local.syncState?.lastFullPassAtEpochMillis shouldBe NOW
        }

        @Test
        fun `a full sync pulls everything even with a recent full pass`() = runTest {
            // ----- Arrange -----
            local.syncState = recentState()

            local.add(
                entity = entity(
                    actionAtEpochMillis = 1_000L,
                    pages = 10,
                    remoteId = 1L,
                ),
            )

            local.add(
                entity = entity(
                    actionAtEpochMillis = 2_000L,
                    pages = 20,
                    pending = true,
                ),
            )

            coEvery {
                remote.getAllReadingJournalHistory()
            } returns pull(
                entity(
                    actionAtEpochMillis = 3_000L,
                    pages = 30,
                    remoteId = 3L,
                ),
                newestUpdatedAtEpochMillis = NEWEST_SEEN,
            )

            // ----- Act -----
            repository.syncReadingJournal(mode = JournalSyncMode.Full)

            // ----- Assert -----
            local.rows.mapNotNull { it.pages }.sorted() shouldContainExactly listOf(20, 30)
            local.syncState?.lastFullPassAtEpochMillis shouldBe NOW
        }

        @Test
        fun `propagates a remote failure and leaves rows and state untouched`() = runTest {
            // ----- Arrange -----
            local.syncState = recentState()

            local.add(
                entity = entity(
                    actionAtEpochMillis = 1_000L,
                    pages = 10,
                    remoteId = 1L,
                ),
            )

            coEvery {
                remote.getReadingJournalChanges(sinceEpochMillis = any())
            } throws RuntimeException("offline")

            // ----- Act & Assert -----
            shouldThrow<RuntimeException> {
                repository.syncReadingJournal(mode = JournalSyncMode.Auto)
            }

            local.rows.map { it.pages } shouldContainExactly listOf(10)
            local.syncState shouldBe recentState()
        }
    }
}

private const val NOW = 1_800_000_000_000L

private const val NEWEST_SEEN = 1_799_000_000_000L

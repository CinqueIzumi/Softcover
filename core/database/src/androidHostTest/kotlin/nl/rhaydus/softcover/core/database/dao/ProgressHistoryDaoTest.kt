package nl.rhaydus.softcover.core.database.dao

import android.content.Context
import androidx.room.Room
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.database.model.JournalSyncStateEntity
import nl.rhaydus.softcover.core.database.model.ProgressHistoryEntity
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ProgressHistoryDaoTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: SoftcoverDatabase
    private lateinit var dao: ProgressHistoryDao

    @BeforeEach
    fun setUp() {
        val context: Context = mockk(relaxed = true)

        database = SoftcoverDatabase.build(
            builder = Room.inMemoryDatabaseBuilder(context = context),
            queryContext = testDispatcher,
        )

        dao = database.progressHistoryDao()
    }

    @AfterEach
    fun tearDown() {
        database.close()
    }

    private val syncState = JournalSyncStateEntity(
        newestUpdatedAtEpochMillis = 5000,
        lastFullPassAtEpochMillis = 9000,
    )

    private fun row(
        bookId: Int,
        actionAtEpochMillis: Long,
        pages: Int,
        pending: Boolean = false,
        remoteId: Long? = null,
    ): ProgressHistoryEntity = ProgressHistoryEntity(
        bookId = bookId,
        actionAtEpochMillis = actionAtEpochMillis,
        pages = pages,
        seconds = null,
        pending = pending,
        remoteId = remoteId,
    )

    private suspend fun pagesFor(bookId: Int): List<Int?> =
        dao.observeByBookId(bookId = bookId).first().map { it.pages }

    @Nested
    inner class ObserveByBookId {
        @Test
        fun `orders by epoch millis and breaks ties by insertion order`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 3000,
                    pages = 3,
                ),
            )

            dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 1000,
                    pages = 1,
                ),
            )

            dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 1000,
                    pages = 2,
                ),
            )

            // ----- Act -----
            val result = pagesFor(bookId = 1)

            // ----- Assert -----
            result shouldBe listOf(
                1,
                2,
                3,
            )
        }

        @Test
        fun `orders rows less than a second apart by their millis`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 1500,
                    pages = 2,
                ),
            )

            dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 1200,
                    pages = 1,
                ),
            )

            dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 1999,
                    pages = 3,
                ),
            )

            // ----- Act -----
            val result = pagesFor(bookId = 1)

            // ----- Assert -----
            result shouldBe listOf(
                1,
                2,
                3,
            )
        }

        @Test
        fun `only returns rows of the requested book`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 1000,
                    pages = 1,
                ),
            )

            dao.insert(
                entity = row(
                    bookId = 2,
                    actionAtEpochMillis = 1000,
                    pages = 2,
                ),
            )

            // ----- Act -----
            val result = pagesFor(bookId = 2)

            // ----- Assert -----
            result shouldBe listOf(2)
        }

        @Test
        fun `emits an empty list for a book without rows`() = runTest(testDispatcher) {
            // ----- Arrange -----

            // ----- Act -----
            val result = dao.observeByBookId(bookId = 1).first()

            // ----- Assert -----
            result.shouldBeEmpty()
        }
    }

    @Nested
    inner class ReplaceAllSynced {
        @Test
        fun `swaps every book's synced rows for the fetched ones`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 1000,
                    pages = 1,
                ),
            )

            dao.insert(
                entity = row(
                    bookId = 2,
                    actionAtEpochMillis = 1000,
                    pages = 99,
                ),
            )

            // ----- Act -----
            dao.replaceAllSynced(
                entities = listOf(
                    row(
                        bookId = 1,
                        actionAtEpochMillis = 3000,
                        pages = 7,
                    ),
                    row(
                        bookId = 2,
                        actionAtEpochMillis = 3000,
                        pages = 8,
                    ),
                ),
                syncState = syncState,
            )

            // ----- Assert -----
            pagesFor(bookId = 1) shouldBe listOf(7)
            pagesFor(bookId = 2) shouldBe listOf(8)
        }

        @Test
        fun `clears the synced rows of a book absent from the fetch`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 1000,
                    pages = 1,
                ),
            )

            dao.insert(
                entity = row(
                    bookId = 2,
                    actionAtEpochMillis = 1000,
                    pages = 99,
                ),
            )

            // ----- Act -----
            dao.replaceAllSynced(
                entities = listOf(
                    row(
                        bookId = 1,
                        actionAtEpochMillis = 3000,
                        pages = 7,
                    ),
                ),
                syncState = syncState,
            )

            // ----- Assert -----
            pagesFor(bookId = 2).shouldBeEmpty()
        }

        @Test
        fun `keeps the pending rows of every book`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 1000,
                    pages = 1,
                ),
            )

            dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 2000,
                    pages = 2,
                    pending = true,
                ),
            )

            dao.insert(
                entity = row(
                    bookId = 2,
                    actionAtEpochMillis = 2000,
                    pages = 3,
                    pending = true,
                ),
            )

            // ----- Act -----
            dao.replaceAllSynced(
                entities = listOf(
                ),
                syncState = syncState,
            )

            // ----- Assert -----
            pagesFor(bookId = 1) shouldBe listOf(2)
            pagesFor(bookId = 2) shouldBe listOf(3)
        }

        @Test
        fun `running twice with the same fetched rows leaves each row once`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 1000,
                    pages = 1,
                ),
            )

            // ----- Act -----
            dao.replaceAllSynced(
                entities = listOf(
                    row(
                        bookId = 1,
                        actionAtEpochMillis = 3000,
                        pages = 7,
                    ),
                ),
                syncState = syncState,
            )

            dao.replaceAllSynced(
                entities = listOf(
                    row(
                        bookId = 1,
                        actionAtEpochMillis = 3000,
                        pages = 7,
                    ),
                ),
                syncState = syncState,
            )

            // ----- Assert -----
            pagesFor(bookId = 1) shouldBe listOf(7)
        }

        @Test
        fun `stores the sync state, replacing the previous one`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.replaceAllSynced(
                entities = emptyList(),
                syncState = syncState,
            )

            val newer = JournalSyncStateEntity(
                newestUpdatedAtEpochMillis = 7000,
                lastFullPassAtEpochMillis = 20000,
            )

            // ----- Act -----
            dao.replaceAllSynced(
                entities = emptyList(),
                syncState = newer,
            )

            // ----- Assert -----
            dao.getJournalSyncState() shouldBe newer
        }
    }

    @Nested
    inner class MergeSynced {
        @Test
        fun `replaces a row with the same remote id and keeps the others`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.insertAll(
                entities = listOf(
                    row(
                        bookId = 1,
                        actionAtEpochMillis = 1000,
                        pages = 10,
                        remoteId = 100L,
                    ),
                    row(
                        bookId = 1,
                        actionAtEpochMillis = 2000,
                        pages = 20,
                        remoteId = 200L,
                    ),
                ),
            )

            // ----- Act -----
            dao.mergeSynced(
                entities = listOf(
                    row(
                        bookId = 1,
                        actionAtEpochMillis = 2000,
                        pages = 25,
                        remoteId = 200L,
                    ),
                    row(
                        bookId = 1,
                        actionAtEpochMillis = 3000,
                        pages = 30,
                        remoteId = 300L,
                    ),
                ),
                syncState = syncState,
            )

            // ----- Assert -----
            pagesFor(bookId = 1) shouldBe listOf(10, 25, 30)
        }

        @Test
        fun `merging the same rows twice leaves each row once`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val fetched = listOf(
                row(
                    bookId = 1,
                    actionAtEpochMillis = 1000,
                    pages = 10,
                    remoteId = 100L,
                ),
            )

            // ----- Act -----
            dao.mergeSynced(
                entities = fetched,
                syncState = syncState,
            )

            dao.mergeSynced(
                entities = fetched,
                syncState = syncState,
            )

            // ----- Assert -----
            pagesFor(bookId = 1) shouldBe listOf(10)
        }

        @Test
        fun `drops synced rows without a remote id and keeps pending ones`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 1000,
                    pages = 10,
                ),
            )

            dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 2000,
                    pages = 20,
                    pending = true,
                ),
            )

            // ----- Act -----
            dao.mergeSynced(
                entities = listOf(
                    row(
                        bookId = 1,
                        actionAtEpochMillis = 1000,
                        pages = 10,
                        remoteId = 100L,
                    ),
                ),
                syncState = syncState,
            )

            // ----- Assert -----
            dao.observeByBookId(bookId = 1).first().map { it.pages to it.remoteId } shouldBe listOf(
                10 to 100L,
                20 to null,
            )
        }

        @Test
        fun `stores the sync state`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val fetched = emptyList<ProgressHistoryEntity>()

            // ----- Act -----
            dao.mergeSynced(
                entities = fetched,
                syncState = syncState,
            )

            // ----- Assert -----
            dao.getJournalSyncState() shouldBe syncState
        }
    }

    @Nested
    inner class MarkSynced {
        @Test
        fun `clears pending on that row only`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val firstId = dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 1000,
                    pages = 1,
                    pending = true,
                ),
            )

            dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 2000,
                    pages = 2,
                    pending = true,
                ),
            )

            // ----- Act -----
            dao.markSynced(localId = firstId)

            // ----- Assert -----
            dao.observeByBookId(bookId = 1).first().map { it.pending } shouldBe listOf(
                false,
                true,
            )
        }
    }

    @Nested
    inner class DeleteById {
        @Test
        fun `removes only the targeted row`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val firstId = dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 1000,
                    pages = 1,
                ),
            )

            dao.insert(
                entity = row(
                    bookId = 1,
                    actionAtEpochMillis = 2000,
                    pages = 2,
                ),
            )

            // ----- Act -----
            dao.deleteById(localId = firstId)

            // ----- Assert -----
            pagesFor(bookId = 1) shouldBe listOf(2)
        }
    }
}

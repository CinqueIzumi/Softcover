package nl.rhaydus.softcover.core.database.privaterecord

import android.content.Context
import androidx.room.Room
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.PrivateRecordDatabase
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookDeadlineEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookTraitsEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateNewRecommenderLink
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateReadingSessionEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateRecommenderEntity
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class PrivateRecordUserIsolationTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: PrivateRecordDatabase

    @BeforeEach
    fun setUp() {
        val context: Context = mockk(relaxed = true)

        database = PrivateRecordDatabase.build(
            builder = Room.inMemoryDatabaseBuilder(context = context),
            queryContext = testDispatcher,
        )
    }

    @AfterEach
    fun tearDown() {
        database.close()
    }

    @Nested
    inner class Delete {
        @Test
        fun `isolates traits per user for the same bookId`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val dao = database.bookTraitsDao()

            val userOneTraits = PrivateBookTraitsEntity(
                userId = 1,
                bookId = 100,
                pace = "FAST",
                updatedAt = 10L,
            )

            val userTwoTraits = PrivateBookTraitsEntity(
                userId = 2,
                bookId = 100,
                pace = "SLOW",
                updatedAt = 20L,
            )

            dao.upsert(userOneTraits)
            dao.upsert(userTwoTraits)

            // ----- Act -----
            dao.delete(
                userId = 1,
                bookId = 100,
            )

            // ----- Assert -----
            dao.get(
                userId = 1,
                bookId = 100,
            ).shouldBeNull()

            dao.get(
                userId = 2,
                bookId = 100,
            ) shouldBe userTwoTraits
        }
    }

    @Nested
    inner class DeleteByBookId {
        @Test
        fun `isolates deadlines per user for the same bookId`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val dao = database.bookDeadlineDao()

            val first = PrivateBookDeadlineEntity(
                userId = 1,
                bookId = 100,
                deadlineDate = "2026-12-20",
                setAt = "2026-12-01",
                initialPerDay = 10f,
                unit = "PAGES",
            )

            val second = PrivateBookDeadlineEntity(
                userId = 2,
                bookId = 100,
                deadlineDate = "2027-01-15",
                setAt = "2026-12-02",
                initialPerDay = 20f,
                unit = "PAGES",
            )

            dao.upsert(first)
            dao.upsert(second)

            // ----- Act -----
            dao.deleteByBookId(
                userId = 1,
                bookId = 100,
            )

            // ----- Assert -----
            dao.observeByBookId(
                userId = 1,
                bookId = 100,
            ).first().shouldBeNull()

            dao.observeByBookId(
                userId = 2,
                bookId = 100,
            ).first() shouldBe second
        }
    }

    @Nested
    inner class ObserveActive {
        @Test
        fun `observeActive only returns active session for requested user`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val dao = database.readingSessionDao()

            val userOneSessionId = dao.insert(
                PrivateReadingSessionEntity(
                    userId = 1,
                    bookId = 100,
                    startedAt = "2026-12-10T10:00:00Z",
                    endedAt = null,
                    startPage = 5,
                    endPage = null,
                    startSeconds = null,
                    endSeconds = null,
                ),
            )

            val userTwoSessionId = dao.insert(
                PrivateReadingSessionEntity(
                    userId = 2,
                    bookId = 200,
                    startedAt = "2026-12-10T11:00:00Z",
                    endedAt = null,
                    startPage = 10,
                    endPage = null,
                    startSeconds = null,
                    endSeconds = null,
                ),
            )

            // ----- Act -----
            val userOneActive = dao.observeActive(userId = 1).first()
            val userTwoActive = dao.observeActive(userId = 2).first()
            val userThreeActive = dao.observeActive(userId = 3).first()

            // ----- Assert -----
            userOneActive?.id shouldBe userOneSessionId
            userTwoActive?.id shouldBe userTwoSessionId
            userThreeActive.shouldBeNull()
        }
    }

    @Nested
    inner class SaveForBook {
        @Test
        fun `allows same nameKey per user and scopes saveForBook and delete to user`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val dao = database.recommendersDao()

            dao.saveForBook(
                userId = 1,
                bookId = 100,
                existing = emptyList(),
                newPeople = listOf(
                    PrivateNewRecommenderLink(
                        recommender = PrivateRecommenderEntity(
                            userId = 1,
                            name = "Sam",
                            nameKey = "sam",
                            note = "User 1",
                        ),
                        note = "Note 1",
                    ),
                ),
                unlinkedPeople = emptyList(),
            )

            dao.saveForBook(
                userId = 2,
                bookId = 100,
                existing = emptyList(),
                newPeople = listOf(
                    PrivateNewRecommenderLink(
                        recommender = PrivateRecommenderEntity(
                            userId = 2,
                            name = "Sam",
                            nameKey = "sam",
                            note = "User 2",
                        ),
                        note = "Note 2",
                    ),
                ),
                unlinkedPeople = emptyList(),
            )

            val userOneRecommender = dao.observeAll(userId = 1).first().single()

            // ----- Act -----
            dao.saveForBook(
                userId = 1,
                bookId = 100,
                existing = emptyList(),
                newPeople = emptyList(),
                unlinkedPeople = emptyList(),
            )

            dao.delete(
                userId = 2,
                id = userOneRecommender.id,
            )

            // ----- Assert -----
            dao.observeForBook(
                userId = 1,
                bookId = 100,
            ).first() shouldContainExactly emptyList()

            dao.observeAll(userId = 2).first().map { it.note } shouldContainExactlyInAnyOrder listOf("User 2")

            dao.observeForBook(
                userId = 2,
                bookId = 100,
            ).first().map { it.note } shouldContainExactly listOf("Note 2")
        }
    }
}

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
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.database.dao.insertShelvedBook
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookCopyEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookDeadlineEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookMoodEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookTraitsEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateDidNotFinishReasonsEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateMoodMomentEntity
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

    @Nested
    inner class DeleteAllLocalData {
        @Test
        fun `deleteAllLocalData on SoftcoverDatabase preserves all nine private tables`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val context: Context = mockk(relaxed = true)
            val userId = 42
            val bookId = 100

            val softcoverDatabase = SoftcoverDatabase.build(
                builder = Room.inMemoryDatabaseBuilder(context = context),
                queryContext = testDispatcher,
            )

            try {
                val traits = PrivateBookTraitsEntity(
                    userId = userId,
                    bookId = bookId,
                    pace = "fast",
                    updatedAt = 10L,
                )

                val copy = PrivateBookCopyEntity(
                    userId = userId,
                    bookId = bookId,
                    source = "library",
                    updatedAt = 20L,
                )

                val dnfReasons = PrivateDidNotFinishReasonsEntity(
                    userId = userId,
                    bookId = bookId,
                    notTheRightTime = true,
                    notMyKindOfWriting = false,
                    tooSlow = false,
                    lostInterest = false,
                    unwantedContent = false,
                    ownWords = "later",
                    updatedAt = 30L,
                )

                val mood = PrivateBookMoodEntity(
                    userId = userId,
                    bookId = bookId,
                    word = "tense",
                    isOwn = false,
                    strength = 2,
                )

                val deadline = PrivateBookDeadlineEntity(
                    userId = userId,
                    bookId = bookId,
                    deadlineDate = "2026-12-31",
                    setAt = "2026-12-01",
                    initialPerDay = 12f,
                    unit = "PAGES",
                )

                database.bookTraitsDao().upsert(traits)
                database.bookCopyDao().upsert(copy)
                database.didNotFinishReasonsDao().upsert(dnfReasons)
                database.bookMoodsDao().insertAll(listOf(mood))

                val momentId = database.moodMomentsDao().insert(
                    PrivateMoodMomentEntity(
                        userId = userId,
                        bookId = bookId,
                        word = "hopeful",
                        isOwn = false,
                        strength = 1,
                        percent = 25,
                        recordedAt = 40L,
                    ),
                )

                database.recommendersDao().saveForBook(
                    userId = userId,
                    bookId = bookId,
                    existing = emptyList(),
                    newPeople = listOf(
                        PrivateNewRecommenderLink(
                            recommender = PrivateRecommenderEntity(
                                userId = userId,
                                name = "Sam",
                                nameKey = "sam",
                                note = "friend",
                            ),
                            note = "recommended",
                        ),
                    ),
                    unlinkedPeople = emptyList(),
                )

                database.bookDeadlineDao().upsert(deadline)

                val sessionId = database.readingSessionDao().insert(
                    PrivateReadingSessionEntity(
                        userId = userId,
                        bookId = bookId,
                        startedAt = "2026-12-01T09:00:00Z",
                        endedAt = null,
                        startPage = 1,
                        endPage = null,
                        startSeconds = null,
                        endSeconds = null,
                    ),
                )

                softcoverDatabase.bookDao().insertShelvedBook(
                    id = bookId,
                    statusCode = 2,
                )

                // ----- Act -----
                softcoverDatabase.bookDao().deleteAllLocalData()

                // ----- Assert -----
                softcoverDatabase.bookDao().getBookById(id = bookId).shouldBeNull()
                database.bookTraitsDao().observeAll(userId = userId).first() shouldContainExactly listOf(traits)
                database.bookCopyDao().observeAll(userId = userId).first() shouldContainExactly listOf(copy)

                database.didNotFinishReasonsDao()
                    .observeAll(userId = userId)
                    .first() shouldContainExactly listOf(dnfReasons)

                database.bookMoodsDao().observeAll(userId = userId).first() shouldContainExactly listOf(mood)

                database.moodMomentsDao()
                    .observeAll(userId = userId)
                    .first()
                    .map { it.id } shouldContainExactly listOf(momentId)

                database.recommendersDao()
                    .observeAll(userId = userId)
                    .first()
                    .map { it.nameKey } shouldContainExactly listOf("sam")

                database.recommendersDao()
                    .observeAllBookRecommendations(userId = userId)
                    .first()
                    .map { it.note } shouldContainExactly listOf("recommended")

                database.bookDeadlineDao().observeAll(userId = userId).first() shouldContainExactly listOf(deadline)

                database.readingSessionDao()
                    .observeAll(userId = userId)
                    .first()
                    .map { it.id } shouldContainExactly listOf(sessionId)
            } finally {
                softcoverDatabase.close()
            }
        }
    }
}

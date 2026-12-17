package nl.rhaydus.softcover.core.database.privaterecord

import android.content.Context
import androidx.room.Room
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.PrivateRecordDatabase
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateRecordOwnershipDao
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookCopyEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookDeadlineEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookMoodEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookRecommendationEntity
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

class PrivateRecordOwnershipDaoTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: PrivateRecordDatabase
    private lateinit var ownershipDao: PrivateRecordOwnershipDao

    @BeforeEach
    fun setUp() {
        val context: Context = mockk(relaxed = true)

        database = PrivateRecordDatabase.build(
            builder = Room.inMemoryDatabaseBuilder(context = context),
            queryContext = testDispatcher,
        )

        ownershipDao = database.ownershipDao()
    }

    @AfterEach
    fun tearDown() {
        database.close()
    }

    private suspend fun seedRowsAcrossAllTables(userId: Int) {
        database.bookTraitsDao().upsert(
            PrivateBookTraitsEntity(
                userId = userId,
                bookId = 1,
                pace = "FAST",
                updatedAt = 10L,
            ),
        )

        database.bookCopyDao().upsert(
            PrivateBookCopyEntity(
                userId = userId,
                bookId = 1,
                source = "BOOKSHOP",
                updatedAt = 20L,
            ),
        )

        database.didNotFinishReasonsDao().upsert(
            PrivateDidNotFinishReasonsEntity(
                userId = userId,
                bookId = 2,
                notTheRightTime = true,
                notMyKindOfWriting = false,
                tooSlow = false,
                lostInterest = false,
                unwantedContent = false,
                updatedAt = 30L,
            ),
        )

        database.bookMoodsDao().insertAll(
            listOf(
                PrivateBookMoodEntity(
                    userId = userId,
                    bookId = 1,
                    word = "cozy",
                    isOwn = true,
                ),
            ),
        )

        database.moodMomentsDao().insert(
            PrivateMoodMomentEntity(
                userId = userId,
                bookId = 1,
                word = "hopeful",
                isOwn = true,
                recordedAt = 40L,
            ),
        )

        database.recommendersDao().saveForBook(
            userId = userId,
            bookId = 1,
            existing = emptyList(),
            newPeople = listOf(
                PrivateNewRecommenderLink(
                    recommender = PrivateRecommenderEntity(
                        userId = userId,
                        name = "Sam",
                        nameKey = "sam",
                        note = null,
                    ),
                    note = "Must read",
                ),
            ),
            unlinkedPeople = emptyList(),
        )

        database.bookDeadlineDao().upsert(
            PrivateBookDeadlineEntity(
                userId = userId,
                bookId = 1,
                deadlineDate = "2026-12-31",
                setAt = "2026-12-01",
                initialPerDay = 15f,
                unit = "PAGES",
            ),
        )

        database.readingSessionDao().insert(
            PrivateReadingSessionEntity(
                userId = userId,
                bookId = 1,
                startedAt = "2026-12-01T10:00:00Z",
                endedAt = null,
                startPage = 1,
                endPage = null,
                startSeconds = null,
                endSeconds = null,
            ),
        )
    }

    @Nested
    inner class HasUnclaimedLegacyRows {
        @Test
        fun `returns false on empty db, true with unclaimed rows, and false once claimed`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val emptyResult = ownershipDao.hasUnclaimedLegacyRows()
            seedRowsAcrossAllTables(userId = PrivateRecordDatabase.LEGACY_UNCLAIMED_USER_ID)
            val beforeClaim = ownershipDao.hasUnclaimedLegacyRows()

            // ----- Act -----
            ownershipDao.claimLegacyRows(userId = 42)
            val afterClaim = ownershipDao.hasUnclaimedLegacyRows()

            // ----- Assert -----
            emptyResult.shouldBeFalse()
            beforeClaim.shouldBeTrue()
            afterClaim.shouldBeFalse()
        }
    }

    @Nested
    inner class ClaimLegacyRows {
        @Test
        fun `moves all nine tables to the signed-in user and preserves recommender FK integrity`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val legacyUserId = PrivateRecordDatabase.LEGACY_UNCLAIMED_USER_ID
            seedRowsAcrossAllTables(userId = legacyUserId)

            database.bookTraitsDao().upsert(
                PrivateBookTraitsEntity(
                    userId = 99,
                    bookId = 1,
                    pace = "SLOW",
                    updatedAt = 50L,
                ),
            )

            // ----- Act -----
            ownershipDao.claimLegacyRows(userId = 42)

            // ----- Assert -----
            database.bookTraitsDao().get(
                userId = 42,
                bookId = 1,
            )?.pace shouldBe "FAST"

            database.bookTraitsDao().get(
                userId = 99,
                bookId = 1,
            )?.pace shouldBe "SLOW"

            database.bookCopyDao().observeAll(userId = 42).first().size shouldBe 1
            database.didNotFinishReasonsDao().observeAll(userId = 42).first().size shouldBe 1
            database.bookMoodsDao().observeAll(userId = 42).first().size shouldBe 1
            database.moodMomentsDao().observeAll(userId = 42).first().size shouldBe 1
            database.bookDeadlineDao().observeAll(userId = 42).first().size shouldBe 1
            database.readingSessionDao().observeAll(userId = 42).first().size shouldBe 1

            val claimedRecommenders = database.recommendersDao().observeAll(userId = 42).first()
            claimedRecommenders.map { it.nameKey } shouldContainExactly listOf("sam")
            database.recommendersDao().observeAllBookRecommendations(userId = 42).first().size shouldBe 1

            database.recommendersDao().delete(
                userId = 42,
                id = claimedRecommenders.single().id,
            )

            database.recommendersDao().observeAllBookRecommendations(userId = 42).first().shouldBeEmpty()
            database.bookTraitsDao().observeAll(userId = legacyUserId).first().shouldBeEmpty()
        }

        @Test
        fun `keeps existing user rows on collision and moves legacy links to the existing recommender`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val legacyUserId = PrivateRecordDatabase.LEGACY_UNCLAIMED_USER_ID

            database.bookTraitsDao().upsert(
                PrivateBookTraitsEntity(
                    userId = 42,
                    bookId = 1,
                    pace = "EXISTING",
                    updatedAt = 200L,
                ),
            )

            database.bookTraitsDao().upsert(
                PrivateBookTraitsEntity(
                    userId = legacyUserId,
                    bookId = 1,
                    pace = "LEGACY",
                    updatedAt = 100L,
                ),
            )

            val existingRecommenderId = database.recommendersDao().insert(
                PrivateRecommenderEntity(
                    userId = 42,
                    name = "Sam",
                    nameKey = "sam",
                    note = "Existing",
                ),
            )

            val legacyRecommenderId = database.recommendersDao().insert(
                PrivateRecommenderEntity(
                    userId = legacyUserId,
                    name = "Sam",
                    nameKey = "sam",
                    note = "Legacy",
                ),
            )

            database.recommendersDao().insertAllBookRecommendations(
                listOf(
                    PrivateBookRecommendationEntity(
                        userId = legacyUserId,
                        bookId = 10,
                        recommenderId = legacyRecommenderId,
                        note = "Old link",
                    ),
                    PrivateBookRecommendationEntity(
                        userId = legacyUserId,
                        bookId = 11,
                        recommenderId = legacyRecommenderId,
                        note = "Legacy duplicate",
                    ),
                    PrivateBookRecommendationEntity(
                        userId = 42,
                        bookId = 11,
                        recommenderId = existingRecommenderId,
                        note = "Existing link",
                    ),
                ),
            )

            // ----- Act -----
            ownershipDao.claimLegacyRows(userId = 42)

            // ----- Assert -----
            database.bookTraitsDao().get(
                userId = 42,
                bookId = 1,
            )?.pace shouldBe "EXISTING"

            database.recommendersDao().observeAll(userId = 42).first().map { it.id } shouldContainExactly listOf(existingRecommenderId)

            database.recommendersDao().observeAllBookRecommendations(userId = 42).first() shouldContainExactlyInAnyOrder listOf(
                PrivateBookRecommendationEntity(
                    userId = 42,
                    bookId = 10,
                    recommenderId = existingRecommenderId,
                    note = "Old link",
                ),
                PrivateBookRecommendationEntity(
                    userId = 42,
                    bookId = 11,
                    recommenderId = existingRecommenderId,
                    note = "Existing link",
                ),
            )

            ownershipDao.hasUnclaimedLegacyRows().shouldBeFalse()
        }

        @Test
        fun `rejects zero, negative, and matching legacy user ids`() = runTest(testDispatcher) {
            // ----- Arrange -----
            seedRowsAcrossAllTables(userId = PrivateRecordDatabase.LEGACY_UNCLAIMED_USER_ID)

            // ----- Act & Assert -----
            shouldThrow<IllegalArgumentException> {
                ownershipDao.claimLegacyRows(userId = 0)
            }

            shouldThrow<IllegalArgumentException> {
                ownershipDao.claimLegacyRows(userId = -1)
            }

            shouldThrow<IllegalArgumentException> {
                ownershipDao.claimLegacyRows(
                    userId = 42,
                    legacyUserId = 42,
                )
            }

            ownershipDao.hasUnclaimedLegacyRows().shouldBeTrue()
        }
    }

    @Nested
    inner class DeleteUserRows {
        private suspend fun rowCounts(userId: Int): List<Int> = listOf(
            database.bookTraitsDao().observeAll(userId = userId).first().size,
            database.bookCopyDao().observeAll(userId = userId).first().size,
            database.didNotFinishReasonsDao().observeAll(userId = userId).first().size,
            database.bookMoodsDao().observeAll(userId = userId).first().size,
            database.moodMomentsDao().observeAll(userId = userId).first().size,
            database.recommendersDao().observeAll(userId = userId).first().size,
            database.recommendersDao().observeAllBookRecommendations(userId = userId).first().size,
            database.bookDeadlineDao().observeAll(userId = userId).first().size,
            database.readingSessionDao().observeAll(userId = userId).first().size,
        )

        @Test
        fun `deletes the user's and the unclaimed rows and keeps every other user's`() = runTest(testDispatcher) {
            // ----- Arrange -----
            seedRowsAcrossAllTables(userId = 42)
            seedRowsAcrossAllTables(userId = 99)
            seedRowsAcrossAllTables(userId = PrivateRecordDatabase.LEGACY_UNCLAIMED_USER_ID)

            // ----- Act -----
            ownershipDao.deleteUserRows(userId = 42)

            // ----- Assert -----
            rowCounts(userId = 42) shouldBe List(9) { 0 }
            rowCounts(userId = 99) shouldBe List(9) { 1 }
            ownershipDao.hasUnclaimedLegacyRows().shouldBeFalse()
        }
    }
}

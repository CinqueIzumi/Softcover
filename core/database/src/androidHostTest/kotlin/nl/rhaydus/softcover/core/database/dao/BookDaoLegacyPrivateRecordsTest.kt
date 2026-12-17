package nl.rhaydus.softcover.core.database.dao

import android.content.Context
import androidx.room.Room
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.database.model.BookCopyEntity
import nl.rhaydus.softcover.core.database.model.BookDeadlineEntity
import nl.rhaydus.softcover.core.database.model.BookMoodEntity
import nl.rhaydus.softcover.core.database.model.BookRecommendationEntity
import nl.rhaydus.softcover.core.database.model.BookTraitsEntity
import nl.rhaydus.softcover.core.database.model.DidNotFinishReasonsEntity
import nl.rhaydus.softcover.core.database.model.MoodMomentEntity
import nl.rhaydus.softcover.core.database.model.ReadingSessionEntity
import nl.rhaydus.softcover.core.database.model.RecommenderEntity
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BookDaoLegacyPrivateRecordsTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: SoftcoverDatabase

    @BeforeEach
    fun setUp() {
        val context: Context = mockk(relaxed = true)

        database = SoftcoverDatabase.build(
            builder = Room.inMemoryDatabaseBuilder(context = context),
            queryContext = testDispatcher,
        )
    }

    @AfterEach
    fun tearDown() {
        database.close()
    }

    private suspend fun seedAllTables() {
        database.bookTraitsDao().upsert(
            BookTraitsEntity(
                bookId = 1,
                pace = "FAST",
                updatedAt = 10L,
            ),
        )

        database.bookCopyDao().upsert(
            BookCopyEntity(
                bookId = 1,
                source = "library",
                updatedAt = 20L,
            ),
        )

        database.didNotFinishReasonsDao().upsert(
            DidNotFinishReasonsEntity(
                bookId = 1,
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
                BookMoodEntity(
                    bookId = 1,
                    word = "cozy",
                    isOwn = true,
                ),
            ),
        )

        database.moodMomentsDao().insert(
            MoodMomentEntity(
                bookId = 1,
                word = "hopeful",
                isOwn = true,
                recordedAt = 40L,
            ),
        )

        val recommenderId = database.recommendersDao().insert(
            RecommenderEntity(
                name = "Sam",
                nameKey = "sam",
                note = null,
            ),
        )

        database.recommendersDao().insertAllBookRecommendations(
            listOf(
                BookRecommendationEntity(
                    bookId = 1,
                    recommenderId = recommenderId,
                    note = null,
                ),
            ),
        )

        database.bookDeadlineDao().upsert(
            BookDeadlineEntity(
                bookId = 1,
                deadlineDate = "2026-12-31",
                setAt = "2026-12-01",
                initialPerDay = 15f,
                unit = "PAGES",
            ),
        )

        database.readingSessionDao().insert(
            ReadingSessionEntity(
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

    private suspend fun rowCounts(): List<Int> = listOf(
        database.bookTraitsDao().observeAll().first().size,
        database.bookCopyDao().observeAll().first().size,
        database.didNotFinishReasonsDao().observeAll().first().size,
        database.bookMoodsDao().observeAll().first().size,
        database.moodMomentsDao().observeAll().first().size,
        database.recommendersDao().observeAll().first().size,
        database.recommendersDao().observeAllBookRecommendations().first().size,
        database.bookDeadlineDao().observeAll().first().size,
        database.readingSessionDao().observeAll().first().size,
    )

    @Nested
    inner class DeleteLegacyPrivateRecords {
        @Test
        fun `empties all nine legacy tables`() = runTest(testDispatcher) {
            // ----- Arrange -----
            seedAllTables()
            val before = rowCounts()

            // ----- Act -----
            database.bookDao().deleteLegacyPrivateRecords()

            // ----- Assert -----
            before shouldBe List(9) { 1 }
            rowCounts() shouldBe List(9) { 0 }
        }
    }
}

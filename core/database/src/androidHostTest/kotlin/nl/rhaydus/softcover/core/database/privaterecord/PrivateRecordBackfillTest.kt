package nl.rhaydus.softcover.core.database.privaterecord

import android.content.Context
import androidx.room.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteException
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.PrivateRecordDatabase
import nl.rhaydus.softcover.core.database.migration.ExportedSchema
import nl.rhaydus.softcover.core.database.migration.countRows
import nl.rhaydus.softcover.core.database.migration.snapshot
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookCopyEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookDeadlineEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookMoodEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookRecommendationEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookTraitsEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateDidNotFinishReasonsEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateMoodMomentEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateReadingSessionEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateRecommenderEntity
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class PrivateRecordBackfillTest {
    @TempDir
    lateinit var tempDir: File

    private val testDispatcher = StandardTestDispatcher()

    private fun openPrivateDb(
        dbFile: File,
        legacyFile: File?,
    ): PrivateRecordDatabase {
        val context: Context = mockk(relaxed = true)

        every {
            context.applicationContext
        } returns context

        every {
            context.getDatabasePath(any())
        } returns dbFile

        return PrivateRecordDatabase.build(
            builder = Room.databaseBuilder(
                context = context,
                name = dbFile.absolutePath,
            ),
            queryContext = testDispatcher,
            legacyDatabasePath = legacyFile?.absolutePath,
        )
    }

    private fun withSqlite(
        file: File,
        block: (SQLiteConnection) -> Unit,
    ) {
        val connection = BundledSQLiteDriver().open(file.absolutePath)

        try {
            block(connection)
        } finally {
            connection.close()
        }
    }

    private fun seedLegacyV79Database(file: File) {
        val schema79 = ExportedSchema.load(version = 79)

        withSqlite(file) { connection ->
            schema79.createIn(connection)

            connection.execSQL(
                "INSERT INTO book_traits (bookId, pace, plotCharacterBalance, likeable, believable, " +
                    "wellDeveloped, multiLayered, definedByFlaws, bipoc, lgbtq, writingStyle, " +
                    "vivid, poetic, unconventional, updatedAt) " +
                    "VALUES (101, 'FAST', 3, 'YES', NULL, 'YES', 'NO', NULL, 'YES', NULL, 'RICH', 1, 0, 1, 1000)",
            )

            connection.execSQL(
                "INSERT INTO book_copies (bookId, source, customSource, updatedAt, priceThousandths, priceCurrency) " +
                    "VALUES (101, 'BOOKSHOP', 'Indie Store', 2000, 19950, 'EUR'), " +
                    "(102, NULL, NULL, 2500, NULL, NULL)",
            )

            connection.execSQL(
                "INSERT INTO did_not_finish_reasons (bookId, notTheRightTime, notMyKindOfWriting, tooSlow, " +
                    "lostInterest, unwantedContent, ownWords, updatedAt) " +
                    "VALUES (103, 1, 0, 1, 0, 0, 'Too dense right now', 3000)",
            )

            connection.execSQL(
                "INSERT INTO book_moods (bookId, word, isOwn, strength) " +
                    "VALUES (101, 'cozy', 1, 3), (101, 'bleak', 0, NULL)",
            )

            connection.execSQL(
                "INSERT INTO mood_moments (id, bookId, word, isOwn, strength, percent, page, seconds, recordedAt) " +
                    "VALUES (7, 101, 'hopeful', 1, 2, 45, 180, NULL, 4000)",
            )

            connection.execSQL(
                "INSERT INTO recommenders (id, name, nameKey, note) " +
                    "VALUES (11, 'Sam', 'sam', 'Book club'), (12, 'Alex', 'alex', NULL)",
            )

            connection.execSQL(
                "INSERT INTO book_recommendations (bookId, recommenderId, note) " +
                    "VALUES (101, 11, 'Read this first'), (102, 12, NULL)",
            )

            connection.execSQL(
                "INSERT INTO book_deadlines (bookId, deadlineDate, setAt, initialPerDay, unit) " +
                    "VALUES (101, '2026-12-31', '2026-12-01', 25.5, 'PAGES')",
            )

            connection.execSQL(
                "INSERT INTO reading_sessions (id, bookId, startedAt, endedAt, startPage, endPage, " +
                    "startSeconds, endSeconds, pausedSeconds, lastPausedAt) " +
                    "VALUES (55, 101, '2026-12-10T10:00:00Z', NULL, 10, NULL, NULL, NULL, 90, '2026-12-10T10:15:00Z')",
            )
        }
    }

    @Nested
    inner class Build {
        @Test
        fun `opens cleanly with empty tables and does not create legacy db when legacy file is absent`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val privateFile = File(
                tempDir,
                PrivateRecordDatabase.DATABASE_FILE_NAME,
            )

            val missingLegacy = File(
                tempDir,
                "books.db",
            )

            val database = openPrivateDb(
                dbFile = privateFile,
                legacyFile = missingLegacy,
            )

            // ----- Act -----
            val hasUnclaimed = try {
                database.ownershipDao().hasUnclaimedLegacyRows()
            } finally {
                database.close()
            }

            // ----- Assert -----
            hasUnclaimed.shouldBeFalse()
            missingLegacy.exists().shouldBeFalse()
        }

        @Test
        fun `throws when the legacy db cannot be opened and copies it on the next open`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val privateFile = File(
                tempDir,
                PrivateRecordDatabase.DATABASE_FILE_NAME,
            )

            val legacyFile = File(
                tempDir,
                "books.db",
            )

            seedLegacyV79Database(legacyFile)
            legacyFile.setWritable(false)
            legacyFile.setReadable(false)

            val failingDatabase = openPrivateDb(
                dbFile = privateFile,
                legacyFile = legacyFile,
            )

            // ----- Act -----
            try {
                shouldThrow<SQLiteException> {
                    failingDatabase.ownershipDao().hasUnclaimedLegacyRows()
                }
            } finally {
                failingDatabase.close()
                legacyFile.setReadable(true)
                legacyFile.setWritable(true)
            }

            val reopenedDatabase = openPrivateDb(
                dbFile = privateFile,
                legacyFile = legacyFile,
            )

            val traits = try {
                reopenedDatabase
                    .bookTraitsDao()
                    .observeAll(userId = PrivateRecordDatabase.LEGACY_UNCLAIMED_USER_ID)
                    .first()
            } finally {
                reopenedDatabase.close()
            }

            // ----- Assert -----
            traits.map { it.bookId } shouldContainExactly listOf(101)
        }

        @Test
        fun `copies all nine private tables under unclaimed user id without altering legacy db`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val legacyFile = File(
                tempDir,
                "books.db",
            )

            val privateFile = File(
                tempDir,
                PrivateRecordDatabase.DATABASE_FILE_NAME,
            )

            seedLegacyV79Database(legacyFile)

            val schema79 = ExportedSchema.load(version = 79)

            val legacyTraitsBefore = withSqliteAndReturn(legacyFile) {
                it.snapshot(
                    "book_traits",
                    schema79.table("book_traits").columns.map { col -> col.name },
                )
            }

            val unclaimedUserId = PrivateRecordDatabase.LEGACY_UNCLAIMED_USER_ID

            val database = openPrivateDb(
                dbFile = privateFile,
                legacyFile = legacyFile,
            )

            // ----- Act & Assert -----
            try {
                database.bookTraitsDao().observeAll(userId = unclaimedUserId).first() shouldContainExactly listOf(
                    PrivateBookTraitsEntity(
                        userId = unclaimedUserId,
                        bookId = 101,
                        pace = "FAST",
                        plotCharacterBalance = 3,
                        likeable = "YES",
                        believable = null,
                        wellDeveloped = "YES",
                        multiLayered = "NO",
                        definedByFlaws = null,
                        bipoc = "YES",
                        lgbtq = null,
                        writingStyle = "RICH",
                        vivid = true,
                        poetic = false,
                        unconventional = true,
                        updatedAt = 1000L,
                    ),
                )

                database.bookCopyDao().observeAll(userId = unclaimedUserId).first() shouldContainExactlyInAnyOrder listOf(
                    PrivateBookCopyEntity(
                        userId = unclaimedUserId,
                        bookId = 101,
                        source = "BOOKSHOP",
                        customSource = "Indie Store",
                        updatedAt = 2000L,
                        priceThousandths = 19950L,
                        priceCurrency = "EUR",
                    ),
                    PrivateBookCopyEntity(
                        userId = unclaimedUserId,
                        bookId = 102,
                        source = null,
                        customSource = null,
                        updatedAt = 2500L,
                        priceThousandths = null,
                        priceCurrency = null,
                    ),
                )

                database.didNotFinishReasonsDao().observeAll(userId = unclaimedUserId).first() shouldContainExactly listOf(
                    PrivateDidNotFinishReasonsEntity(
                        userId = unclaimedUserId,
                        bookId = 103,
                        notTheRightTime = true,
                        notMyKindOfWriting = false,
                        tooSlow = true,
                        lostInterest = false,
                        unwantedContent = false,
                        ownWords = "Too dense right now",
                        updatedAt = 3000L,
                    ),
                )

                database.bookMoodsDao().observeAll(userId = unclaimedUserId).first() shouldContainExactlyInAnyOrder listOf(
                    PrivateBookMoodEntity(
                        userId = unclaimedUserId,
                        bookId = 101,
                        word = "cozy",
                        isOwn = true,
                        strength = 3,
                    ),
                    PrivateBookMoodEntity(
                        userId = unclaimedUserId,
                        bookId = 101,
                        word = "bleak",
                        isOwn = false,
                        strength = null,
                    ),
                )

                database.moodMomentsDao().observeAll(userId = unclaimedUserId).first() shouldContainExactly listOf(
                    PrivateMoodMomentEntity(
                        id = 7L,
                        userId = unclaimedUserId,
                        bookId = 101,
                        word = "hopeful",
                        isOwn = true,
                        strength = 2,
                        percent = 45,
                        page = 180,
                        seconds = null,
                        recordedAt = 4000L,
                    ),
                )

                database.recommendersDao().observeAll(userId = unclaimedUserId).first() shouldContainExactlyInAnyOrder listOf(
                    PrivateRecommenderEntity(
                        id = 11L,
                        userId = unclaimedUserId,
                        name = "Sam",
                        nameKey = "sam",
                        note = "Book club",
                    ),
                    PrivateRecommenderEntity(
                        id = 12L,
                        userId = unclaimedUserId,
                        name = "Alex",
                        nameKey = "alex",
                        note = null,
                    ),
                )

                database.recommendersDao().observeAllBookRecommendations(userId = unclaimedUserId)
                    .first() shouldContainExactlyInAnyOrder listOf(
                    PrivateBookRecommendationEntity(
                        userId = unclaimedUserId,
                        bookId = 101,
                        recommenderId = 11L,
                        note = "Read this first",
                    ),
                    PrivateBookRecommendationEntity(
                        userId = unclaimedUserId,
                        bookId = 102,
                        recommenderId = 12L,
                        note = null,
                    ),
                )

                database.bookDeadlineDao().observeAll(userId = unclaimedUserId).first() shouldContainExactly listOf(
                    PrivateBookDeadlineEntity(
                        userId = unclaimedUserId,
                        bookId = 101,
                        deadlineDate = "2026-12-31",
                        setAt = "2026-12-01",
                        initialPerDay = 25.5f,
                        unit = "PAGES",
                    ),
                )

                database.readingSessionDao().observeAll(userId = unclaimedUserId).first() shouldContainExactly listOf(
                    PrivateReadingSessionEntity(
                        id = 55L,
                        userId = unclaimedUserId,
                        bookId = 101,
                        startedAt = "2026-12-10T10:00:00Z",
                        endedAt = null,
                        startPage = 10,
                        endPage = null,
                        startSeconds = null,
                        endSeconds = null,
                        pausedSeconds = 90,
                        lastPausedAt = "2026-12-10T10:15:00Z",
                    ),
                )
            } finally {
                database.close()
            }

            withSqlite(legacyFile) { connection ->
                connection.snapshot(
                    "book_traits",
                    schema79.table("book_traits").columns.map { col -> col.name },
                ) shouldBe legacyTraitsBefore
            }
        }

        @Test
        fun `reopening existing private db does not re-copy deleted rows from legacy db`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val legacyFile = File(
                tempDir,
                "books.db",
            )

            val privateFile = File(
                tempDir,
                PrivateRecordDatabase.DATABASE_FILE_NAME,
            )

            seedLegacyV79Database(legacyFile)

            val unclaimedUserId = PrivateRecordDatabase.LEGACY_UNCLAIMED_USER_ID

            val firstOpen = openPrivateDb(
                dbFile = privateFile,
                legacyFile = legacyFile,
            )

            try {
                firstOpen.bookTraitsDao().delete(
                    userId = unclaimedUserId,
                    bookId = 101,
                )
            } finally {
                firstOpen.close()
            }

            // ----- Act -----
            val reopened = openPrivateDb(
                dbFile = privateFile,
                legacyFile = legacyFile,
            )

            val traitsAfterReopen = try {
                reopened.bookTraitsDao().observeAll(userId = unclaimedUserId).first()
            } finally {
                reopened.close()
            }

            // ----- Assert -----
            traitsAfterReopen.shouldBeEmpty()
        }

        @Test
        fun `copies tables present in v52 schema and skips newer tables without error`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val legacyFile = File(
                tempDir,
                "books.db",
            )

            val privateFile = File(
                tempDir,
                PrivateRecordDatabase.DATABASE_FILE_NAME,
            )

            val schema52 = ExportedSchema.load(version = 52)

            withSqlite(legacyFile) { connection ->
                schema52.createIn(connection)

                connection.execSQL(
                    "INSERT INTO book_deadlines (bookId, deadlineDate, setAt, initialPerDay, unit) " +
                        "VALUES (9, '2026-06-01', '2026-05-01', 12.0, 'PAGES')",
                )

                connection.execSQL(
                    "INSERT INTO reading_sessions (id, bookId, startedAt, endedAt, startPage, endPage, " +
                        "startSeconds, endSeconds, pausedSeconds, lastPausedAt) " +
                        "VALUES (3, 9, '2026-05-02T09:00:00Z', '2026-05-02T09:30:00Z', 1, 20, NULL, NULL, 0, NULL)",
                )
            }

            val unclaimedUserId = PrivateRecordDatabase.LEGACY_UNCLAIMED_USER_ID

            val database = openPrivateDb(
                dbFile = privateFile,
                legacyFile = legacyFile,
            )

            // ----- Act & Assert -----
            try {
                database.bookDeadlineDao().observeAll(userId = unclaimedUserId).first() shouldContainExactly listOf(
                    PrivateBookDeadlineEntity(
                        userId = unclaimedUserId,
                        bookId = 9,
                        deadlineDate = "2026-06-01",
                        setAt = "2026-05-01",
                        initialPerDay = 12.0f,
                        unit = "PAGES",
                    ),
                )

                database.readingSessionDao().observeAll(userId = unclaimedUserId).first().map { it.id } shouldContainExactly listOf(3L)
                database.bookTraitsDao().observeAll(userId = unclaimedUserId).first().shouldBeEmpty()
                database.recommendersDao().observeAll(userId = unclaimedUserId).first().shouldBeEmpty()
            } finally {
                database.close()
            }
        }

        @Test
        fun `fills default values for columns absent in an older table layout`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val legacyFile = File(
                tempDir,
                "books.db",
            )

            val privateFile = File(
                tempDir,
                PrivateRecordDatabase.DATABASE_FILE_NAME,
            )

            withSqlite(legacyFile) { connection ->
                connection.execSQL(
                    "CREATE TABLE book_copies (" +
                        "bookId INTEGER NOT NULL, source TEXT, customSource TEXT, updatedAt INTEGER NOT NULL, PRIMARY KEY(bookId))",
                )

                connection.execSQL(
                    "INSERT INTO book_copies (bookId, source, customSource, updatedAt) VALUES (44, 'LIBRARY', NULL, 777)",
                )
            }

            val unclaimedUserId = PrivateRecordDatabase.LEGACY_UNCLAIMED_USER_ID

            val database = openPrivateDb(
                dbFile = privateFile,
                legacyFile = legacyFile,
            )

            // ----- Act -----
            val copies = try {
                database.bookCopyDao().observeAll(userId = unclaimedUserId).first()
            } finally {
                database.close()
            }

            // ----- Assert -----
            copies shouldContainExactly listOf(
                PrivateBookCopyEntity(
                    userId = unclaimedUserId,
                    bookId = 44,
                    source = "LIBRARY",
                    customSource = null,
                    updatedAt = 777L,
                    priceThousandths = null,
                    priceCurrency = null,
                ),
            )
        }

        @Test
        fun `opens cleanly when legacy database already dropped all private tables`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val legacyFile = File(
                tempDir,
                "books.db",
            )

            val privateFile = File(
                tempDir,
                PrivateRecordDatabase.DATABASE_FILE_NAME,
            )

            withSqlite(legacyFile) { connection ->
                connection.execSQL("CREATE TABLE books (id INTEGER NOT NULL PRIMARY KEY, title TEXT NOT NULL)")
            }

            val database = openPrivateDb(
                dbFile = privateFile,
                legacyFile = legacyFile,
            )

            // ----- Act -----
            val hasUnclaimed = try {
                database.ownershipDao().hasUnclaimedLegacyRows()
            } finally {
                database.close()
            }

            // ----- Assert -----
            hasUnclaimed.shouldBeFalse()
        }

        @Test
        fun `recovers uncheckpointed WAL frames from legacy db when shm is absent`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val stagedFile = File(
                tempDir,
                "staged-books.db",
            )

            val legacyFile = File(
                tempDir,
                "books.db",
            )

            val privateFile = File(
                tempDir,
                PrivateRecordDatabase.DATABASE_FILE_NAME,
            )

            val schema79 = ExportedSchema.load(version = 79)

            withSqlite(stagedFile) { connection ->
                schema79.createIn(connection)
                connection.execSQL("PRAGMA journal_mode = WAL")
                connection.execSQL("PRAGMA wal_autocheckpoint = 0")

                connection.execSQL(
                    "INSERT INTO book_traits (bookId, pace, vivid, poetic, unconventional, updatedAt) " +
                        "VALUES (202, 'WAL_PACE', 1, 0, 0, 5000)",
                )

                stagedFile.copyTo(
                    target = legacyFile,
                    overwrite = true,
                )

                File("${stagedFile.path}-wal").copyTo(
                    target = File("${legacyFile.path}-wal"),
                    overwrite = true,
                )
            }

            val unclaimedUserId = PrivateRecordDatabase.LEGACY_UNCLAIMED_USER_ID

            val database = openPrivateDb(
                dbFile = privateFile,
                legacyFile = legacyFile,
            )

            // ----- Act -----
            val traits = try {
                database.bookTraitsDao().observeAll(userId = unclaimedUserId).first()
            } finally {
                database.close()
            }

            // ----- Assert -----
            traits.map { it.bookId to it.pace } shouldContainExactly listOf(202 to "WAL_PACE")
        }

        @Test
        fun `opening a future schema version throws instead of wiping private records`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val privateFile = File(
                tempDir,
                PrivateRecordDatabase.DATABASE_FILE_NAME,
            )

            val initialDb = openPrivateDb(
                dbFile = privateFile,
                legacyFile = null,
            )

            try {
                initialDb.bookTraitsDao().upsert(
                    PrivateBookTraitsEntity(
                        userId = 42,
                        bookId = 10,
                        pace = "STEADY",
                        updatedAt = 999L,
                    ),
                )
            } finally {
                initialDb.close()
            }

            withSqlite(privateFile) { connection ->
                connection.execSQL("PRAGMA user_version = 99")
            }

            // ----- Act -----
            val futureOpen = openPrivateDb(
                dbFile = privateFile,
                legacyFile = null,
            )

            try {
                shouldThrow<IllegalStateException> {
                    futureOpen.bookTraitsDao().get(
                        userId = 42,
                        bookId = 10,
                    )
                }
            } finally {
                futureOpen.close()
            }

            // ----- Assert -----
            withSqlite(privateFile) { connection ->
                connection.countRows("book_traits") shouldBe 1

                connection.snapshot(
                    "book_traits",
                    listOf("userId", "bookId", "pace"),
                ) shouldContainExactly listOf(listOf("42", "10", "STEADY"))
            }
        }
    }

    private fun <T> withSqliteAndReturn(
        file: File,
        block: (SQLiteConnection) -> T,
    ): T {
        val connection = BundledSQLiteDriver().open(file.absolutePath)

        return try {
            block(connection)
        } finally {
            connection.close()
        }
    }
}

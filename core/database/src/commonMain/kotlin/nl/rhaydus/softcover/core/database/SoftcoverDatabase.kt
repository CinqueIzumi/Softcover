package nl.rhaydus.softcover.core.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import nl.rhaydus.softcover.core.database.dao.BookCopyDao
import nl.rhaydus.softcover.core.database.dao.BookDao
import nl.rhaydus.softcover.core.database.dao.BookDeadlineDao
import nl.rhaydus.softcover.core.database.dao.BookMoodsDao
import nl.rhaydus.softcover.core.database.dao.BookTraitsDao
import nl.rhaydus.softcover.core.database.dao.BookUserTagDao
import nl.rhaydus.softcover.core.database.dao.DidNotFinishReasonsDao
import nl.rhaydus.softcover.core.database.dao.DismissedContinueSeriesDao
import nl.rhaydus.softcover.core.database.dao.HiddenRecommendationDao
import nl.rhaydus.softcover.core.database.dao.MoodMomentsDao
import nl.rhaydus.softcover.core.database.dao.PendingListWriteDao
import nl.rhaydus.softcover.core.database.dao.PendingQuoteWriteDao
import nl.rhaydus.softcover.core.database.dao.PendingUserBookWriteDao
import nl.rhaydus.softcover.core.database.dao.ProgressHistoryDao
import nl.rhaydus.softcover.core.database.dao.PublishedDocumentDao
import nl.rhaydus.softcover.core.database.dao.QuoteDao
import nl.rhaydus.softcover.core.database.dao.ReadingSessionDao
import nl.rhaydus.softcover.core.database.dao.RecommendersDao
import nl.rhaydus.softcover.core.database.dao.UserTagVocabularyDao
import nl.rhaydus.softcover.core.database.model.AuthorEntity
import nl.rhaydus.softcover.core.database.model.BookAuthorCrossRef
import nl.rhaydus.softcover.core.database.model.BookCopyEntity
import nl.rhaydus.softcover.core.database.model.BookDeadlineEntity
import nl.rhaydus.softcover.core.database.model.BookEditionEntity
import nl.rhaydus.softcover.core.database.model.BookEditionView
import nl.rhaydus.softcover.core.database.model.BookEntity
import nl.rhaydus.softcover.core.database.model.BookListEntity
import nl.rhaydus.softcover.core.database.model.BookMoodEntity
import nl.rhaydus.softcover.core.database.model.BookRecommendationEntity
import nl.rhaydus.softcover.core.database.model.BookSeriesEntity
import nl.rhaydus.softcover.core.database.model.BookSeriesMembershipEntity
import nl.rhaydus.softcover.core.database.model.BookTagCrossRef
import nl.rhaydus.softcover.core.database.model.BookTraitsEntity
import nl.rhaydus.softcover.core.database.model.BookUserTagEntity
import nl.rhaydus.softcover.core.database.model.DidNotFinishReasonsEntity
import nl.rhaydus.softcover.core.database.model.DismissedContinueSeriesBookEntity
import nl.rhaydus.softcover.core.database.model.DismissedContinueSeriesEntity
import nl.rhaydus.softcover.core.database.model.EditionAuthorCrossRef
import nl.rhaydus.softcover.core.database.model.HiddenRecommendationEntity
import nl.rhaydus.softcover.core.database.model.JournalSyncStateEntity
import nl.rhaydus.softcover.core.database.model.ListBookEntity
import nl.rhaydus.softcover.core.database.model.MoodMomentEntity
import nl.rhaydus.softcover.core.database.model.PendingListWriteEntity
import nl.rhaydus.softcover.core.database.model.PendingQuoteWriteEntity
import nl.rhaydus.softcover.core.database.model.PendingUserBookWriteEntity
import nl.rhaydus.softcover.core.database.model.ProgressHistoryEntity
import nl.rhaydus.softcover.core.database.model.PublishedDocumentEntity
import nl.rhaydus.softcover.core.database.model.QuoteEntity
import nl.rhaydus.softcover.core.database.model.RankedBookEntity
import nl.rhaydus.softcover.core.database.model.RankedListMetaEntity
import nl.rhaydus.softcover.core.database.model.ReadingJournalEntity
import nl.rhaydus.softcover.core.database.model.ReadingSessionEntity
import nl.rhaydus.softcover.core.database.model.RecommenderEntity
import nl.rhaydus.softcover.core.database.model.ShelfManualOrderEntity
import nl.rhaydus.softcover.core.database.model.SystemVibeEntity
import nl.rhaydus.softcover.core.database.model.TagEntity
import nl.rhaydus.softcover.core.database.model.UserBookEntity
import nl.rhaydus.softcover.core.database.model.UserBookReadEntity
import nl.rhaydus.softcover.core.database.model.UserTagVocabularyEntity
import kotlin.coroutines.CoroutineContext

@Database(
    entities = [
        BookEntity::class,
        UserBookEntity::class,
        UserBookReadEntity::class,
        BookEditionEntity::class,
        AuthorEntity::class,
        BookAuthorCrossRef::class,
        EditionAuthorCrossRef::class,
        ReadingJournalEntity::class,
        BookListEntity::class,
        ListBookEntity::class,
        BookSeriesEntity::class,
        BookDeadlineEntity::class,
        PendingUserBookWriteEntity::class,
        PendingListWriteEntity::class,
        DismissedContinueSeriesBookEntity::class,
        DismissedContinueSeriesEntity::class,
        QuoteEntity::class,
        PendingQuoteWriteEntity::class,
        ReadingSessionEntity::class,
        TagEntity::class,
        BookTagCrossRef::class,
        BookSeriesMembershipEntity::class,
        ShelfManualOrderEntity::class,
        UserTagVocabularyEntity::class,
        BookUserTagEntity::class,
        PublishedDocumentEntity::class,
        ProgressHistoryEntity::class,
        JournalSyncStateEntity::class,
        RankedBookEntity::class,
        RankedListMetaEntity::class,
        HiddenRecommendationEntity::class,
        BookTraitsEntity::class,
        BookCopyEntity::class,
        DidNotFinishReasonsEntity::class,
        BookMoodEntity::class,
        MoodMomentEntity::class,
        RecommenderEntity::class,
        BookRecommendationEntity::class,
        SystemVibeEntity::class,
    ],
    views = [
        BookEditionView::class
    ],
    version = 79,
)
@ConstructedBy(SoftcoverDatabaseConstructor::class)
abstract class SoftcoverDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao

    abstract fun bookDeadlineDao(): BookDeadlineDao

    abstract fun pendingUserBookWriteDao(): PendingUserBookWriteDao

    abstract fun pendingListWriteDao(): PendingListWriteDao

    abstract fun dismissedContinueSeriesDao(): DismissedContinueSeriesDao

    abstract fun hiddenRecommendationDao(): HiddenRecommendationDao

    abstract fun bookTraitsDao(): BookTraitsDao

    abstract fun bookCopyDao(): BookCopyDao

    abstract fun didNotFinishReasonsDao(): DidNotFinishReasonsDao

    abstract fun bookMoodsDao(): BookMoodsDao

    abstract fun moodMomentsDao(): MoodMomentsDao

    abstract fun recommendersDao(): RecommendersDao

    abstract fun quoteDao(): QuoteDao

    abstract fun pendingQuoteWriteDao(): PendingQuoteWriteDao

    abstract fun readingSessionDao(): ReadingSessionDao

    abstract fun userTagVocabularyDao(): UserTagVocabularyDao

    abstract fun bookUserTagDao(): BookUserTagDao

    abstract fun publishedDocumentDao(): PublishedDocumentDao

    abstract fun progressHistoryDao(): ProgressHistoryDao

    companion object {
        internal fun build(
            builder: RoomDatabase.Builder<SoftcoverDatabase>,
            queryContext: CoroutineContext,
        ): SoftcoverDatabase =
            builder
                .addMigrations(migrations = ALL_MIGRATIONS.toTypedArray())
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(queryContext)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
            ALTER TABLE book_editions
            ADD COLUMN format TEXT NOT NULL DEFAULT ''
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(connection: SQLiteConnection) {
                // Create the new reading_journals table
                connection.execSQL(
                    """
            CREATE TABLE IF NOT EXISTS reading_journals (
                localId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                userBookId INTEGER NOT NULL,
                event TEXT NOT NULL,
                updatedAt TEXT NOT NULL
            )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS user_books (
                            id INTEGER NOT NULL PRIMARY KEY,
                            bookId INTEGER NOT NULL,
                            statusCode INTEGER NOT NULL,
                            dateAdded TEXT NOT NULL,
                            privacySettingId INTEGER NOT NULL,
                            reviewHasSpoilers INTEGER NOT NULL,
                            editionId INTEGER,
                            lastReadDate TEXT,
                            rating REAL,
                            referrerUserId INTEGER,
                            reviewedAt TEXT,
                            updatedAt TEXT,
                            FOREIGN KEY(bookId) REFERENCES books(id) ON DELETE CASCADE
                        )
                    """,
                )

                connection.execSQL("CREATE INDEX index_user_books_bookId ON user_books(bookId)")
                connection.execSQL("CREATE INDEX index_user_books_statusCode ON user_books(statusCode)")

                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS user_book_reads (
                            id INTEGER NOT NULL PRIMARY KEY,
                            userBookId INTEGER NOT NULL,
                            currentPage INTEGER,
                            progress REAL,
                            startedAt TEXT,
                            finishedAt TEXT,
                            FOREIGN KEY(userBookId) REFERENCES user_books(id) ON DELETE CASCADE
                        )
                    """,
                )

                connection.execSQL("CREATE INDEX index_user_book_reads_userBookId ON user_book_reads(userBookId)")

                connection.execSQL(
                    """
                        INSERT INTO user_books (
                            id,
                            bookId,
                            statusCode,
                            dateAdded,
                            privacySettingId,
                            reviewHasSpoilers,
                            editionId,
                            lastReadDate,
                            rating,
                            referrerUserId,
                            reviewedAt,
                            updatedAt
                        )
                        SELECT
                            userBook_id,
                            id,
                            userBook_statusCode,
                            userBook_dateAdded,
                            userBook_privacySettingId,
                            userBook_reviewHasSpoilers,
                            userBook_editionId,
                            userBook_lastReadDate,
                            userBook_rating,
                            userBook_referrerUserId,
                            userBook_reviewedAt,
                            userBook_updatedAt
                        FROM books
                        WHERE userBook_id IS NOT NULL
                    """,
                )

                connection.execSQL(
                    """
                        INSERT INTO user_book_reads (
                            id,
                            userBookId,
                            currentPage,
                            progress,
                            startedAt,
                            finishedAt
                        )
                        SELECT
                            userBookRead_id,
                            userBook_id,
                            userBookRead_currentPage,
                            userBookRead_progress,
                            userBookRead_startedAt,
                            userBookRead_finishedAt
                        FROM books
                        WHERE userBookRead_id IS NOT NULL
                    """,
                )

                connection.execSQL(
                    """
                        CREATE TABLE books_new (
                            id INTEGER NOT NULL PRIMARY KEY,
                            title TEXT NOT NULL,
                            defaultEditionId INTEGER,
                            rating REAL NOT NULL,
                            description TEXT NOT NULL,
                            releaseYear INTEGER NOT NULL,
                            coverUrl TEXT NOT NULL,
                            usersCount INTEGER NOT NULL
                        )
                    """,
                )

                connection.execSQL(
                    """
                        INSERT INTO books_new (
                            id,
                            title,
                            defaultEditionId,
                            rating,
                            description,
                            releaseYear,
                            coverUrl,
                            usersCount
                        )
                        SELECT
                            id,
                            title,
                            defaultEditionId,
                            rating,
                            description,
                            releaseYear,
                            coverUrl,
                            usersCount
                        FROM books
                    """,
                )

                connection.execSQL("DROP TABLE books")
                connection.execSQL("ALTER TABLE books_new RENAME TO books")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS book_lists (
                            id INTEGER PRIMARY KEY NOT NULL,
                            name TEXT NOT NULL,
                            slug TEXT NOT NULL DEFAULT ''
                        )
                    """.trimIndent(),
                )

                try {
                    connection.execSQL("ALTER TABLE book_lists ADD COLUMN slug TEXT NOT NULL DEFAULT ''")
                } catch (_: Exception) {
                }

                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS book_list_edition_cross_ref (
                            bookListId INTEGER NOT NULL,
                            editionId INTEGER NOT NULL,
                            PRIMARY KEY(bookListId, editionId),
                            FOREIGN KEY(bookListId) REFERENCES book_lists(id) ON DELETE CASCADE,
                            FOREIGN KEY(editionId) REFERENCES book_editions(id) ON DELETE CASCADE
                        )
                    """.trimIndent(),
                )

                connection.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_book_list_edition_cross_ref_bookListId " +
                        "ON book_list_edition_cross_ref(bookListId)",
                )

                connection.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_book_list_edition_cross_ref_editionId " +
                        "ON book_list_edition_cross_ref(editionId)",
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
            CREATE VIEW `book_edition_view` AS SELECT
                    edition.*,
                    EXISTS(
                        SELECT 1
                        FROM book_list_edition_cross_ref bler
                        JOIN book_lists bl ON bl.id = bler.bookListId
                        WHERE bler.editionId = edition.id
                        AND bl.slug = 'owned'
                    ) AS isOwned
                FROM book_editions edition
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(connection: SQLiteConnection) {
                try {
                    connection.execSQL("ALTER TABLE book_lists ADD COLUMN slug TEXT NOT NULL DEFAULT ''")
                } catch (_: Exception) {
                }

                connection.execSQL(
                    """
                CREATE TABLE IF NOT EXISTS list_books (
                    listBookId INTEGER NOT NULL,
                    listId INTEGER NOT NULL,
                    bookId INTEGER NOT NULL,
                    editionId INTEGER NOT NULL,
                    position INTEGER,
                    PRIMARY KEY(listId, bookId, editionId, listBookId),
                    FOREIGN KEY(listId) REFERENCES book_lists(id) ON UPDATE NO ACTION ON DELETE NO ACTION,
                    FOREIGN KEY(bookId) REFERENCES books(id) ON UPDATE NO ACTION ON DELETE NO ACTION,
                    FOREIGN KEY(editionId) REFERENCES book_editions(id) ON UPDATE NO ACTION ON DELETE NO ACTION
                )
                    """.trimIndent(),
                )

                connection.execSQL(
                    """
                INSERT INTO list_books (listId, bookId, editionId)
                SELECT bler.bookListId, be.bookId, bler.editionId
                FROM book_list_edition_cross_ref bler
                JOIN book_editions be ON bler.editionId = be.id
                    """.trimIndent(),
                )

                connection.execSQL("DROP VIEW IF EXISTS book_edition_view")

                connection.execSQL(
                    """
                CREATE VIEW `book_edition_view` AS SELECT
                        edition.*,
                        EXISTS(
                            SELECT 1
                            FROM list_books lb
                            JOIN book_lists bl ON bl.id = lb.listId
                            WHERE lb.editionId = edition.id
                            AND bl.slug = 'owned'
                        ) AS isOwned
                    FROM book_editions edition
                    """.trimIndent(),
                )

                connection.execSQL("DROP TABLE IF EXISTS book_list_edition_cross_ref")

                connection.execSQL("CREATE INDEX IF NOT EXISTS index_list_books_listId ON list_books(listId)")
                connection.execSQL("CREATE INDEX IF NOT EXISTS index_list_books_bookId ON list_books(bookId)")
                connection.execSQL("CREATE INDEX IF NOT EXISTS index_list_books_editionId ON list_books(editionId)")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE list_books_new (
                            listBookId INTEGER NOT NULL,
                            listId INTEGER NOT NULL,
                            bookId INTEGER NOT NULL,
                            editionId INTEGER NOT NULL,
                            position INTEGER,
                            PRIMARY KEY(listId, bookId, editionId, listBookId)
                        )
                    """.trimIndent(),
                )

                connection.execSQL(
                    """
                        INSERT INTO list_books_new (listBookId, listId, bookId, editionId, position)
                        SELECT listBookId, listId, bookId, editionId, position FROM list_books
                    """.trimIndent(),
                )

                connection.execSQL("DROP TABLE list_books")
                connection.execSQL("ALTER TABLE list_books_new RENAME TO list_books")

                connection.execSQL("CREATE INDEX IF NOT EXISTS index_list_books_listId ON list_books(listId)")
                connection.execSQL("CREATE INDEX IF NOT EXISTS index_list_books_bookId ON list_books(bookId)")
                connection.execSQL("CREATE INDEX IF NOT EXISTS index_list_books_editionId ON list_books(editionId)")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        DELETE FROM book_editions
                        WHERE id NOT IN (
                            SELECT editionId FROM user_books WHERE editionId IS NOT NULL
                        )
                        AND id NOT IN (
                            SELECT editionId FROM list_books
                        )
                    """.trimIndent(),
                )

                connection.execSQL(
                    """
                        DELETE FROM edition_author_cross_ref
                        WHERE editionId NOT IN (SELECT id FROM book_editions)
                    """.trimIndent(),
                )

                connection.execSQL(
                    """
                        DELETE FROM authors
                        WHERE id NOT IN (SELECT authorId FROM book_author_cross_ref)
                        AND id NOT IN (SELECT authorId FROM edition_author_cross_ref)
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE book_editions ADD COLUMN localImagePath TEXT DEFAULT NULL")

                connection.execSQL("DROP VIEW IF EXISTS book_edition_view")

                connection.execSQL(
                    "CREATE VIEW `book_edition_view` AS SELECT${' '}\n" +
                        "        edition.*,\n" +
                        "        EXISTS(\n" +
                        "            SELECT 1\n" +
                        "            FROM list_books lb\n" +
                        "            JOIN book_lists bl ON bl.id = lb.listId\n" +
                        "            WHERE lb.editionId = edition.id\n" +
                        "            AND bl.slug = 'owned'\n" +
                        "        ) AS isOwned\n" +
                        "    FROM book_editions edition",
                )
            }
        }

        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE book_editions ADD COLUMN canonicalId INTEGER DEFAULT NULL")

                connection.execSQL("DROP VIEW IF EXISTS book_edition_view")

                connection.execSQL(
                    """
                        CREATE VIEW `book_edition_view` AS SELECT
                                edition.*,
                                EXISTS(
                                    SELECT 1
                                    FROM list_books lb
                                    JOIN book_lists bl ON bl.id = lb.listId
                                    WHERE bl.slug = 'owned'
                                    AND (
                                        lb.editionId = edition.id
                                        OR lb.editionId = edition.canonicalId
                                        OR lb.editionId IN (
                                            SELECT sub.id FROM book_editions sub
                                            WHERE sub.canonicalId = edition.id
                                        )
                                    )
                                ) AS isOwned
                            FROM book_editions edition
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS book_deadlines (
                            bookId INTEGER NOT NULL PRIMARY KEY,
                            deadlineDate TEXT NOT NULL,
                            setAt TEXT NOT NULL,
                            initialPagesPerDay REAL NOT NULL
                        )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE book_editions ADD COLUMN audioSeconds INTEGER DEFAULT NULL")
                connection.execSQL("ALTER TABLE user_book_reads ADD COLUMN currentSeconds INTEGER DEFAULT NULL")

                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS book_deadlines_new (
                            bookId INTEGER NOT NULL PRIMARY KEY,
                            deadlineDate TEXT NOT NULL,
                            setAt TEXT NOT NULL,
                            initialPerDay REAL NOT NULL,
                            unit TEXT NOT NULL DEFAULT 'PAGES'
                        )
                    """.trimIndent(),
                )

                connection.execSQL(
                    """
                        INSERT INTO book_deadlines_new (bookId, deadlineDate, setAt, initialPerDay, unit)
                        SELECT bookId, deadlineDate, setAt, initialPagesPerDay, 'PAGES'
                        FROM book_deadlines
                    """.trimIndent(),
                )

                connection.execSQL("DROP TABLE book_deadlines")
                connection.execSQL("ALTER TABLE book_deadlines_new RENAME TO book_deadlines")

                connection.execSQL("DROP VIEW IF EXISTS book_edition_view")

                connection.execSQL(
                    """
                        CREATE VIEW `book_edition_view` AS SELECT
                                edition.*,
                                EXISTS(
                                    SELECT 1
                                    FROM list_books lb
                                    JOIN book_lists bl ON bl.id = lb.listId
                                    WHERE bl.slug = 'owned'
                                    AND (
                                        lb.editionId = edition.id
                                        OR lb.editionId = edition.canonicalId
                                        OR lb.editionId IN (
                                            SELECT sub.id FROM book_editions sub
                                            WHERE sub.canonicalId = edition.id
                                        )
                                    )
                                ) AS isOwned
                            FROM book_editions edition
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
            CREATE TABLE IF NOT EXISTS book_series (
                id INTEGER NOT NULL,
                name TEXT NOT NULL,
                amountOfBooks INTEGER NOT NULL,
                PRIMARY KEY(id)
            )
                    """.trimIndent(),
                )

                connection.execSQL("ALTER TABLE books ADD COLUMN seriesId INTEGER DEFAULT NULL")
                connection.execSQL("ALTER TABLE books ADD COLUMN positionInSeries INTEGER DEFAULT NULL")
            }
        }

        private val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE list_books ADD COLUMN addedAt TEXT DEFAULT NULL")
            }
        }

        private val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE user_books ADD COLUMN createdAt TEXT DEFAULT NULL")
            }
        }

        private val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE books ADD COLUMN ratingsCount INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE books_new (
                            id INTEGER NOT NULL PRIMARY KEY,
                            title TEXT NOT NULL,
                            defaultEditionId INTEGER,
                            rating REAL NOT NULL,
                            description TEXT NOT NULL,
                            releaseYear INTEGER NOT NULL,
                            coverUrl TEXT NOT NULL,
                            usersCount INTEGER NOT NULL,
                            ratingsCount INTEGER NOT NULL DEFAULT 0,
                            positionInSeries REAL,
                            seriesId INTEGER
                        )
                    """.trimIndent(),
                )

                connection.execSQL(
                    """
                        INSERT INTO books_new (
                            id,
                            title,
                            defaultEditionId,
                            rating,
                            description,
                            releaseYear,
                            coverUrl,
                            usersCount,
                            ratingsCount,
                            positionInSeries,
                            seriesId
                        )
                        SELECT
                            id,
                            title,
                            defaultEditionId,
                            rating,
                            description,
                            releaseYear,
                            coverUrl,
                            usersCount,
                            ratingsCount,
                            CAST(positionInSeries AS REAL),
                            seriesId
                        FROM books
                    """.trimIndent(),
                )

                connection.execSQL("DROP TABLE books")
                connection.execSQL("ALTER TABLE books_new RENAME TO books")
            }
        }

        private val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE books_new (
                            id INTEGER NOT NULL PRIMARY KEY,
                            title TEXT NOT NULL,
                            defaultEditionId INTEGER,
                            rating REAL NOT NULL,
                            description TEXT NOT NULL,
                            releaseYear INTEGER NOT NULL,
                            coverUrl TEXT NOT NULL,
                            usersCount INTEGER NOT NULL,
                            ratingsCount INTEGER NOT NULL DEFAULT 0,
                            positionsInSeries TEXT NOT NULL DEFAULT '',
                            isCompilation INTEGER NOT NULL DEFAULT 0,
                            seriesId INTEGER
                        )
                    """.trimIndent(),
                )

                connection.execSQL(
                    """
                        INSERT INTO books_new (
                            id,
                            title,
                            defaultEditionId,
                            rating,
                            description,
                            releaseYear,
                            coverUrl,
                            usersCount,
                            ratingsCount,
                            positionsInSeries,
                            isCompilation,
                            seriesId
                        )
                        SELECT
                            id,
                            title,
                            defaultEditionId,
                            rating,
                            description,
                            releaseYear,
                            coverUrl,
                            usersCount,
                            ratingsCount,
                            COALESCE(CAST(positionInSeries AS TEXT), ''),
                            0,
                            seriesId
                        FROM books
                    """.trimIndent(),
                )

                connection.execSQL("DROP TABLE books")
                connection.execSQL("ALTER TABLE books_new RENAME TO books")
            }
        }

        private val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS dismissed_continue_series_books (
                            bookId INTEGER NOT NULL PRIMARY KEY
                        )
                    """.trimIndent(),
                )

                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS dismissed_continue_series (
                            seriesId INTEGER NOT NULL PRIMARY KEY
                        )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE books ADD COLUMN releaseDate TEXT DEFAULT NULL")
                connection.execSQL("ALTER TABLE book_editions ADD COLUMN releaseDate TEXT DEFAULT NULL")

                connection.execSQL("DROP VIEW IF EXISTS book_edition_view")

                connection.execSQL(
                    """
                        CREATE VIEW `book_edition_view` AS SELECT
                                edition.*,
                                EXISTS(
                                    SELECT 1
                                    FROM list_books lb
                                    JOIN book_lists bl ON bl.id = lb.listId
                                    WHERE bl.slug = 'owned'
                                    AND (
                                        lb.editionId = edition.id
                                        OR lb.editionId = edition.canonicalId
                                        OR lb.editionId IN (
                                            SELECT sub.id FROM book_editions sub
                                            WHERE sub.canonicalId = edition.id
                                        )
                                    )
                                ) AS isOwned
                            FROM book_editions edition
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS personal_reviews (
                            bookId INTEGER NOT NULL PRIMARY KEY,
                            body TEXT NOT NULL,
                            hasSpoilers INTEGER NOT NULL,
                            isDraft INTEGER NOT NULL,
                            updatedAt TEXT NOT NULL
                        )
                    """.trimIndent(),
                )

                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS book_highlights (
                            id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                            bookId INTEGER NOT NULL,
                            quote TEXT NOT NULL,
                            page INTEGER,
                            note TEXT,
                            createdAt TEXT NOT NULL
                        )
                    """.trimIndent(),
                )

                connection.execSQL("CREATE INDEX IF NOT EXISTS index_book_highlights_bookId ON book_highlights(bookId)")

                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS reading_sessions (
                            id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                            bookId INTEGER NOT NULL,
                            startedAt TEXT NOT NULL,
                            endedAt TEXT,
                            startPage INTEGER,
                            endPage INTEGER,
                            startSeconds INTEGER,
                            endSeconds INTEGER
                        )
                    """.trimIndent(),
                )

                connection.execSQL("CREATE INDEX IF NOT EXISTS index_reading_sessions_bookId ON reading_sessions(bookId)")

                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS reading_log_entries (
                            id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                            bookId INTEGER NOT NULL,
                            startedAt TEXT,
                            finishedAt TEXT,
                            rating REAL,
                            note TEXT,
                            createdAt TEXT NOT NULL
                        )
                    """.trimIndent(),
                )

                connection.execSQL("CREATE INDEX IF NOT EXISTS index_reading_log_entries_bookId ON reading_log_entries(bookId)")
            }
        }

        private val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS pending_progress_updates (
                            localId INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                            kind TEXT NOT NULL,
                            userBookId INTEGER NOT NULL,
                            userBookReadId INTEGER NOT NULL,
                            bookId INTEGER NOT NULL,
                            editionId INTEGER,
                            progressPages INTEGER,
                            progressSeconds INTEGER,
                            startedAt TEXT,
                            finishedAt TEXT,
                            enqueuedAt TEXT NOT NULL,
                            attempts INTEGER NOT NULL DEFAULT 0
                        )
                    """.trimIndent(),
                )

                connection.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_pending_progress_updates_userBookId_kind " +
                        "ON pending_progress_updates(userBookId, kind)",
                )
            }
        }

        private val MIGRATION_26_27 = object : Migration(26, 27) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS shelf_manual_order (
                            statusCode INTEGER NOT NULL,
                            bookId INTEGER NOT NULL,
                            position INTEGER NOT NULL,
                            PRIMARY KEY(statusCode, bookId)
                        )
                    """.trimIndent(),
                )

                connection.execSQL("CREATE INDEX IF NOT EXISTS index_shelf_manual_order_statusCode ON shelf_manual_order(statusCode)")
                connection.execSQL("CREATE INDEX IF NOT EXISTS index_shelf_manual_order_bookId ON shelf_manual_order(bookId)")
            }
        }

        private val MIGRATION_28_29 = object : Migration(28, 29) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE book_lists ADD COLUMN ranked INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_30_31 = object : Migration(30, 31) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE pending_progress_updates ADD COLUMN rating REAL DEFAULT NULL")
            }
        }

        // The pending-write queue is no longer progress-only (it carries mark-as-read and rating
        // writes too), so the table and its unique index are renamed to match the generalised model.
        private val MIGRATION_31_32 = object : Migration(31, 32) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE pending_progress_updates RENAME TO pending_user_book_writes")

                connection.execSQL("DROP INDEX IF EXISTS index_pending_progress_updates_userBookId_kind")

                connection.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_pending_user_book_writes_userBookId_kind " +
                        "ON pending_user_book_writes(userBookId, kind)",
                )
            }
        }

        // The pending-write queue now also carries personal-review publishes, which need the review
        // body and its spoiler flag for offline replay; both are nullable so existing rows are intact.
        private val MIGRATION_32_33 = object : Migration(32, 33) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE pending_user_book_writes ADD COLUMN reviewBody TEXT DEFAULT NULL")

                connection.execSQL("ALTER TABLE pending_user_book_writes ADD COLUMN reviewHasSpoilers INTEGER DEFAULT NULL")
            }
        }

        // The user's own review text now rides on the cached user_book row (Hardcover is the source
        // of truth; the local copy is overwritten on every refresh), so the column is added here.
        private val MIGRATION_33_34 = object : Migration(33, 34) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE user_books ADD COLUMN review TEXT DEFAULT NULL")
            }
        }

        // The local personal-review draft store is retired — reviews are now owned by Hardcover and
        // cached on the user_book row — so its table is dropped.
        private val MIGRATION_34_35 = object : Migration(34, 35) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("DROP TABLE IF EXISTS personal_reviews")
            }
        }

        // Reviews become structured rich text: the cached review (previously the server's HTML in
        // `review`) and the offline-replay payload (previously the plain-text `reviewBody`) both become
        // a serialised `ReviewDocument` in `reviewSlateJson`. Neither old format is valid ReviewDocument
        // JSON, so both tables are recreated dropping the old column and the new one is left NULL — the
        // review re-fetches from Hardcover on the next refresh. SQLite < 3.35 (minSdk 26) can't drop a
        // column, so each table is rebuilt; all non-review data is carried across.
        private val MIGRATION_35_36 = object : Migration(35, 36) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE user_books_new (
                            id INTEGER NOT NULL,
                            bookId INTEGER NOT NULL,
                            statusCode INTEGER NOT NULL,
                            dateAdded TEXT NOT NULL,
                            privacySettingId INTEGER NOT NULL,
                            reviewHasSpoilers INTEGER NOT NULL,
                            editionId INTEGER,
                            lastReadDate TEXT,
                            rating REAL,
                            referrerUserId INTEGER,
                            reviewSlateJson TEXT,
                            reviewedAt TEXT,
                            updatedAt TEXT,
                            createdAt TEXT,
                            PRIMARY KEY(id),
                            FOREIGN KEY(bookId) REFERENCES books(id) ON UPDATE NO ACTION ON DELETE CASCADE
                        )
                    """.trimIndent(),
                )

                connection.execSQL(
                    """
                        INSERT INTO user_books_new (
                            id, bookId, statusCode, dateAdded, privacySettingId, reviewHasSpoilers,
                            editionId, lastReadDate, rating, referrerUserId, reviewSlateJson, reviewedAt,
                            updatedAt, createdAt
                        )
                        SELECT
                            id, bookId, statusCode, dateAdded, privacySettingId, reviewHasSpoilers,
                            editionId, lastReadDate, rating, referrerUserId, NULL, reviewedAt,
                            updatedAt, createdAt
                        FROM user_books
                    """.trimIndent(),
                )

                connection.execSQL("DROP TABLE user_books")

                connection.execSQL("ALTER TABLE user_books_new RENAME TO user_books")

                connection.execSQL("CREATE INDEX IF NOT EXISTS index_user_books_bookId ON user_books(bookId)")

                connection.execSQL("CREATE INDEX IF NOT EXISTS index_user_books_statusCode ON user_books(statusCode)")

                connection.execSQL(
                    """
                        CREATE TABLE pending_user_book_writes_new (
                            localId INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                            kind TEXT NOT NULL,
                            userBookId INTEGER NOT NULL,
                            userBookReadId INTEGER NOT NULL,
                            bookId INTEGER NOT NULL,
                            editionId INTEGER,
                            progressPages INTEGER,
                            progressSeconds INTEGER,
                            startedAt TEXT,
                            finishedAt TEXT,
                            rating REAL,
                            reviewSlateJson TEXT,
                            reviewHasSpoilers INTEGER,
                            enqueuedAt TEXT NOT NULL,
                            attempts INTEGER NOT NULL DEFAULT 0
                        )
                    """.trimIndent(),
                )

                connection.execSQL(
                    """
                        INSERT INTO pending_user_book_writes_new (
                            localId, kind, userBookId, userBookReadId, bookId, editionId, progressPages,
                            progressSeconds, startedAt, finishedAt, rating, reviewSlateJson,
                            reviewHasSpoilers, enqueuedAt, attempts
                        )
                        SELECT
                            localId, kind, userBookId, userBookReadId, bookId, editionId, progressPages,
                            progressSeconds, startedAt, finishedAt, rating, NULL,
                            reviewHasSpoilers, enqueuedAt, attempts
                        FROM pending_user_book_writes
                    """.trimIndent(),
                )

                connection.execSQL("DROP TABLE pending_user_book_writes")

                connection.execSQL("ALTER TABLE pending_user_book_writes_new RENAME TO pending_user_book_writes")

                connection.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_pending_user_book_writes_userBookId_kind " +
                        "ON pending_user_book_writes(userBookId, kind)",
                )
            }
        }

        // Reading sessions gain honest pause tracking: pausedSeconds accumulates idle time from
        // completed pauses, and lastPausedAt marks a currently-open pause (NULL while running).
        // Both are ADD COLUMN (no DROP), so this is safe on SQLite < 3.35 (minSdk 26). An in-flight
        // active session migrates as a never-paused running session.
        private val MIGRATION_36_37 = object : Migration(36, 37) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE reading_sessions ADD COLUMN pausedSeconds INTEGER NOT NULL DEFAULT 0")

                connection.execSQL("ALTER TABLE reading_sessions ADD COLUMN lastPausedAt TEXT DEFAULT NULL")
            }
        }

        // Editions gain Hardcover's reading_format_id (1=Physical, 2=Audio, 3=Both, 4=Ebook),
        // surfaced in the edition selector. ADD COLUMN is safe on SQLite < 3.35 (minSdk 26); the
        // view selects edition.*, so it is dropped and recreated to expose the new column.
        private val MIGRATION_37_38 = object : Migration(37, 38) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE book_editions ADD COLUMN readingFormatId INTEGER DEFAULT NULL")

                connection.execSQL("DROP VIEW IF EXISTS book_edition_view")

                connection.execSQL(
                    """
                        CREATE VIEW `book_edition_view` AS SELECT
                                edition.*,
                                EXISTS(
                                    SELECT 1
                                    FROM list_books lb
                                    JOIN book_lists bl ON bl.id = lb.listId
                                    WHERE bl.slug = 'owned'
                                    AND (
                                        lb.editionId = edition.id
                                        OR lb.editionId = edition.canonicalId
                                        OR lb.editionId IN (
                                            SELECT sub.id FROM book_editions sub
                                            WHERE sub.canonicalId = edition.id
                                        )
                                    )
                                ) AS isOwned
                            FROM book_editions edition
                    """.trimIndent(),
                )
            }
        }

        // Books gain Hardcover's `headline` — a short editorial standfirst surfaced above the
        // book-detail description. ADD COLUMN is safe on SQLite < 3.35 (minSdk 26); existing rows
        // default to an empty headline and refill on the next book-detail refresh.
        private val MIGRATION_38_39 = object : Migration(38, 39) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE books ADD COLUMN headline TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_39_40 = object : Migration(39, 40) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE tags ADD COLUMN category TEXT NOT NULL DEFAULT 'OTHER'")

                connection.execSQL("ALTER TABLE book_tag_cross_ref ADD COLUMN count INTEGER NOT NULL DEFAULT 0")
            }
        }

        // Lists gain a cached freshness `signature` (updated_at + list_books count + max list_book
        // updated_at) so a full refresh can skip re-fetching a list's contents when nothing changed.
        // ADD COLUMN is safe on SQLite < 3.35 (minSdk 26); existing rows default to NULL, which forces
        // one re-fetch per list on the first refresh after upgrade.
        private val MIGRATION_40_41 = object : Migration(40, 41) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE book_lists ADD COLUMN signature TEXT DEFAULT NULL")
            }
        }

        // Editions gain `localImageUrl` — the URL a locally-persisted cover file was downloaded from
        // — so a refresh can detect when the cover URL changed and evict the stale local file (covers
        // weren't updating on refresh). ADD COLUMN is safe on SQLite < 3.35 (minSdk 26); the view
        // selects edition.*, so it is dropped and recreated. Existing rows default to NULL, which is
        // treated as unknown provenance: any already-cached cover is re-fetched on the next refresh.
        private val MIGRATION_41_42 = object : Migration(41, 42) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE book_editions ADD COLUMN localImageUrl TEXT DEFAULT NULL")

                connection.execSQL("DROP VIEW IF EXISTS book_edition_view")

                connection.execSQL(
                    """
                        CREATE VIEW `book_edition_view` AS SELECT
                                edition.*,
                                EXISTS(
                                    SELECT 1
                                    FROM list_books lb
                                    JOIN book_lists bl ON bl.id = lb.listId
                                    WHERE bl.slug = 'owned'
                                    AND (
                                        lb.editionId = edition.id
                                        OR lb.editionId = edition.canonicalId
                                        OR lb.editionId IN (
                                            SELECT sub.id FROM book_editions sub
                                            WHERE sub.canonicalId = edition.id
                                        )
                                    )
                                ) AS isOwned
                            FROM book_editions edition
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_42_43 = object : Migration(42, 43) {
            override fun migrate(connection: SQLiteConnection) {
                // Index the authorId foreign side of both author junction tables so Room resolves the
                // author relationship via the index instead of a full table scan. Names match Room's
                // generated `index_<table>_authorId` so the migrated schema validates against 43.json.
                connection.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_book_author_cross_ref_authorId " +
                        "ON book_author_cross_ref(authorId)",
                )

                connection.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_edition_author_cross_ref_authorId " +
                        "ON edition_author_cross_ref(authorId)",
                )
            }
        }

        // Hidden "up next in your series" entries only stored bare IDs, so once dismissed a book or
        // series could never be shown to the user for review/unblock. These columns let a dismiss write
        // capture display metadata alongside the ID, making the row self-describing and the Hidden
        // Suggestions screen offline-renderable with no follow-up network fetch. Existing rows default
        // to NULL and are backfilled lazily by `EnrichDismissedContinueSeriesMetadataUseCase` the first
        // time that screen loads.
        private val MIGRATION_43_44 = object : Migration(43, 44) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE dismissed_continue_series_books ADD COLUMN bookTitle TEXT DEFAULT NULL")
                connection.execSQL("ALTER TABLE dismissed_continue_series_books ADD COLUMN coverUrl TEXT DEFAULT NULL")
                connection.execSQL("ALTER TABLE dismissed_continue_series_books ADD COLUMN authorText TEXT DEFAULT NULL")
                connection.execSQL("ALTER TABLE dismissed_continue_series_books ADD COLUMN seriesName TEXT DEFAULT NULL")

                connection.execSQL("ALTER TABLE dismissed_continue_series ADD COLUMN seriesName TEXT DEFAULT NULL")
                connection.execSQL("ALTER TABLE dismissed_continue_series ADD COLUMN coverUrl TEXT DEFAULT NULL")
            }
        }

        // A hidden "up next in your series" book only stored its ID, so the series cursor
        // (`GetNextBookInSeries` walks forward from the last position the user read) could never move
        // past it: the same book was fetched and filtered out forever, and the series stopped
        // suggesting anything. These columns record where in the series the hidden book sits, so a
        // dismissal advances the cursor to the book after it. Existing rows default to NULL and are
        // backfilled lazily by `EnrichDismissedContinueSeriesMetadataUseCase`.
        private val MIGRATION_44_45 = object : Migration(44, 45) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE dismissed_continue_series_books ADD COLUMN seriesId INTEGER DEFAULT NULL")
                connection.execSQL("ALTER TABLE dismissed_continue_series_books ADD COLUMN seriesPosition REAL DEFAULT NULL")
            }
        }

        private val MIGRATION_29_30 = object : Migration(29, 30) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS pending_list_writes (
                            localId INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                            kind TEXT NOT NULL,
                            listId INTEGER,
                            listName TEXT,
                            bookId INTEGER,
                            editionId INTEGER,
                            listBookId INTEGER,
                            startPosition INTEGER,
                            orderedListBookIdsCsv TEXT,
                            enqueuedAt TEXT NOT NULL,
                            attempts INTEGER NOT NULL DEFAULT 0
                        )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_27_28 = object : Migration(27, 28) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE book_editions ADD COLUMN isbn13 TEXT DEFAULT NULL")

                connection.execSQL("DROP VIEW IF EXISTS book_edition_view")

                connection.execSQL(
                    """
                        CREATE VIEW `book_edition_view` AS SELECT
                                edition.*,
                                EXISTS(
                                    SELECT 1
                                    FROM list_books lb
                                    JOIN book_lists bl ON bl.id = lb.listId
                                    WHERE bl.slug = 'owned'
                                    AND (
                                        lb.editionId = edition.id
                                        OR lb.editionId = edition.canonicalId
                                        OR lb.editionId IN (
                                            SELECT sub.id FROM book_editions sub
                                            WHERE sub.canonicalId = edition.id
                                        )
                                    )
                                ) AS isOwned
                            FROM book_editions edition
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_25_26 = object : Migration(25, 26) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS tags (
                            id INTEGER NOT NULL PRIMARY KEY,
                            name TEXT NOT NULL
                        )
                    """.trimIndent(),
                )

                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS book_tag_cross_ref (
                            bookId INTEGER NOT NULL,
                            tagId INTEGER NOT NULL,
                            PRIMARY KEY(bookId, tagId)
                        )
                    """.trimIndent(),
                )

                connection.execSQL("CREATE INDEX IF NOT EXISTS index_book_tag_cross_ref_tagId ON book_tag_cross_ref(tagId)")
            }
        }

        // Lists gain a user-chosen privacy (public/private) rather than the create-list write always
        // assuming PUBLIC, and a queued CREATE_LIST write carries that choice so an offline create
        // doesn't silently replay as PUBLIC once connectivity returns.
        //
        // Both columns land in one migration because they are one feature and no build ever shipped
        // between them — splitting them would invent an intermediate version no install can be on.
        //
        // book_lists.privacySettingId is NOT NULL defaulting to PUBLIC (1): the value every list on
        // the server carries today, since the create path never sent anything else.
        // pending_list_writes.privacySettingId is nullable — every other pending list write kind
        // leaves it unset, and rows queued before this column existed fall back to PUBLIC at replay
        // time (see ListWriteReplay).
        private val MIGRATION_45_46 = object : Migration(45, 46) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE book_lists ADD COLUMN privacySettingId INTEGER NOT NULL DEFAULT 1")

                connection.execSQL("ALTER TABLE pending_list_writes ADD COLUMN privacySettingId INTEGER DEFAULT NULL")
            }
        }

        // The hidden-series row in Hidden Suggestions needs an italic scope caption ("Author ·
        // N books"), which the row didn't carry before: only `seriesName`/`coverUrl` were persisted.
        // These columns are display-only metadata, mirroring MIGRATION_43_44. Existing rows default
        // to NULL and are backfilled lazily by `EnrichDismissedContinueSeriesMetadataUseCase` the
        // first time that screen loads.
        private val MIGRATION_46_47 = object : Migration(46, 47) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE dismissed_continue_series ADD COLUMN authorText TEXT DEFAULT NULL")
                connection.execSQL("ALTER TABLE dismissed_continue_series ADD COLUMN bookCount INTEGER DEFAULT NULL")
            }
        }

        // Phase 1 of the local tag cache (roadmap step 10.16): a per-user tag vocabulary table so
        // previously-used tag names/categories can be suggested offline without a network round trip.
        // A local cache of the user's applied-tag vocabulary, used to derive tag-editor
        // suggestions. The composite primary key leads with userId so user/category-scoped reads
        // are index-covered.
        private val MIGRATION_47_48 = object : Migration(47, 48) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS user_tag_vocabulary (
                            userId INTEGER NOT NULL,
                            category TEXT NOT NULL,
                            name TEXT NOT NULL,
                            usageCount INTEGER NOT NULL DEFAULT 0,
                            PRIMARY KEY(userId, category, name)
                        )
                    """.trimIndent(),
                )
            }
        }

        // A progress update can now be backdated to a user-chosen timestamp; the pending-write queue
        // carries it for offline replay. Nullable so existing rows keep replaying with the "now" stamp.
        private val MIGRATION_48_49 = object : Migration(48, 49) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE pending_user_book_writes ADD COLUMN actionAt TEXT DEFAULT NULL")
            }
        }

        // The Roadmap screen's offline cache: a single row holding the raw ROADMAP.md text (not its
        // parsed form) plus when it was fetched, so a re-render (e.g. a parser fix) always reflows the
        // same cached markdown rather than a re-derived structure. See RoadmapRepositoryImpl.
        private val MIGRATION_49_50 = object : Migration(49, 50) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS roadmap_documents (
                            id INTEGER NOT NULL PRIMARY KEY,
                            markdown TEXT NOT NULL,
                            fetchedAtEpochMillis INTEGER NOT NULL
                        )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_50_51 = object : Migration(50, 51) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS progress_history (
                            localId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            bookId INTEGER NOT NULL,
                            actionAtEpochMillis INTEGER NOT NULL,
                            pages INTEGER,
                            seconds INTEGER,
                            pending INTEGER NOT NULL
                        )
                    """.trimIndent(),
                )

                connection.execSQL("CREATE INDEX IF NOT EXISTS index_progress_history_bookId ON progress_history (bookId)")
                connection.execSQL("ALTER TABLE pending_user_book_writes ADD COLUMN progressHistoryId INTEGER DEFAULT NULL")
            }
        }

        private val MIGRATION_51_52 = object : Migration(51, 52) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE pending_user_book_writes ADD COLUMN statusCode INTEGER DEFAULT NULL")
            }
        }

        private val MIGRATION_52_53 = object : Migration(52, 53) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("DROP TABLE IF EXISTS reading_log_entries")
            }
        }

        // The roadmap cache was a one-row table; the changelog needs a second document, so the cache is
        // keyed by document instead. The existing roadmap row is carried over under its key.
        private val MIGRATION_53_54 = object : Migration(53, 54) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS published_documents (
                            `key` TEXT NOT NULL PRIMARY KEY,
                            markdown TEXT NOT NULL,
                            fetchedAtEpochMillis INTEGER NOT NULL
                        )
                    """.trimIndent(),
                )

                connection.execSQL(
                    """
                        INSERT INTO published_documents (`key`, markdown, fetchedAtEpochMillis)
                        SELECT 'roadmap', markdown, fetchedAtEpochMillis FROM roadmap_documents
                    """.trimIndent(),
                )

                connection.execSQL("DROP TABLE roadmap_documents")
            }
        }

        private val MIGRATION_54_55 = object : Migration(54, 55) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS trending_books (
                            period TEXT NOT NULL,
                            bookId INTEGER NOT NULL,
                            rank INTEGER NOT NULL,
                            PRIMARY KEY(period, bookId),
                            FOREIGN KEY(bookId) REFERENCES books(id) ON UPDATE NO ACTION ON DELETE CASCADE
                        )
                    """.trimIndent(),
                )

                connection.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_trending_books_bookId ON trending_books (bookId)",
                )

                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS trending_meta (
                            period TEXT NOT NULL,
                            fetchedAtEpochMillis INTEGER NOT NULL,
                            PRIMARY KEY(period)
                        )
                    """.trimIndent(),
                )
            }
        }

        // Quotes replace the never-written local highlights table; Hardcover stores them as
        // reading_journals rows, so the new table mirrors those plus a sync state.
        private val MIGRATION_55_56 = object : Migration(55, 56) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS book_quotes (
                            localId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            remoteId INTEGER,
                            bookId INTEGER NOT NULL,
                            editionId INTEGER,
                            text TEXT NOT NULL,
                            privacySettingId INTEGER NOT NULL,
                            actionAtEpochMillis INTEGER NOT NULL,
                            positionType TEXT,
                            positionValue REAL,
                            positionPossible REAL,
                            positionPercent REAL,
                            syncState TEXT NOT NULL
                        )
                    """.trimIndent(),
                )

                connection.execSQL("CREATE INDEX IF NOT EXISTS index_book_quotes_bookId ON book_quotes (bookId)")
                connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_book_quotes_remoteId ON book_quotes (remoteId)")

                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS pending_quote_writes (
                            localId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            kind TEXT NOT NULL,
                            quoteLocalId INTEGER NOT NULL,
                            enqueuedAt TEXT NOT NULL,
                            attempts INTEGER NOT NULL
                        )
                    """.trimIndent(),
                )

                connection.execSQL("DROP TABLE IF EXISTS book_highlights")
            }
        }

        private val MIGRATION_56_57 = object : Migration(56, 57) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE book_quotes ADD COLUMN bookTitle TEXT")
            }
        }

        private val MIGRATION_57_58 = object : Migration(57, 58) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE book_quotes ADD COLUMN editionTitle TEXT")
                connection.execSQL("ALTER TABLE book_quotes ADD COLUMN editionCoverUrl TEXT")
            }
        }

        private val MIGRATION_58_59 = object : Migration(58, 59) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE reading_journals RENAME COLUMN updatedAt TO actionAt")
            }
        }

        private val MIGRATION_59_60 = object : Migration(59, 60) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE trending_books RENAME TO ranked_books")
                connection.execSQL("ALTER TABLE ranked_books RENAME COLUMN period TO listKey")
                connection.execSQL("DROP INDEX IF EXISTS index_trending_books_bookId")
                connection.execSQL("CREATE INDEX IF NOT EXISTS index_ranked_books_bookId ON ranked_books (bookId)")
                connection.execSQL("ALTER TABLE trending_meta RENAME TO ranked_list_meta")
                connection.execSQL("ALTER TABLE ranked_list_meta RENAME COLUMN period TO listKey")
            }
        }

        private val MIGRATION_60_61 = object : Migration(60, 61) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS hidden_recommendations (
                            bookId INTEGER NOT NULL,
                            bookTitle TEXT,
                            coverUrl TEXT,
                            authorText TEXT,
                            PRIMARY KEY(bookId)
                        )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_61_62 = object : Migration(61, 62) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS book_traits (
                            bookId INTEGER NOT NULL,
                            pace TEXT,
                            plotCharacterBalance INTEGER,
                            likeable TEXT,
                            believable TEXT,
                            wellDeveloped TEXT,
                            multiLayered TEXT,
                            definedByFlaws TEXT,
                            bipoc TEXT,
                            lgbtq TEXT,
                            writingStyle TEXT,
                            vivid INTEGER NOT NULL,
                            poetic INTEGER NOT NULL,
                            unconventional INTEGER NOT NULL,
                            updatedAt INTEGER NOT NULL,
                            PRIMARY KEY(bookId)
                        )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_62_63 = object : Migration(62, 63) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE authors ADD COLUMN isBipoc INTEGER")
                connection.execSQL("ALTER TABLE authors ADD COLUMN isLgbtq INTEGER")
                connection.execSQL("ALTER TABLE authors ADD COLUMN genderId INTEGER")
                connection.execSQL("ALTER TABLE books ADD COLUMN pages INTEGER")
            }
        }

        // Existing links default to primary authors.
        private val MIGRATION_65_66 = object : Migration(65, 66) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "ALTER TABLE book_author_cross_ref ADD COLUMN isPrimaryAuthor INTEGER NOT NULL DEFAULT 1",
                )
            }
        }

        // Existing reads keep null precision and edition pages.
        private val MIGRATION_66_67 = object : Migration(66, 67) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE user_book_reads ADD COLUMN finishedAtPrecision INTEGER")
                connection.execSQL("ALTER TABLE user_book_reads ADD COLUMN editionPages INTEGER")
            }
        }

        private val MIGRATION_78_79 = object : Migration(78, 79) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS `system_vibes` (`listKey` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                        "`description` TEXT, PRIMARY KEY(`listKey`))",
                )

                connection.execSQL(
                    """
                    INSERT INTO system_vibes (listKey, title, description)
                    SELECT listKey,
                        CASE listKey WHEN 'recommendations' THEN 'Recommendations' ELSE 'Top Picks' END,
                        CASE listKey
                            WHEN 'recommendations' THEN 'Books picked for you based on your reading history.'
                            ELSE 'The most popular books we think you''ll love.'
                        END
                    FROM ranked_list_meta
                    WHERE listKey IN ('recommendations', 'top-picks')
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_77_78 = object : Migration(77, 78) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "ALTER TABLE ranked_list_meta ADD COLUMN awaitingGeneration INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        private val MIGRATION_76_77 = object : Migration(76, 77) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_reading_journals_userBookId_event_actionAt` " +
                        "ON `reading_journals` (`userBookId`, `event`, `actionAt`)",
                )
            }
        }

        private val MIGRATION_75_76 = object : Migration(75, 76) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS `book_series_membership` (`bookId` INTEGER NOT NULL, " +
                        "`seriesId` INTEGER NOT NULL, `positions` TEXT NOT NULL, PRIMARY KEY(`bookId`, `seriesId`))",
                )

                connection.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_book_series_membership_seriesId` " +
                        "ON `book_series_membership` (`seriesId`)",
                )

                connection.execSQL(
                    "INSERT OR IGNORE INTO book_series_membership (bookId, seriesId, positions) " +
                        "SELECT id, seriesId, positionsInSeries FROM books WHERE seriesId IS NOT NULL",
                )

                connection.execSQL(
                    "UPDATE user_books SET fullyFetched = 0 " +
                        "WHERE bookId IN (SELECT id FROM books WHERE seriesId IS NOT NULL)",
                )
            }
        }

        private val MIGRATION_74_75 = object : Migration(74, 75) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE user_books ADD COLUMN fullyFetched INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_73_74 = object : Migration(73, 74) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE progress_history ADD COLUMN remoteId INTEGER")

                connection.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_progress_history_remoteId` " +
                        "ON `progress_history` (`remoteId`)",
                )

                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS `journal_sync_state` (`id` INTEGER NOT NULL, " +
                        "`newestUpdatedAtEpochMillis` INTEGER, `lastFullPassAtEpochMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))",
                )
            }
        }

        private val MIGRATION_72_73 = object : Migration(72, 73) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS `recommenders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `nameKey` TEXT NOT NULL, `note` TEXT)",
                )

                connection.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_recommenders_nameKey` ON `recommenders` (`nameKey`)",
                )

                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS `book_recommendations` (`bookId` INTEGER NOT NULL, " +
                        "`recommenderId` INTEGER NOT NULL, `note` TEXT, PRIMARY KEY(`bookId`, `recommenderId`), " +
                        "FOREIGN KEY(`recommenderId`) REFERENCES `recommenders`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )",
                )

                connection.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_book_recommendations_recommenderId` " +
                        "ON `book_recommendations` (`recommenderId`)",
                )
            }
        }

        private val MIGRATION_71_72 = object : Migration(71, 72) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS book_moods (
                            bookId INTEGER NOT NULL,
                            word TEXT NOT NULL,
                            isOwn INTEGER NOT NULL,
                            strength INTEGER,
                            PRIMARY KEY(bookId, isOwn, word)
                        )
                    """.trimIndent(),
                )

                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS mood_moments (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            bookId INTEGER NOT NULL,
                            word TEXT NOT NULL,
                            isOwn INTEGER NOT NULL,
                            strength INTEGER,
                            percent INTEGER,
                            page INTEGER,
                            seconds INTEGER,
                            recordedAt INTEGER NOT NULL
                        )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_70_71 = object : Migration(70, 71) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS did_not_finish_reasons (
                            bookId INTEGER NOT NULL,
                            notTheRightTime INTEGER NOT NULL,
                            notMyKindOfWriting INTEGER NOT NULL,
                            tooSlow INTEGER NOT NULL,
                            lostInterest INTEGER NOT NULL,
                            unwantedContent INTEGER NOT NULL,
                            ownWords TEXT,
                            updatedAt INTEGER NOT NULL,
                            PRIMARY KEY(bookId)
                        )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_69_70 = object : Migration(69, 70) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE book_copies ADD COLUMN priceThousandths INTEGER")
                connection.execSQL("ALTER TABLE book_copies ADD COLUMN priceCurrency TEXT")
            }
        }

        private val MIGRATION_68_69 = object : Migration(68, 69) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE book_editions ADD COLUMN language TEXT")
                connection.execSQL("ALTER TABLE book_editions ADD COLUMN languageFetched INTEGER NOT NULL DEFAULT 0")

                connection.execSQL("DROP VIEW IF EXISTS book_edition_view")

                connection.execSQL(
                    """
                        CREATE VIEW `book_edition_view` AS SELECT
                                edition.*,
                                EXISTS(
                                    SELECT 1
                                    FROM list_books lb
                                    JOIN book_lists bl ON bl.id = lb.listId
                                    WHERE bl.slug = 'owned'
                                    AND (
                                        lb.editionId = edition.id
                                        OR lb.editionId = edition.canonicalId
                                        OR lb.editionId IN (
                                            SELECT sub.id FROM book_editions sub
                                            WHERE sub.canonicalId = edition.id
                                        )
                                    )
                                ) AS isOwned
                            FROM book_editions edition
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_67_68 = object : Migration(67, 68) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS book_copies (
                            bookId INTEGER NOT NULL,
                            source TEXT,
                            customSource TEXT,
                            updatedAt INTEGER NOT NULL,
                            PRIMARY KEY(bookId)
                        )
                    """.trimIndent(),
                )
            }
        }

        // Existing rows get pagesRead 0 rather than a backfill from consecutive positions: the library
        // sync now refetches every book's journal and replaces its synced rows with computed values.
        private val MIGRATION_64_65 = object : Migration(64, 65) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE progress_history ADD COLUMN pagesRead INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_63_64 = object : Migration(63, 64) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS book_user_tags (
                            bookId INTEGER NOT NULL,
                            category TEXT NOT NULL,
                            name TEXT NOT NULL,
                            spoiler INTEGER NOT NULL,
                            PRIMARY KEY(bookId, category, name),
                            FOREIGN KEY(bookId) REFERENCES books(id) ON UPDATE NO ACTION ON DELETE CASCADE
                        )
                    """.trimIndent(),
                )

                connection.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_book_user_tags_bookId ON book_user_tags (bookId)",
                )
            }
        }

        // The single source of truth for the migration set, consumed by [build] and by migration
        // tests. Declared after every MIGRATION_* val so all are initialised before this references
        // them. Room selects the applicable path by version, so order here is for readability only.
        internal val ALL_MIGRATIONS: List<Migration> = listOf(
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12,
            MIGRATION_12_13,
            MIGRATION_13_14,
            MIGRATION_14_15,
            MIGRATION_15_16,
            MIGRATION_16_17,
            MIGRATION_17_18,
            MIGRATION_18_19,
            MIGRATION_19_20,
            MIGRATION_20_21,
            MIGRATION_21_22,
            MIGRATION_22_23,
            MIGRATION_23_24,
            MIGRATION_24_25,
            MIGRATION_25_26,
            MIGRATION_26_27,
            MIGRATION_27_28,
            MIGRATION_28_29,
            MIGRATION_29_30,
            MIGRATION_30_31,
            MIGRATION_31_32,
            MIGRATION_32_33,
            MIGRATION_33_34,
            MIGRATION_34_35,
            MIGRATION_35_36,
            MIGRATION_36_37,
            MIGRATION_37_38,
            MIGRATION_38_39,
            MIGRATION_39_40,
            MIGRATION_40_41,
            MIGRATION_41_42,
            MIGRATION_42_43,
            MIGRATION_43_44,
            MIGRATION_44_45,
            MIGRATION_45_46,
            MIGRATION_46_47,
            MIGRATION_47_48,
            MIGRATION_48_49,
            MIGRATION_49_50,
            MIGRATION_50_51,
            MIGRATION_51_52,
            MIGRATION_52_53,
            MIGRATION_53_54,
            MIGRATION_54_55,
            MIGRATION_55_56,
            MIGRATION_56_57,
            MIGRATION_57_58,
            MIGRATION_58_59,
            MIGRATION_59_60,
            MIGRATION_60_61,
            MIGRATION_61_62,
            MIGRATION_62_63,
            MIGRATION_63_64,
            MIGRATION_64_65,
            MIGRATION_65_66,
            MIGRATION_66_67,
            MIGRATION_67_68,
            MIGRATION_68_69,
            MIGRATION_69_70,
            MIGRATION_70_71,
            MIGRATION_71_72,
            MIGRATION_72_73,
            MIGRATION_73_74,
            MIGRATION_74_75,
            MIGRATION_75_76,
            MIGRATION_76_77,
            MIGRATION_77_78,
            MIGRATION_78_79,
        )
    }
}

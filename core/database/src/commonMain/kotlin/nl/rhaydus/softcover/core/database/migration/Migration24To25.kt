package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration24To25 : Migration(
    startVersion = 24,
    endVersion = 25,
) {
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

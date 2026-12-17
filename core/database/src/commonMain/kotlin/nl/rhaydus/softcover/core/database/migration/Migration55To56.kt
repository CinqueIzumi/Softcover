package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// Quotes replace the never-written local highlights table; Hardcover stores them as
// reading_journals rows, so the new table mirrors those plus a sync state.
internal object Migration55To56 : Migration(
    startVersion = 55,
    endVersion = 56,
) {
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

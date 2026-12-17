package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration50To51 : Migration(
    startVersion = 50,
    endVersion = 51,
) {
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

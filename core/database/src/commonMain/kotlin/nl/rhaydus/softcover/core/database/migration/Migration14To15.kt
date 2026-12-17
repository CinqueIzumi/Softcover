package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration14To15 : Migration(
    startVersion = 14,
    endVersion = 15,
) {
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

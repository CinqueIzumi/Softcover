package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration29To30 : Migration(
    startVersion = 29,
    endVersion = 30,
) {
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

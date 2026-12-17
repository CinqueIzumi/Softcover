package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration19To20 : Migration(
    startVersion = 19,
    endVersion = 20,
) {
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

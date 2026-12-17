package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration4To5 : Migration(
    startVersion = 4,
    endVersion = 5,
) {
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

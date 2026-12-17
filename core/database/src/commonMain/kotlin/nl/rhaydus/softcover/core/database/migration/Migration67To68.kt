package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration67To68 : Migration(
    startVersion = 67,
    endVersion = 68,
) {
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

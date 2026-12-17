package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration60To61 : Migration(
    startVersion = 60,
    endVersion = 61,
) {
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

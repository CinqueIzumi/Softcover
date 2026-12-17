package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration54To55 : Migration(
    startVersion = 54,
    endVersion = 55,
) {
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

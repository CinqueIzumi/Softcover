package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration63To64 : Migration(
    startVersion = 63,
    endVersion = 64,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS book_user_tags (
                    bookId INTEGER NOT NULL,
                    category TEXT NOT NULL,
                    name TEXT NOT NULL,
                    spoiler INTEGER NOT NULL,
                    PRIMARY KEY(bookId, category, name),
                    FOREIGN KEY(bookId) REFERENCES books(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )
            """.trimIndent(),
        )

        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS index_book_user_tags_bookId ON book_user_tags (bookId)",
        )
    }
}

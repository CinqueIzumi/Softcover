package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration6To7 : Migration(
    startVersion = 6,
    endVersion = 7,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS book_lists (
                    id INTEGER PRIMARY KEY NOT NULL,
                    name TEXT NOT NULL,
                    slug TEXT NOT NULL DEFAULT ''
                )
            """.trimIndent(),
        )

        try {
            connection.execSQL("ALTER TABLE book_lists ADD COLUMN slug TEXT NOT NULL DEFAULT ''")
        } catch (_: Exception) {
        }

        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS book_list_edition_cross_ref (
                    bookListId INTEGER NOT NULL,
                    editionId INTEGER NOT NULL,
                    PRIMARY KEY(bookListId, editionId),
                    FOREIGN KEY(bookListId) REFERENCES book_lists(id) ON DELETE CASCADE,
                    FOREIGN KEY(editionId) REFERENCES book_editions(id) ON DELETE CASCADE
                )
            """.trimIndent(),
        )

        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS index_book_list_edition_cross_ref_bookListId " +
                "ON book_list_edition_cross_ref(bookListId)",
        )

        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS index_book_list_edition_cross_ref_editionId " +
                "ON book_list_edition_cross_ref(editionId)",
        )
    }
}

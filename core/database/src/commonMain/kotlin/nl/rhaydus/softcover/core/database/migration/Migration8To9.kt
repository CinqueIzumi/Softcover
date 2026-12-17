package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration8To9 : Migration(
    startVersion = 8,
    endVersion = 9,
) {
    override fun migrate(connection: SQLiteConnection) {
        try {
            connection.execSQL("ALTER TABLE book_lists ADD COLUMN slug TEXT NOT NULL DEFAULT ''")
        } catch (_: Exception) {
        }

        connection.execSQL(
            """
        CREATE TABLE IF NOT EXISTS list_books (
            listBookId INTEGER NOT NULL,
            listId INTEGER NOT NULL,
            bookId INTEGER NOT NULL,
            editionId INTEGER NOT NULL,
            position INTEGER,
            PRIMARY KEY(listId, bookId, editionId, listBookId),
            FOREIGN KEY(listId) REFERENCES book_lists(id) ON UPDATE NO ACTION ON DELETE NO ACTION,
            FOREIGN KEY(bookId) REFERENCES books(id) ON UPDATE NO ACTION ON DELETE NO ACTION,
            FOREIGN KEY(editionId) REFERENCES book_editions(id) ON UPDATE NO ACTION ON DELETE NO ACTION
        )
            """.trimIndent(),
        )

        connection.execSQL(
            """
        INSERT INTO list_books (listId, bookId, editionId)
        SELECT bler.bookListId, be.bookId, bler.editionId
        FROM book_list_edition_cross_ref bler
        JOIN book_editions be ON bler.editionId = be.id
            """.trimIndent(),
        )

        connection.execSQL("DROP VIEW IF EXISTS book_edition_view")

        connection.execSQL(
            """
        CREATE VIEW `book_edition_view` AS SELECT
                edition.*,
                EXISTS(
                    SELECT 1
                    FROM list_books lb
                    JOIN book_lists bl ON bl.id = lb.listId
                    WHERE lb.editionId = edition.id
                    AND bl.slug = 'owned'
                ) AS isOwned
            FROM book_editions edition
            """.trimIndent(),
        )

        connection.execSQL("DROP TABLE IF EXISTS book_list_edition_cross_ref")

        connection.execSQL("CREATE INDEX IF NOT EXISTS index_list_books_listId ON list_books(listId)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS index_list_books_bookId ON list_books(bookId)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS index_list_books_editionId ON list_books(editionId)")
    }
}

package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration11To12 : Migration(
    startVersion = 11,
    endVersion = 12,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
                CREATE TABLE list_books_new (
                    listBookId INTEGER NOT NULL,
                    listId INTEGER NOT NULL,
                    bookId INTEGER NOT NULL,
                    editionId INTEGER NOT NULL,
                    position INTEGER,
                    PRIMARY KEY(listId, bookId, editionId, listBookId)
                )
            """.trimIndent(),
        )

        connection.execSQL(
            """
                INSERT INTO list_books_new (listBookId, listId, bookId, editionId, position)
                SELECT listBookId, listId, bookId, editionId, position FROM list_books
            """.trimIndent(),
        )

        connection.execSQL("DROP TABLE list_books")
        connection.execSQL("ALTER TABLE list_books_new RENAME TO list_books")

        connection.execSQL("CREATE INDEX IF NOT EXISTS index_list_books_listId ON list_books(listId)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS index_list_books_bookId ON list_books(bookId)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS index_list_books_editionId ON list_books(editionId)")
    }
}

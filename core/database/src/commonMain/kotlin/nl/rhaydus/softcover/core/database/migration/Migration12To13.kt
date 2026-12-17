package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration12To13 : Migration(
    startVersion = 12,
    endVersion = 13,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE book_editions ADD COLUMN localImagePath TEXT DEFAULT NULL")

        connection.execSQL("DROP VIEW IF EXISTS book_edition_view")

        connection.execSQL(
            "CREATE VIEW `book_edition_view` AS SELECT${' '}\n" +
                "        edition.*,\n" +
                "        EXISTS(\n" +
                "            SELECT 1\n" +
                "            FROM list_books lb\n" +
                "            JOIN book_lists bl ON bl.id = lb.listId\n" +
                "            WHERE lb.editionId = edition.id\n" +
                "            AND bl.slug = 'owned'\n" +
                "        ) AS isOwned\n" +
                "    FROM book_editions edition",
        )
    }
}

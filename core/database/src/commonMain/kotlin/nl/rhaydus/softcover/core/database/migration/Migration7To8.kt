package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration7To8 : Migration(
    startVersion = 7,
    endVersion = 8,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
    CREATE VIEW `book_edition_view` AS SELECT
            edition.*,
            EXISTS(
                SELECT 1
                FROM book_list_edition_cross_ref bler
                JOIN book_lists bl ON bl.id = bler.bookListId
                WHERE bler.editionId = edition.id
                AND bl.slug = 'owned'
            ) AS isOwned
        FROM book_editions edition
            """.trimIndent(),
        )
    }
}

package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration10To11 : Migration(
    startVersion = 10,
    endVersion = 11,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
                DELETE FROM book_editions
                WHERE id NOT IN (
                    SELECT editionId FROM user_books WHERE editionId IS NOT NULL
                )
                AND id NOT IN (
                    SELECT editionId FROM list_books
                )
            """.trimIndent(),
        )

        connection.execSQL(
            """
                DELETE FROM edition_author_cross_ref
                WHERE editionId NOT IN (SELECT id FROM book_editions)
            """.trimIndent(),
        )

        connection.execSQL(
            """
                DELETE FROM authors
                WHERE id NOT IN (SELECT authorId FROM book_author_cross_ref)
                AND id NOT IN (SELECT authorId FROM edition_author_cross_ref)
            """.trimIndent(),
        )
    }
}

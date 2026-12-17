package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration23To24 : Migration(
    startVersion = 23,
    endVersion = 24,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE books ADD COLUMN releaseDate TEXT DEFAULT NULL")
        connection.execSQL("ALTER TABLE book_editions ADD COLUMN releaseDate TEXT DEFAULT NULL")

        connection.execSQL("DROP VIEW IF EXISTS book_edition_view")

        connection.execSQL(
            """
                CREATE VIEW `book_edition_view` AS SELECT
                        edition.*,
                        EXISTS(
                            SELECT 1
                            FROM list_books lb
                            JOIN book_lists bl ON bl.id = lb.listId
                            WHERE bl.slug = 'owned'
                            AND (
                                lb.editionId = edition.id
                                OR lb.editionId = edition.canonicalId
                                OR lb.editionId IN (
                                    SELECT sub.id FROM book_editions sub
                                    WHERE sub.canonicalId = edition.id
                                )
                            )
                        ) AS isOwned
                    FROM book_editions edition
            """.trimIndent(),
        )
    }
}

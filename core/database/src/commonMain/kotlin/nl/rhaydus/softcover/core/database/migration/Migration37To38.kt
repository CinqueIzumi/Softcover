package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// Editions gain Hardcover's reading_format_id (1=Physical, 2=Audio, 3=Both, 4=Ebook),
// surfaced in the edition selector. ADD COLUMN is safe on SQLite < 3.35 (minSdk 26); the
// view selects edition.*, so it is dropped and recreated to expose the new column.
internal object Migration37To38 : Migration(
    startVersion = 37,
    endVersion = 38,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE book_editions ADD COLUMN readingFormatId INTEGER DEFAULT NULL")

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

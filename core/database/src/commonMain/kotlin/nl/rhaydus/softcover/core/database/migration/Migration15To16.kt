package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration15To16 : Migration(
    startVersion = 15,
    endVersion = 16,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE book_editions ADD COLUMN audioSeconds INTEGER DEFAULT NULL")
        connection.execSQL("ALTER TABLE user_book_reads ADD COLUMN currentSeconds INTEGER DEFAULT NULL")

        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS book_deadlines_new (
                    bookId INTEGER NOT NULL PRIMARY KEY,
                    deadlineDate TEXT NOT NULL,
                    setAt TEXT NOT NULL,
                    initialPerDay REAL NOT NULL,
                    unit TEXT NOT NULL DEFAULT 'PAGES'
                )
            """.trimIndent(),
        )

        connection.execSQL(
            """
                INSERT INTO book_deadlines_new (bookId, deadlineDate, setAt, initialPerDay, unit)
                SELECT bookId, deadlineDate, setAt, initialPagesPerDay, 'PAGES'
                FROM book_deadlines
            """.trimIndent(),
        )

        connection.execSQL("DROP TABLE book_deadlines")
        connection.execSQL("ALTER TABLE book_deadlines_new RENAME TO book_deadlines")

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

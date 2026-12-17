package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// Editions gain `localImageUrl` — the URL a locally-persisted cover file was downloaded from
// — so a refresh can detect when the cover URL changed and evict the stale local file (covers
// weren't updating on refresh). ADD COLUMN is safe on SQLite < 3.35 (minSdk 26); the view
// selects edition.*, so it is dropped and recreated. Existing rows default to NULL, which is
// treated as unknown provenance: any already-cached cover is re-fetched on the next refresh.
internal object Migration41To42 : Migration(
    startVersion = 41,
    endVersion = 42,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE book_editions ADD COLUMN localImageUrl TEXT DEFAULT NULL")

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

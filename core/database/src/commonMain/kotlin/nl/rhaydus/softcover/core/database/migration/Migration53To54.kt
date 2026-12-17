package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// The roadmap cache was a one-row table; the changelog needs a second document, so the cache is
// keyed by document instead. The existing roadmap row is carried over under its key.
internal object Migration53To54 : Migration(
    startVersion = 53,
    endVersion = 54,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS published_documents (
                    `key` TEXT NOT NULL PRIMARY KEY,
                    markdown TEXT NOT NULL,
                    fetchedAtEpochMillis INTEGER NOT NULL
                )
            """.trimIndent(),
        )

        connection.execSQL(
            """
                INSERT INTO published_documents (`key`, markdown, fetchedAtEpochMillis)
                SELECT 'roadmap', markdown, fetchedAtEpochMillis FROM roadmap_documents
            """.trimIndent(),
        )

        connection.execSQL("DROP TABLE roadmap_documents")
    }
}

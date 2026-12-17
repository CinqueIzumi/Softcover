package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// The Roadmap screen's offline cache: a single row holding the raw ROADMAP.md text (not its
// parsed form) plus when it was fetched, so a re-render (e.g. a parser fix) always reflows the
// same cached markdown rather than a re-derived structure. See RoadmapRepositoryImpl.
internal object Migration49To50 : Migration(
    startVersion = 49,
    endVersion = 50,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS roadmap_documents (
                    id INTEGER NOT NULL PRIMARY KEY,
                    markdown TEXT NOT NULL,
                    fetchedAtEpochMillis INTEGER NOT NULL
                )
            """.trimIndent(),
        )
    }
}

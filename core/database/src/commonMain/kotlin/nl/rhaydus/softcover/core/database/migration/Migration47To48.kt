package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// Phase 1 of the local tag cache (roadmap step 10.16): a per-user tag vocabulary table so
// previously-used tag names/categories can be suggested offline without a network round trip.
// A local cache of the user's applied-tag vocabulary, used to derive tag-editor
// suggestions. The composite primary key leads with userId so user/category-scoped reads
// are index-covered.
internal object Migration47To48 : Migration(
    startVersion = 47,
    endVersion = 48,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS user_tag_vocabulary (
                    userId INTEGER NOT NULL,
                    category TEXT NOT NULL,
                    name TEXT NOT NULL,
                    usageCount INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY(userId, category, name)
                )
            """.trimIndent(),
        )
    }
}

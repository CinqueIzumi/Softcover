package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// Books gain Hardcover's `headline` — a short editorial standfirst surfaced above the
// book-detail description. ADD COLUMN is safe on SQLite < 3.35 (minSdk 26); existing rows
// default to an empty headline and refill on the next book-detail refresh.
internal object Migration38To39 : Migration(
    startVersion = 38,
    endVersion = 39,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE books ADD COLUMN headline TEXT NOT NULL DEFAULT ''")
    }
}

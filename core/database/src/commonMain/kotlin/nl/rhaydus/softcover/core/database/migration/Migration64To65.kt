package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// Existing rows get pagesRead 0 rather than a backfill from consecutive positions: the library
// sync now refetches every book's journal and replaces its synced rows with computed values.
internal object Migration64To65 : Migration(
    startVersion = 64,
    endVersion = 65,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE progress_history ADD COLUMN pagesRead INTEGER NOT NULL DEFAULT 0")
    }
}

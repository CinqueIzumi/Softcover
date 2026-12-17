package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// Lists gain a cached freshness `signature` (updated_at + list_books count + max list_book
// updated_at) so a full refresh can skip re-fetching a list's contents when nothing changed.
// ADD COLUMN is safe on SQLite < 3.35 (minSdk 26); existing rows default to NULL, which forces
// one re-fetch per list on the first refresh after upgrade.
internal object Migration40To41 : Migration(
    startVersion = 40,
    endVersion = 41,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE book_lists ADD COLUMN signature TEXT DEFAULT NULL")
    }
}

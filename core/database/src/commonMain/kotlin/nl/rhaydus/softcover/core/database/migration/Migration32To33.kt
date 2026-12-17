package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// The pending-write queue now also carries personal-review publishes, which need the review
// body and its spoiler flag for offline replay; both are nullable so existing rows are intact.
internal object Migration32To33 : Migration(
    startVersion = 32,
    endVersion = 33,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE pending_user_book_writes ADD COLUMN reviewBody TEXT DEFAULT NULL")

        connection.execSQL("ALTER TABLE pending_user_book_writes ADD COLUMN reviewHasSpoilers INTEGER DEFAULT NULL")
    }
}

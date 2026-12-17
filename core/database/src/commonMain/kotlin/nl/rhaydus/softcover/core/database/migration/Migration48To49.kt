package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// A progress update can now be backdated to a user-chosen timestamp; the pending-write queue
// carries it for offline replay. Nullable so existing rows keep replaying with the "now" stamp.
internal object Migration48To49 : Migration(
    startVersion = 48,
    endVersion = 49,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE pending_user_book_writes ADD COLUMN actionAt TEXT DEFAULT NULL")
    }
}

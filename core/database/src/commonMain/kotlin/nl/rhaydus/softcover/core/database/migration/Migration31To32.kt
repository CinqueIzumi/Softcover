package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// The pending-write queue is no longer progress-only (it carries mark-as-read and rating
// writes too), so the table and its unique index are renamed to match the generalised model.
internal object Migration31To32 : Migration(
    startVersion = 31,
    endVersion = 32,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE pending_progress_updates RENAME TO pending_user_book_writes")

        connection.execSQL("DROP INDEX IF EXISTS index_pending_progress_updates_userBookId_kind")

        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_pending_user_book_writes_userBookId_kind " +
                "ON pending_user_book_writes(userBookId, kind)",
        )
    }
}

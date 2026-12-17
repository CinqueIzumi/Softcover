package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration30To31 : Migration(
    startVersion = 30,
    endVersion = 31,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE pending_progress_updates ADD COLUMN rating REAL DEFAULT NULL")
    }
}

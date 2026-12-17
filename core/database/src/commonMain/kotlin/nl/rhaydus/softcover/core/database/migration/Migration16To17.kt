package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration16To17 : Migration(
    startVersion = 16,
    endVersion = 17,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE list_books ADD COLUMN addedAt TEXT DEFAULT NULL")
    }
}

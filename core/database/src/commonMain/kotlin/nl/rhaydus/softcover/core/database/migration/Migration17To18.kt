package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration17To18 : Migration(
    startVersion = 17,
    endVersion = 18,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE user_books ADD COLUMN createdAt TEXT DEFAULT NULL")
    }
}

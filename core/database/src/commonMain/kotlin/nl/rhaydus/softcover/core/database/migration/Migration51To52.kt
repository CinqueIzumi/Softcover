package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration51To52 : Migration(
    startVersion = 51,
    endVersion = 52,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE pending_user_book_writes ADD COLUMN statusCode INTEGER DEFAULT NULL")
    }
}

package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration28To29 : Migration(
    startVersion = 28,
    endVersion = 29,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE book_lists ADD COLUMN ranked INTEGER NOT NULL DEFAULT 0")
    }
}

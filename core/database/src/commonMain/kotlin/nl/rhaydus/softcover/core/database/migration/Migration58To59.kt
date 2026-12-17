package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration58To59 : Migration(
    startVersion = 58,
    endVersion = 59,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE reading_journals RENAME COLUMN updatedAt TO actionAt")
    }
}

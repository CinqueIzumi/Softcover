package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration77To78 : Migration(
    startVersion = 77,
    endVersion = 78,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE ranked_list_meta ADD COLUMN awaitingGeneration INTEGER NOT NULL DEFAULT 0",
        )
    }
}

package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration74To75 : Migration(
    startVersion = 74,
    endVersion = 75,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE user_books ADD COLUMN fullyFetched INTEGER NOT NULL DEFAULT 0")
    }
}

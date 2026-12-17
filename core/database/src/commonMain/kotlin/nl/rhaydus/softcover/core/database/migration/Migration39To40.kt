package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration39To40 : Migration(
    startVersion = 39,
    endVersion = 40,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE tags ADD COLUMN category TEXT NOT NULL DEFAULT 'OTHER'")

        connection.execSQL("ALTER TABLE book_tag_cross_ref ADD COLUMN count INTEGER NOT NULL DEFAULT 0")
    }
}

package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// Existing links default to primary authors.
internal object Migration65To66 : Migration(
    startVersion = 65,
    endVersion = 66,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE book_author_cross_ref ADD COLUMN isPrimaryAuthor INTEGER NOT NULL DEFAULT 1",
        )
    }
}

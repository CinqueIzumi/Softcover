package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// Existing reads keep null precision and edition pages.
internal object Migration66To67 : Migration(
    startVersion = 66,
    endVersion = 67,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE user_book_reads ADD COLUMN finishedAtPrecision INTEGER")
        connection.execSQL("ALTER TABLE user_book_reads ADD COLUMN editionPages INTEGER")
    }
}

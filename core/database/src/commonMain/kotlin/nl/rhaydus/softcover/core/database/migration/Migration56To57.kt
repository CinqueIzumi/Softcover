package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration56To57 : Migration(
    startVersion = 56,
    endVersion = 57,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE book_quotes ADD COLUMN bookTitle TEXT")
    }
}

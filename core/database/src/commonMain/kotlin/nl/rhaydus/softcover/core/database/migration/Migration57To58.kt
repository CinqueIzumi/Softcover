package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration57To58 : Migration(
    startVersion = 57,
    endVersion = 58,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE book_quotes ADD COLUMN editionTitle TEXT")
        connection.execSQL("ALTER TABLE book_quotes ADD COLUMN editionCoverUrl TEXT")
    }
}

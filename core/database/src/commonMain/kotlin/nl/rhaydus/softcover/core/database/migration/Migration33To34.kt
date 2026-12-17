package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// The user's own review text now rides on the cached user_book row (Hardcover is the source
// of truth; the local copy is overwritten on every refresh), so the column is added here.
internal object Migration33To34 : Migration(
    startVersion = 33,
    endVersion = 34,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE user_books ADD COLUMN review TEXT DEFAULT NULL")
    }
}

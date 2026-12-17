package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// The local personal-review draft store is retired — reviews are now owned by Hardcover and
// cached on the user_book row — so its table is dropped.
internal object Migration34To35 : Migration(
    startVersion = 34,
    endVersion = 35,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS personal_reviews")
    }
}

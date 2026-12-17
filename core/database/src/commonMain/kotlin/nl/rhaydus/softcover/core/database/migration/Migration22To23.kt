package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration22To23 : Migration(
    startVersion = 22,
    endVersion = 23,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS dismissed_continue_series_books (
                    bookId INTEGER NOT NULL PRIMARY KEY
                )
            """.trimIndent(),
        )

        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS dismissed_continue_series (
                    seriesId INTEGER NOT NULL PRIMARY KEY
                )
            """.trimIndent(),
        )
    }
}

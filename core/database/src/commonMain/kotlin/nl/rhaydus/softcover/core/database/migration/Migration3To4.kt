package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration3To4 : Migration(
    startVersion = 3,
    endVersion = 4,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
    ALTER TABLE book_editions
    ADD COLUMN format TEXT NOT NULL DEFAULT ''
            """.trimIndent(),
        )
    }
}

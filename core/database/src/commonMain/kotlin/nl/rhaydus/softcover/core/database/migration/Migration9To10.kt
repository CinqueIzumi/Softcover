package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration9To10 : Migration(
    startVersion = 9,
    endVersion = 10,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
    CREATE TABLE IF NOT EXISTS book_series (
        id INTEGER NOT NULL,
        name TEXT NOT NULL,
        amountOfBooks INTEGER NOT NULL,
        PRIMARY KEY(id)
    )
            """.trimIndent(),
        )

        connection.execSQL("ALTER TABLE books ADD COLUMN seriesId INTEGER DEFAULT NULL")
        connection.execSQL("ALTER TABLE books ADD COLUMN positionInSeries INTEGER DEFAULT NULL")
    }
}

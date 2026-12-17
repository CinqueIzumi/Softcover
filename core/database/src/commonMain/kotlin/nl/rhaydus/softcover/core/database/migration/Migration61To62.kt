package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration61To62 : Migration(
    startVersion = 61,
    endVersion = 62,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS book_traits (
                    bookId INTEGER NOT NULL,
                    pace TEXT,
                    plotCharacterBalance INTEGER,
                    likeable TEXT,
                    believable TEXT,
                    wellDeveloped TEXT,
                    multiLayered TEXT,
                    definedByFlaws TEXT,
                    bipoc TEXT,
                    lgbtq TEXT,
                    writingStyle TEXT,
                    vivid INTEGER NOT NULL,
                    poetic INTEGER NOT NULL,
                    unconventional INTEGER NOT NULL,
                    updatedAt INTEGER NOT NULL,
                    PRIMARY KEY(bookId)
                )
            """.trimIndent(),
        )
    }
}

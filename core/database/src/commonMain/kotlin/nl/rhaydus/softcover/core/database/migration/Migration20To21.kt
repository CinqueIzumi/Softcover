package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration20To21 : Migration(
    startVersion = 20,
    endVersion = 21,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
                CREATE TABLE books_new (
                    id INTEGER NOT NULL PRIMARY KEY,
                    title TEXT NOT NULL,
                    defaultEditionId INTEGER,
                    rating REAL NOT NULL,
                    description TEXT NOT NULL,
                    releaseYear INTEGER NOT NULL,
                    coverUrl TEXT NOT NULL,
                    usersCount INTEGER NOT NULL,
                    ratingsCount INTEGER NOT NULL DEFAULT 0,
                    positionInSeries REAL,
                    seriesId INTEGER
                )
            """.trimIndent(),
        )

        connection.execSQL(
            """
                INSERT INTO books_new (
                    id,
                    title,
                    defaultEditionId,
                    rating,
                    description,
                    releaseYear,
                    coverUrl,
                    usersCount,
                    ratingsCount,
                    positionInSeries,
                    seriesId
                )
                SELECT
                    id,
                    title,
                    defaultEditionId,
                    rating,
                    description,
                    releaseYear,
                    coverUrl,
                    usersCount,
                    ratingsCount,
                    CAST(positionInSeries AS REAL),
                    seriesId
                FROM books
            """.trimIndent(),
        )

        connection.execSQL("DROP TABLE books")
        connection.execSQL("ALTER TABLE books_new RENAME TO books")
    }
}

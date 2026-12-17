package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration71To72 : Migration(
    startVersion = 71,
    endVersion = 72,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS book_moods (
                    bookId INTEGER NOT NULL,
                    word TEXT NOT NULL,
                    isOwn INTEGER NOT NULL,
                    strength INTEGER,
                    PRIMARY KEY(bookId, isOwn, word)
                )
            """.trimIndent(),
        )

        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS mood_moments (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    bookId INTEGER NOT NULL,
                    word TEXT NOT NULL,
                    isOwn INTEGER NOT NULL,
                    strength INTEGER,
                    percent INTEGER,
                    page INTEGER,
                    seconds INTEGER,
                    recordedAt INTEGER NOT NULL
                )
            """.trimIndent(),
        )
    }
}

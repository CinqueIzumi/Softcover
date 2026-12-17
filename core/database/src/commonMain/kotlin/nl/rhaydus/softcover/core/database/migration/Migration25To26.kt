package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration25To26 : Migration(
    startVersion = 25,
    endVersion = 26,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS tags (
                    id INTEGER NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL
                )
            """.trimIndent(),
        )

        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS book_tag_cross_ref (
                    bookId INTEGER NOT NULL,
                    tagId INTEGER NOT NULL,
                    PRIMARY KEY(bookId, tagId)
                )
            """.trimIndent(),
        )

        connection.execSQL("CREATE INDEX IF NOT EXISTS index_book_tag_cross_ref_tagId ON book_tag_cross_ref(tagId)")
    }
}

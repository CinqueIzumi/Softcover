package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration59To60 : Migration(
    startVersion = 59,
    endVersion = 60,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE trending_books RENAME TO ranked_books")
        connection.execSQL("ALTER TABLE ranked_books RENAME COLUMN period TO listKey")
        connection.execSQL("DROP INDEX IF EXISTS index_trending_books_bookId")
        connection.execSQL("CREATE INDEX IF NOT EXISTS index_ranked_books_bookId ON ranked_books (bookId)")
        connection.execSQL("ALTER TABLE trending_meta RENAME TO ranked_list_meta")
        connection.execSQL("ALTER TABLE ranked_list_meta RENAME COLUMN period TO listKey")
    }
}

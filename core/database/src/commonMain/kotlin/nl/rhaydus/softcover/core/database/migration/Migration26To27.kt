package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration26To27 : Migration(
    startVersion = 26,
    endVersion = 27,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS shelf_manual_order (
                    statusCode INTEGER NOT NULL,
                    bookId INTEGER NOT NULL,
                    position INTEGER NOT NULL,
                    PRIMARY KEY(statusCode, bookId)
                )
            """.trimIndent(),
        )

        connection.execSQL("CREATE INDEX IF NOT EXISTS index_shelf_manual_order_statusCode ON shelf_manual_order(statusCode)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS index_shelf_manual_order_bookId ON shelf_manual_order(bookId)")
    }
}

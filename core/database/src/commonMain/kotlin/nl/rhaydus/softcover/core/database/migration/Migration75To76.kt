package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration75To76 : Migration(
    startVersion = 75,
    endVersion = 76,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `book_series_membership` (`bookId` INTEGER NOT NULL, " +
                "`seriesId` INTEGER NOT NULL, `positions` TEXT NOT NULL, PRIMARY KEY(`bookId`, `seriesId`))",
        )

        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_book_series_membership_seriesId` " +
                "ON `book_series_membership` (`seriesId`)",
        )

        connection.execSQL(
            "INSERT OR IGNORE INTO book_series_membership (bookId, seriesId, positions) " +
                "SELECT id, seriesId, positionsInSeries FROM books WHERE seriesId IS NOT NULL",
        )

        connection.execSQL(
            "UPDATE user_books SET fullyFetched = 0 " +
                "WHERE bookId IN (SELECT id FROM books WHERE seriesId IS NOT NULL)",
        )
    }
}

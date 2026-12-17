package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration72To73 : Migration(
    startVersion = 72,
    endVersion = 73,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `recommenders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `nameKey` TEXT NOT NULL, `note` TEXT)",
        )

        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_recommenders_nameKey` ON `recommenders` (`nameKey`)",
        )

        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `book_recommendations` (`bookId` INTEGER NOT NULL, " +
                "`recommenderId` INTEGER NOT NULL, `note` TEXT, PRIMARY KEY(`bookId`, `recommenderId`), " +
                "FOREIGN KEY(`recommenderId`) REFERENCES `recommenders`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
        )

        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_book_recommendations_recommenderId` " +
                "ON `book_recommendations` (`recommenderId`)",
        )
    }
}

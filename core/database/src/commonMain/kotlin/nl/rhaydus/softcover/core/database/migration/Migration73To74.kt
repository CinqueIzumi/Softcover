package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration73To74 : Migration(
    startVersion = 73,
    endVersion = 74,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE progress_history ADD COLUMN remoteId INTEGER")

        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_progress_history_remoteId` " +
                "ON `progress_history` (`remoteId`)",
        )

        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `journal_sync_state` (`id` INTEGER NOT NULL, " +
                "`newestUpdatedAtEpochMillis` INTEGER, `lastFullPassAtEpochMillis` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))",
        )
    }
}

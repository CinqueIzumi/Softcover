package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration76To77 : Migration(
    startVersion = 76,
    endVersion = 77,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_reading_journals_userBookId_event_actionAt` " +
                "ON `reading_journals` (`userBookId`, `event`, `actionAt`)",
        )
    }
}

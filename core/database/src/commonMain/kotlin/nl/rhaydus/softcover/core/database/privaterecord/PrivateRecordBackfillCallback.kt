package nl.rhaydus.softcover.core.database.privaterecord

import androidx.room.RoomDatabase
import androidx.sqlite.SQLiteConnection

internal class PrivateRecordBackfillCallback(
    private val legacyDatabasePath: String,
    private val legacyUserId: Int,
) : RoomDatabase.Callback() {
    override fun onCreate(connection: SQLiteConnection) {
        PrivateRecordBackfill.copyFromLegacyDatabase(
            target = connection,
            legacyDatabasePath = legacyDatabasePath,
            userId = legacyUserId,
        )
    }
}

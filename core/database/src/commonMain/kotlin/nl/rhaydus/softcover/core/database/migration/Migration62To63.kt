package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration62To63 : Migration(
    startVersion = 62,
    endVersion = 63,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE authors ADD COLUMN isBipoc INTEGER")
        connection.execSQL("ALTER TABLE authors ADD COLUMN isLgbtq INTEGER")
        connection.execSQL("ALTER TABLE authors ADD COLUMN genderId INTEGER")
        connection.execSQL("ALTER TABLE books ADD COLUMN pages INTEGER")
    }
}

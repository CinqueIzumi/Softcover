package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration69To70 : Migration(
    startVersion = 69,
    endVersion = 70,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE book_copies ADD COLUMN priceThousandths INTEGER")
        connection.execSQL("ALTER TABLE book_copies ADD COLUMN priceCurrency TEXT")
    }
}

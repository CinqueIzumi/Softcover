package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// Hidden "up next in your series" entries only stored bare IDs, so once dismissed a book or
// series could never be shown to the user for review/unblock. These columns let a dismiss write
// capture display metadata alongside the ID, making the row self-describing and the Hidden
// Suggestions screen offline-renderable with no follow-up network fetch. Existing rows default
// to NULL and are backfilled lazily by `EnrichDismissedContinueSeriesMetadataUseCase` the first
// time that screen loads.
internal object Migration43To44 : Migration(
    startVersion = 43,
    endVersion = 44,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE dismissed_continue_series_books ADD COLUMN bookTitle TEXT DEFAULT NULL")
        connection.execSQL("ALTER TABLE dismissed_continue_series_books ADD COLUMN coverUrl TEXT DEFAULT NULL")
        connection.execSQL("ALTER TABLE dismissed_continue_series_books ADD COLUMN authorText TEXT DEFAULT NULL")
        connection.execSQL("ALTER TABLE dismissed_continue_series_books ADD COLUMN seriesName TEXT DEFAULT NULL")

        connection.execSQL("ALTER TABLE dismissed_continue_series ADD COLUMN seriesName TEXT DEFAULT NULL")
        connection.execSQL("ALTER TABLE dismissed_continue_series ADD COLUMN coverUrl TEXT DEFAULT NULL")
    }
}

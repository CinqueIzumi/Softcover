package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// A hidden "up next in your series" book only stored its ID, so the series cursor
// (`GetNextBookInSeries` walks forward from the last position the user read) could never move
// past it: the same book was fetched and filtered out forever, and the series stopped
// suggesting anything. These columns record where in the series the hidden book sits, so a
// dismissal advances the cursor to the book after it. Existing rows default to NULL and are
// backfilled lazily by `EnrichDismissedContinueSeriesMetadataUseCase`.
internal object Migration44To45 : Migration(
    startVersion = 44,
    endVersion = 45,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE dismissed_continue_series_books ADD COLUMN seriesId INTEGER DEFAULT NULL")
        connection.execSQL("ALTER TABLE dismissed_continue_series_books ADD COLUMN seriesPosition REAL DEFAULT NULL")
    }
}

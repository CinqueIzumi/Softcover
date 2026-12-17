package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// The hidden-series row in Hidden Suggestions needs an italic scope caption ("Author ·
// N books"), which the row didn't carry before: only `seriesName`/`coverUrl` were persisted.
// These columns are display-only metadata, mirroring Migration43To44. Existing rows default
// to NULL and are backfilled lazily by `EnrichDismissedContinueSeriesMetadataUseCase` the
// first time that screen loads.
internal object Migration46To47 : Migration(
    startVersion = 46,
    endVersion = 47,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE dismissed_continue_series ADD COLUMN authorText TEXT DEFAULT NULL")
        connection.execSQL("ALTER TABLE dismissed_continue_series ADD COLUMN bookCount INTEGER DEFAULT NULL")
    }
}

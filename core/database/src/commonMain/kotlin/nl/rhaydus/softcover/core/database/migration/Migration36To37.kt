package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// Reading sessions gain honest pause tracking: pausedSeconds accumulates idle time from
// completed pauses, and lastPausedAt marks a currently-open pause (NULL while running).
// Both are ADD COLUMN (no DROP), so this is safe on SQLite < 3.35 (minSdk 26). An in-flight
// active session migrates as a never-paused running session.
internal object Migration36To37 : Migration(
    startVersion = 36,
    endVersion = 37,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE reading_sessions ADD COLUMN pausedSeconds INTEGER NOT NULL DEFAULT 0")

        connection.execSQL("ALTER TABLE reading_sessions ADD COLUMN lastPausedAt TEXT DEFAULT NULL")
    }
}

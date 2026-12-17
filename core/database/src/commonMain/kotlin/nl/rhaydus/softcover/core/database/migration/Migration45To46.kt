package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// Lists gain a user-chosen privacy (public/private) rather than the create-list write always
// assuming PUBLIC, and a queued CREATE_LIST write carries that choice so an offline create
// doesn't silently replay as PUBLIC once connectivity returns.
//
// Both columns land in one migration because they are one feature and no build ever shipped
// between them — splitting them would invent an intermediate version no install can be on.
//
// book_lists.privacySettingId is NOT NULL defaulting to PUBLIC (1): the value every list on
// the server carries today, since the create path never sent anything else.
// pending_list_writes.privacySettingId is nullable — every other pending list write kind
// leaves it unset, and rows queued before this column existed fall back to PUBLIC at replay
// time (see ListWriteReplay).
internal object Migration45To46 : Migration(
    startVersion = 45,
    endVersion = 46,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE book_lists ADD COLUMN privacySettingId INTEGER NOT NULL DEFAULT 1")

        connection.execSQL("ALTER TABLE pending_list_writes ADD COLUMN privacySettingId INTEGER DEFAULT NULL")
    }
}

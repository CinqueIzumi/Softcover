package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration42To43 : Migration(
    startVersion = 42,
    endVersion = 43,
) {
    override fun migrate(connection: SQLiteConnection) {
        // Index the authorId foreign side of both author junction tables so Room resolves the
        // author relationship via the index instead of a full table scan. Names match Room's
        // generated `index_<table>_authorId` so the migrated schema validates against 43.json.
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS index_book_author_cross_ref_authorId " +
                "ON book_author_cross_ref(authorId)",
        )

        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS index_edition_author_cross_ref_authorId " +
                "ON edition_author_cross_ref(authorId)",
        )
    }
}

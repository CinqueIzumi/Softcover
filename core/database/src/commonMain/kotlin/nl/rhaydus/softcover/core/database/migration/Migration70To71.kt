package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration70To71 : Migration(
    startVersion = 70,
    endVersion = 71,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS did_not_finish_reasons (
                    bookId INTEGER NOT NULL,
                    notTheRightTime INTEGER NOT NULL,
                    notMyKindOfWriting INTEGER NOT NULL,
                    tooSlow INTEGER NOT NULL,
                    lostInterest INTEGER NOT NULL,
                    unwantedContent INTEGER NOT NULL,
                    ownWords TEXT,
                    updatedAt INTEGER NOT NULL,
                    PRIMARY KEY(bookId)
                )
            """.trimIndent(),
        )
    }
}

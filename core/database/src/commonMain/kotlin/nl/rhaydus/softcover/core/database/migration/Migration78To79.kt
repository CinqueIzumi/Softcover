package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration78To79 : Migration(
    startVersion = 78,
    endVersion = 79,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `system_vibes` (`listKey` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                "`description` TEXT, PRIMARY KEY(`listKey`))",
        )

        connection.execSQL(
            """
            INSERT INTO system_vibes (listKey, title, description)
            SELECT listKey,
                CASE listKey WHEN 'recommendations' THEN 'Recommendations' ELSE 'Top Picks' END,
                CASE listKey
                    WHEN 'recommendations' THEN 'Books picked for you based on your reading history.'
                    ELSE 'The most popular books we think you''ll love.'
                END
            FROM ranked_list_meta
            WHERE listKey IN ('recommendations', 'top-picks')
            """.trimIndent(),
        )
    }
}

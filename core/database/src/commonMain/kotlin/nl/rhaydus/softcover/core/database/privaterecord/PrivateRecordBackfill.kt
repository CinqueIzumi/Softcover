package nl.rhaydus.softcover.core.database.privaterecord

import androidx.sqlite.SQLITE_DATA_BLOB
import androidx.sqlite.SQLITE_DATA_FLOAT
import androidx.sqlite.SQLITE_DATA_INTEGER
import androidx.sqlite.SQLITE_DATA_NULL
import androidx.sqlite.SQLITE_DATA_TEXT
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteException
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READONLY
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READWRITE
import androidx.sqlite.execSQL
import nl.rhaydus.common.AppLog

/**
 * Copies rows belonging to the nine device-only private tables out of the legacy `books.db` store
 * into a freshly created `PrivateRecordDatabase`, stamping every copied row with
 * [PrivateRecordDatabase.LEGACY_UNCLAIMED_USER_ID][nl.rhaydus.softcover.core.database.PrivateRecordDatabase.LEGACY_UNCLAIMED_USER_ID].
 *
 * Uses a separate read-only [BundledSQLiteDriver] connection instead of `ATTACH DATABASE` because
 * Room opens [RoomDatabase.Callback.onCreate][androidx.room.RoomDatabase.Callback.onCreate] inside
 * an active SQLite transaction where `ATTACH` is forbidden.
 */
internal object PrivateRecordBackfill {
    private data class ColumnSpec(
        val name: String,
        val fallbackLiteral: String? = null,
    )

    private data class TableSpec(
        val name: String,
        val columns: List<ColumnSpec>,
    )

    private val TABLES: List<TableSpec> = listOf(
        TableSpec(
            name = "book_traits",
            columns = listOf(
                ColumnSpec("bookId"),
                ColumnSpec(
                    "pace",
                    "NULL",
                ),
                ColumnSpec(
                    "plotCharacterBalance",
                    "NULL",
                ),
                ColumnSpec(
                    "likeable",
                    "NULL",
                ),
                ColumnSpec(
                    "believable",
                    "NULL",
                ),
                ColumnSpec(
                    "wellDeveloped",
                    "NULL",
                ),
                ColumnSpec(
                    "multiLayered",
                    "NULL",
                ),
                ColumnSpec(
                    "definedByFlaws",
                    "NULL",
                ),
                ColumnSpec(
                    "bipoc",
                    "NULL",
                ),
                ColumnSpec(
                    "lgbtq",
                    "NULL",
                ),
                ColumnSpec(
                    "writingStyle",
                    "NULL",
                ),
                ColumnSpec(
                    "vivid",
                    "0",
                ),
                ColumnSpec(
                    "poetic",
                    "0",
                ),
                ColumnSpec(
                    "unconventional",
                    "0",
                ),
                ColumnSpec(
                    "updatedAt",
                    "0",
                ),
            ),
        ),
        TableSpec(
            name = "book_copies",
            columns = listOf(
                ColumnSpec("bookId"),
                ColumnSpec(
                    "source",
                    "NULL",
                ),
                ColumnSpec(
                    "customSource",
                    "NULL",
                ),
                ColumnSpec(
                    "updatedAt",
                    "0",
                ),
                ColumnSpec(
                    "priceThousandths",
                    "NULL",
                ),
                ColumnSpec(
                    "priceCurrency",
                    "NULL",
                ),
            ),
        ),
        TableSpec(
            name = "did_not_finish_reasons",
            columns = listOf(
                ColumnSpec("bookId"),
                ColumnSpec(
                    "notTheRightTime",
                    "0",
                ),
                ColumnSpec(
                    "notMyKindOfWriting",
                    "0",
                ),
                ColumnSpec(
                    "tooSlow",
                    "0",
                ),
                ColumnSpec(
                    "lostInterest",
                    "0",
                ),
                ColumnSpec(
                    "unwantedContent",
                    "0",
                ),
                ColumnSpec(
                    "ownWords",
                    "NULL",
                ),
                ColumnSpec(
                    "updatedAt",
                    "0",
                ),
            ),
        ),
        TableSpec(
            name = "book_moods",
            columns = listOf(
                ColumnSpec("bookId"),
                ColumnSpec(
                    "word",
                    "''",
                ),
                ColumnSpec(
                    "isOwn",
                    "0",
                ),
                ColumnSpec(
                    "strength",
                    "NULL",
                ),
            ),
        ),
        TableSpec(
            name = "mood_moments",
            columns = listOf(
                ColumnSpec("id"),
                ColumnSpec("bookId"),
                ColumnSpec(
                    "word",
                    "''",
                ),
                ColumnSpec(
                    "isOwn",
                    "0",
                ),
                ColumnSpec(
                    "strength",
                    "NULL",
                ),
                ColumnSpec(
                    "percent",
                    "NULL",
                ),
                ColumnSpec(
                    "page",
                    "NULL",
                ),
                ColumnSpec(
                    "seconds",
                    "NULL",
                ),
                ColumnSpec(
                    "recordedAt",
                    "0",
                ),
            ),
        ),
        TableSpec(
            name = "recommenders",
            columns = listOf(
                ColumnSpec("id"),
                ColumnSpec(
                    "name",
                    "''",
                ),
                ColumnSpec(
                    "nameKey",
                    "''",
                ),
                ColumnSpec(
                    "note",
                    "NULL",
                ),
            ),
        ),
        TableSpec(
            name = "book_recommendations",
            columns = listOf(
                ColumnSpec("bookId"),
                ColumnSpec("recommenderId"),
                ColumnSpec(
                    "note",
                    "NULL",
                ),
            ),
        ),
        TableSpec(
            name = "book_deadlines",
            columns = listOf(
                ColumnSpec("bookId"),
                ColumnSpec(
                    "deadlineDate",
                    "''",
                ),
                ColumnSpec(
                    "setAt",
                    "''",
                ),
                ColumnSpec(
                    "initialPerDay",
                    "0.0",
                ),
                ColumnSpec(
                    "unit",
                    "''",
                ),
            ),
        ),
        TableSpec(
            name = "reading_sessions",
            columns = listOf(
                ColumnSpec("id"),
                ColumnSpec("bookId"),
                ColumnSpec(
                    "startedAt",
                    "''",
                ),
                ColumnSpec(
                    "endedAt",
                    "NULL",
                ),
                ColumnSpec(
                    "startPage",
                    "NULL",
                ),
                ColumnSpec(
                    "endPage",
                    "NULL",
                ),
                ColumnSpec(
                    "startSeconds",
                    "NULL",
                ),
                ColumnSpec(
                    "endSeconds",
                    "NULL",
                ),
                ColumnSpec(
                    "pausedSeconds",
                    "0",
                ),
                ColumnSpec(
                    "lastPausedAt",
                    "NULL",
                ),
            ),
        ),
    )

    fun copyFromLegacyDatabase(
        target: SQLiteConnection,
        legacyDatabasePath: String,
        userId: Int,
    ) {
        val source = openLegacySource(legacyDatabasePath = legacyDatabasePath) ?: return

        try {
            source.execSQL("PRAGMA busy_timeout = 5000")

            TABLES.forEach { table ->
                copyTable(
                    source = source,
                    target = target,
                    table = table,
                    userId = userId,
                )
            }
        } catch (error: SQLiteException) {
            AppLog.e(
                error,
                "Failed to copy legacy private records from $legacyDatabasePath",
            )

            throw error
        } finally {
            source.close()
        }
    }

    private fun openLegacySource(legacyDatabasePath: String): SQLiteConnection? {
        val driver = BundledSQLiteDriver()

        // Open read-write without SQLITE_OPEN_CREATE so an existing WAL can recover without
        // creating an empty file when books.db does not exist yet.
        return try {
            driver.open(
                fileName = legacyDatabasePath,
                flags = SQLITE_OPEN_READWRITE,
            )
        } catch (_: SQLiteException) {
            try {
                driver.open(
                    fileName = legacyDatabasePath,
                    flags = SQLITE_OPEN_READONLY,
                )
            } catch (readOnlyError: SQLiteException) {
                if (readOnlyError.message?.contains("Error code: 14") != true) {
                    AppLog.w(
                        "Skipping legacy backfill for $legacyDatabasePath: ${readOnlyError.message}",
                    )
                }

                null
            }
        }
    }

    private fun copyTable(
        source: SQLiteConnection,
        target: SQLiteConnection,
        table: TableSpec,
        userId: Int,
    ) {
        if (source.hasTable(table.name).not()) return

        val availableColumns = source.columnNames(table.name)

        if (availableColumns.isEmpty()) return

        val selectExpressions = table.columns.map { column ->
            when {
                column.name in availableColumns -> "`${column.name}`"
                column.fallbackLiteral != null -> column.fallbackLiteral
                else -> return
            }
        }

        val selectSql = "SELECT ${selectExpressions.joinToString(", ")} FROM `${table.name}`"
        val insertColumns = listOf("userId") + table.columns.map { it.name }
        val placeholders = List(insertColumns.size) { "?" }.joinToString(", ")
        val columnList = insertColumns.joinToString(", ") { "`$it`" }
        val insertSql = "INSERT OR IGNORE INTO `${table.name}` ($columnList) VALUES ($placeholders)"

        val sourceStatement = source.prepare(selectSql)

        try {
            val targetStatement = target.prepare(insertSql)

            try {
                copyRows(
                    sourceStatement = sourceStatement,
                    targetStatement = targetStatement,
                    columnCount = table.columns.size,
                    userId = userId,
                )
            } finally {
                targetStatement.close()
            }
        } finally {
            sourceStatement.close()
        }
    }

    private fun copyRows(
        sourceStatement: SQLiteStatement,
        targetStatement: SQLiteStatement,
        columnCount: Int,
        userId: Int,
    ) {
        while (sourceStatement.step()) {
            targetStatement.bindInt(
                index = 1,
                value = userId,
            )

            for (columnIndex in 0 until columnCount) {
                bindValue(
                    sourceStatement = sourceStatement,
                    targetStatement = targetStatement,
                    sourceColumnIndex = columnIndex,
                    targetBindIndex = columnIndex + 2,
                )
            }

            targetStatement.step()
            targetStatement.reset()
            targetStatement.clearBindings()
        }
    }

    private fun bindValue(
        sourceStatement: SQLiteStatement,
        targetStatement: SQLiteStatement,
        sourceColumnIndex: Int,
        targetBindIndex: Int,
    ) {
        when (sourceStatement.getColumnType(sourceColumnIndex)) {
            SQLITE_DATA_NULL -> targetStatement.bindNull(index = targetBindIndex)
            SQLITE_DATA_INTEGER -> targetStatement.bindLong(
                index = targetBindIndex,
                value = sourceStatement.getLong(sourceColumnIndex),
            )
            SQLITE_DATA_FLOAT -> targetStatement.bindDouble(
                index = targetBindIndex,
                value = sourceStatement.getDouble(sourceColumnIndex),
            )
            SQLITE_DATA_TEXT -> targetStatement.bindText(
                index = targetBindIndex,
                value = sourceStatement.getText(sourceColumnIndex),
            )
            SQLITE_DATA_BLOB -> targetStatement.bindBlob(
                index = targetBindIndex,
                value = sourceStatement.getBlob(sourceColumnIndex),
            )
            else -> targetStatement.bindNull(index = targetBindIndex)
        }
    }

    private fun SQLiteConnection.hasTable(tableName: String): Boolean {
        val statement = prepare("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?")

        return try {
            statement.bindText(
                index = 1,
                value = tableName,
            )

            statement.step()
        } finally {
            statement.close()
        }
    }

    private fun SQLiteConnection.columnNames(tableName: String): Set<String> {
        val statement = prepare("PRAGMA table_info(`$tableName`)")

        return try {
            val names = mutableSetOf<String>()

            while (statement.step()) {
                names.add(statement.getText(1))
            }

            names
        } finally {
            statement.close()
        }
    }
}

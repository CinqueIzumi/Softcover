package nl.rhaydus.softcover.core.database.migration

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteException
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class Migration73To74Test {
    private lateinit var connection: SQLiteConnection

    private val migration = SoftcoverDatabase.ALL_MIGRATIONS
        .single { it.startVersion == 73 && it.endVersion == 74 }

    private val schema73 = ExportedSchema.load(version = 73)

    private val exported = ExportedSchema.load(version = 74)

    @BeforeEach
    fun setUp() {
        connection = BundledSQLiteDriver().open(":memory:")
        schema73.createIn(connection)
        schema73.seedOneRowPerTable(connection)
    }

    @AfterEach
    fun tearDown() {
        connection.close()
    }

    @Nested
    inner class ExistingData {
        @Test
        fun `every v73 table keeps identical rows`() {
            // ----- Arrange -----
            val rowsBefore = schema73.tables.associate { table ->
                table.name to connection.snapshot(
                    table.name,
                    table.columns.map { it.name },
                )
            }

            // ----- Act -----
            migration.migrate(connection)

            // ----- Assert -----
            schema73.tables.forEach { table ->
                connection.snapshot(
                    table.name,
                    table.columns.map { it.name },
                ) shouldBe rowsBefore.getValue(table.name)
            }
        }

        @Test
        fun `a pending progress update survives without a remote id`() {
            // ----- Arrange -----
            val db = connection

            db.execSQL(
                "INSERT INTO progress_history (bookId, actionAtEpochMillis, pages, seconds, pending, pagesRead) " +
                    "VALUES (9, 1000, 40, NULL, 1, 12)",
            )

            // ----- Act -----
            migration.migrate(db)

            // ----- Assert -----
            db.snapshot(
                "progress_history",
                listOf("bookId", "pages", "pending", "pagesRead", "remoteId"),
            ).last() shouldBe listOf("9", "40", "1", "12", null)
        }
    }

    @Nested
    inner class RemoteIdColumn {
        @Test
        fun `rows without a remote id do not collide`() {
            // ----- Arrange -----
            val db = connection

            migration.migrate(db)

            // ----- Act -----
            db.execSQL(
                "INSERT INTO progress_history (bookId, actionAtEpochMillis, pending) VALUES (1, 1, 1)",
            )

            db.execSQL(
                "INSERT INTO progress_history (bookId, actionAtEpochMillis, pending) VALUES (1, 2, 1)",
            )

            // ----- Assert -----
            db.countRows("progress_history") shouldBe 3
        }

        @Test
        fun `a second row with the same remote id is rejected`() {
            // ----- Arrange -----
            val db = connection

            migration.migrate(db)

            db.execSQL(
                "INSERT INTO progress_history (bookId, actionAtEpochMillis, pending, remoteId) VALUES (1, 1, 0, 5)",
            )

            // ----- Act & Assert -----
            shouldThrow<SQLiteException> {
                db.execSQL(
                    "INSERT INTO progress_history (bookId, actionAtEpochMillis, pending, remoteId) " +
                        "VALUES (2, 2, 0, 5)",
                )
            }
        }
    }

    @Nested
    inner class ResultingSchema {
        @Test
        fun `resulting tables, columns, indices and views equal the v74 schema`() {
            // ----- Arrange -----
            val db = connection

            // ----- Act -----
            migration.migrate(db)

            // ----- Assert -----
            db.userTables() shouldBe exported.tableNames
            db.indexNames() shouldBe exported.indexNames
            db.viewNames() shouldBe exported.viewNames

            exported.tables.forEach {
                db.columnNames(it.name).toSet() shouldBe it.columns.map { column -> column.name }.toSet()
            }
        }
    }
}

package nl.rhaydus.softcover.core.database.migration

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class Migration75To76Test {
    private lateinit var connection: SQLiteConnection

    private val migration = SoftcoverDatabase.ALL_MIGRATIONS
        .single { it.startVersion == 75 && it.endVersion == 76 }

    private val schema75 = ExportedSchema.load(version = 75)

    private val exported = ExportedSchema.load(version = 76)

    @BeforeEach
    fun setUp() {
        connection = BundledSQLiteDriver().open(":memory:")
        schema75.createIn(connection)
        schema75.seedOneRowPerTable(connection)
    }

    @AfterEach
    fun tearDown() {
        connection.close()
    }

    @Nested
    inner class ExistingData {
        @Test
        fun `every v75 table keeps its rows`() {
            // ----- Arrange -----
            val unchangedTables = schema75.tables.filterNot { it.name == "user_books" }

            val rowsBefore = unchangedTables.associate { table ->
                table.name to connection.snapshot(
                    table.name,
                    table.columns.map { it.name },
                )
            }

            // ----- Act -----
            migration.migrate(connection)

            // ----- Assert -----
            unchangedTables.forEach { table ->
                connection.snapshot(
                    table.name,
                    table.columns.map { it.name },
                ) shouldBe rowsBefore.getValue(table.name)
            }

            connection.countRows("user_books") shouldBe 1
        }

        @Test
        fun `a book in a series gets its series as a membership and is fetched again`() {
            // ----- Arrange -----
            val db = connection

            // ----- Act -----
            migration.migrate(db)

            // ----- Assert -----
            db.snapshot(
                "book_series_membership",
                listOf("bookId", "seriesId", "positions"),
            ) shouldBe listOf(listOf("1", "1", "x"))

            db.snapshot(
                "user_books",
                listOf("fullyFetched"),
            ) shouldBe listOf(listOf("0"))
        }

        @Test
        fun `a book without a series gets no membership and stays fully fetched`() {
            // ----- Arrange -----
            val db = connection

            db.execSQL("UPDATE books SET seriesId = NULL")

            // ----- Act -----
            migration.migrate(db)

            // ----- Assert -----
            db.countRows("book_series_membership") shouldBe 0

            db.snapshot(
                "user_books",
                listOf("fullyFetched"),
            ) shouldBe listOf(listOf("1"))
        }
    }

    @Nested
    inner class ResultingSchema {
        @Test
        fun `resulting tables, columns, indices and views equal the v76 schema`() {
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

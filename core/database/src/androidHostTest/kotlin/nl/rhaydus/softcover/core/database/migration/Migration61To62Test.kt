package nl.rhaydus.softcover.core.database.migration

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class Migration61To62Test {
    private lateinit var connection: SQLiteConnection

    private val migration = SoftcoverMigrations.ALL
        .single { it.startVersion == 61 && it.endVersion == 62 }

    private val schema61 = ExportedSchema.load(version = 61)

    private val exported = ExportedSchema.load(version = 62)

    @BeforeEach
    fun setUp() {
        connection = BundledSQLiteDriver().open(":memory:")
        schema61.createIn(connection)
        schema61.seedOneRowPerTable(connection)
    }

    @AfterEach
    fun tearDown() {
        connection.close()
    }

    @Nested
    inner class Migrate {
        @Test
        fun `every v61 table keeps identical rows`() {
            // ----- Arrange -----
            val rowsBefore = schema61.tables.associate { table ->
                table.name to connection.snapshot(
                    table.name,
                    table.columns.map { it.name },
                )
            }

            // ----- Act -----
            migration.migrate(connection)

            // ----- Assert -----
            schema61.tables.forEach { table ->
                val after = connection.snapshot(
                    table.name,
                    table.columns.map { it.name },
                )

                after shouldBe rowsBefore.getValue(table.name)
            }
        }

        @Test
        fun `resulting tables, columns, indices and views equal the v62 schema`() {
            // ----- Arrange -----
            val db = connection

            // ----- Act -----
            migration.migrate(db)

            // ----- Assert -----
            db.userTables() shouldBe exported.tableNames
            db.indexNames() shouldBe exported.indexNames
            db.viewNames() shouldBe exported.viewNames

            exported.tables.forEach { table ->
                val actual = db.columnNames(table.name)
                actual shouldBe table.columns.map { column -> column.name }
            }
        }
    }
}

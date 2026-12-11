package nl.rhaydus.softcover.core.database.migration

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class Migration78To79Test {
    private lateinit var connection: SQLiteConnection

    private val migration = SoftcoverDatabase.ALL_MIGRATIONS
        .single { it.startVersion == 78 && it.endVersion == 79 }

    private val schema78 = ExportedSchema.load(version = 78)

    private val exported = ExportedSchema.load(version = 79)

    @BeforeEach
    fun setUp() {
        connection = BundledSQLiteDriver().open(":memory:")
        schema78.createIn(connection)
        schema78.seedOneRowPerTable(connection)
    }

    @AfterEach
    fun tearDown() {
        connection.close()
    }

    @Nested
    inner class ExistingData {
        @Test
        fun `every v78 table keeps identical rows`() {
            // ----- Arrange -----
            val rowsBefore = schema78.tables.associate { table ->
                table.name to connection.snapshot(
                    table.name,
                    table.columns.map { it.name },
                )
            }

            // ----- Act -----
            migration.migrate(connection)

            // ----- Assert -----
            schema78.tables.forEach { table ->
                connection.snapshot(
                    table.name,
                    table.columns.map { it.name },
                ) shouldBe rowsBefore.getValue(table.name)
            }
        }

        @Test
        fun `cached system vibes arrive with their title and description and other ranked lists get none`() {
            // ----- Arrange -----
            connection.execSQL(
                "INSERT INTO ranked_list_meta (listKey, fetchedAtEpochMillis, awaitingGeneration) " +
                    "VALUES ('recommendations', 1, 0), ('top-picks', 2, 1)",
            )

            // ----- Act -----
            migration.migrate(connection)

            // ----- Assert -----
            connection.snapshot(
                "system_vibes",
                listOf(
                    "listKey",
                    "title",
                    "description",
                ),
            ) shouldContainExactlyInAnyOrder listOf(
                listOf(
                    "recommendations",
                    "Recommendations",
                    "Books picked for you based on your reading history.",
                ),
                listOf(
                    "top-picks",
                    "Top Picks",
                    "The most popular books we think you'll love.",
                ),
            )
        }
    }

    @Nested
    inner class ResultingSchema {
        @Test
        fun `resulting tables, columns, indices and views equal the v79 schema`() {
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

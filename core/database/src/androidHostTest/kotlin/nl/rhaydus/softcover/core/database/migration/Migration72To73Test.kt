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

class Migration72To73Test {
    private lateinit var connection: SQLiteConnection

    private val migration = SoftcoverDatabase.ALL_MIGRATIONS
        .single { it.startVersion == 72 && it.endVersion == 73 }

    private val schema72 = ExportedSchema.load(version = 72)

    private val exported = ExportedSchema.load(version = 73)

    @BeforeEach
    fun setUp() {
        connection = BundledSQLiteDriver().open(":memory:")
        schema72.createIn(connection)
        schema72.seedOneRowPerTable(connection)
    }

    @AfterEach
    fun tearDown() {
        connection.close()
    }

    @Nested
    inner class ExistingData {
        @Test
        fun `every v72 table keeps identical rows`() {
            // ----- Arrange -----
            val rowsBefore = schema72.tables.associate { table ->
                table.name to connection.snapshot(
                    table.name,
                    table.columns.map { it.name },
                )
            }

            // ----- Act -----
            migration.migrate(connection)

            // ----- Assert -----
            schema72.tables.forEach { table ->
                connection.snapshot(
                    table.name,
                    table.columns.map { it.name },
                ) shouldBe rowsBefore.getValue(table.name)
            }
        }
    }

    @Nested
    inner class RecommendationTables {
        @Test
        fun `a recommender and its book link written after the migration read back`() {
            // ----- Arrange -----
            val db = connection

            migration.migrate(db)

            // ----- Act -----
            db.execSQL("INSERT INTO recommenders (name, nameKey, note) VALUES ('Sam', 'sam', 'loves it')")
            db.execSQL("INSERT INTO book_recommendations (bookId, recommenderId, note) VALUES (7, 1, NULL)")

            // ----- Assert -----
            db.snapshot(
                "recommenders",
                listOf("id", "name", "nameKey", "note"),
            ) shouldBe
                listOf(listOf("1", "Sam", "sam", "loves it"))

            db.snapshot(
                "book_recommendations",
                listOf("bookId", "recommenderId", "note"),
            ) shouldBe
                listOf(listOf("7", "1", null))
        }

        @Test
        fun `deleting a recommender removes their links on a migrated database`() {
            // ----- Arrange -----
            val db = connection

            migration.migrate(db)
            db.execSQL("PRAGMA foreign_keys = ON")
            db.execSQL("INSERT INTO recommenders (name, nameKey, note) VALUES ('Sam', 'sam', NULL)")
            db.execSQL("INSERT INTO recommenders (name, nameKey, note) VALUES ('Alex', 'alex', NULL)")
            db.execSQL("INSERT INTO book_recommendations (bookId, recommenderId, note) VALUES (7, 1, NULL)")
            db.execSQL("INSERT INTO book_recommendations (bookId, recommenderId, note) VALUES (7, 2, NULL)")

            // ----- Act -----
            db.execSQL("DELETE FROM recommenders WHERE id = 1")

            // ----- Assert -----
            db.snapshot(
                "book_recommendations",
                listOf("bookId", "recommenderId"),
            ) shouldBe
                listOf(listOf("7", "2"))
        }

        @Test
        fun `a second recommender with the same nameKey is rejected`() {
            // ----- Arrange -----
            val db = connection

            migration.migrate(db)
            db.execSQL("INSERT INTO recommenders (name, nameKey, note) VALUES ('Sam', 'sam', NULL)")

            // ----- Act & Assert -----
            shouldThrow<SQLiteException> {
                db.execSQL("INSERT INTO recommenders (name, nameKey, note) VALUES ('SAM', 'sam', NULL)")
            }

            db.countRows("recommenders") shouldBe 1
        }
    }

    @Nested
    inner class ResultingSchema {
        @Test
        fun `resulting tables, columns, indices and views equal the v73 schema`() {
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

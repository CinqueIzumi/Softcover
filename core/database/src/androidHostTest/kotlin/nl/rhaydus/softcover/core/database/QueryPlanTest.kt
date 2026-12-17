package nl.rhaydus.softcover.core.database

import android.content.Context
import androidx.room.Room
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.mockk.mockk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class QueryPlanTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: SoftcoverDatabase

    @BeforeEach
    fun setUp() {
        val context: Context = mockk(relaxed = true)

        database = SoftcoverDatabase.build(
            builder = Room.inMemoryDatabaseBuilder(context = context),
            queryContext = testDispatcher,
        )
    }

    @AfterEach
    fun tearDown() {
        database.close()
    }

    @Nested
    inner class FullScans {
        @Test
        fun `a lookup on an indexed column scans nothing`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val sql = "SELECT id FROM user_books WHERE statusCode = :statusCode"

            // ----- Act -----
            val scans = database.queryPlan(sql = sql).fullScans()

            // ----- Assert -----
            scans.shouldBeEmpty()
        }

        @Test
        fun `a lookup on an unindexed column reports the table scan`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val sql = "SELECT id FROM user_books WHERE dateAdded = :dateAdded"

            // ----- Act -----
            val scans = database.queryPlan(sql = sql).fullScans()

            // ----- Assert -----
            scans.shouldContainExactly("SCAN user_books")
        }
    }

    @Nested
    inner class ObserveLibraryBookIdsAmongChunk {
        @Test
        fun `searches the book id index of both tables`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val sql = """
                SELECT bookId FROM user_books WHERE bookId IN (?, ?)
                UNION
                SELECT bookId FROM list_books WHERE bookId IN (?, ?)
            """

            // ----- Act -----
            val plan = database.queryPlan(sql = sql)

            // ----- Assert -----
            plan.filter { "user_books" in it || "list_books" in it }.shouldContainExactly(
                "SEARCH user_books USING COVERING INDEX index_user_books_bookId (bookId=?)",
                "SEARCH list_books USING COVERING INDEX index_list_books_bookId (bookId=?)",
            )
        }
    }
}

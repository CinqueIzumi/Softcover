package nl.rhaydus.softcover.core.lists.data.datasource

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.dao.BookDao
import nl.rhaydus.softcover.core.database.model.ListBookPositionRow
import nl.rhaydus.softcover.core.database.model.ListSignatureRow
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ListsLocalDataSourceImplTest {
    private lateinit var dao: BookDao
    private lateinit var dataSource: ListsLocalDataSourceImpl

    @BeforeEach
    fun setUp() {
        dao = mockk(relaxed = true)
        dataSource = ListsLocalDataSourceImpl(dao = dao)
    }

    @Nested
    inner class GetCachedListSignatures {
        @Test
        fun `maps rows to id-to-signature map`() = runTest {
            // ----- Arrange -----
            val rows = listOf(
                ListSignatureRow(
                    id = 1,
                    signature = "sig-a",
                ),
                ListSignatureRow(
                    id = 2,
                    signature = "sig-b",
                ),
            )

            coEvery {
                dao.getCachedListSignatures()
            } returns rows

            // ----- Act -----
            val result = dataSource.getCachedListSignatures()

            // ----- Assert -----
            result shouldBe mapOf(1 to "sig-a", 2 to "sig-b")
        }

        @Test
        fun `includes entries with null signature`() = runTest {
            // ----- Arrange -----
            val rows = listOf(
                ListSignatureRow(
                    id = 3,
                    signature = null,
                ),
            )

            coEvery {
                dao.getCachedListSignatures()
            } returns rows

            // ----- Act -----
            val result = dataSource.getCachedListSignatures()

            // ----- Assert -----
            result shouldBe mapOf(3 to null)
        }
    }

    @Nested
    inner class ListBookPositions {
        @Test
        fun `getAffectedListBookPositions asks for the ids and the consecutive position window and maps rows by id`() = runTest {
            // ----- Arrange -----
            coEvery {
                dao.getListBookPositions(
                    listId = 5,
                    listBookIds = listOf(10, 20, 30),
                    positions = listOf(2, 3, 4),
                )
            } returns listOf(
                ListBookPositionRow(
                    listBookId = 10,
                    position = 4,
                ),
                ListBookPositionRow(
                    listBookId = 99,
                    position = null,
                ),
            )

            // ----- Act -----
            val result = dataSource.getAffectedListBookPositions(
                listId = 5,
                startPosition = 2,
                orderedListBookIds = listOf(10, 20, 30),
            )

            // ----- Assert -----
            result shouldBe mapOf(
                10 to 4,
                99 to null,
            )
        }

        @Test
        fun `restoreListBookPositions hands every entry to the dao, keeping null positions`() = runTest {
            // ----- Arrange -----
            // dao is relaxed.

            // ----- Act -----
            dataSource.restoreListBookPositions(
                positions = mapOf(
                    10 to 4,
                    20 to null,
                ),
            )

            // ----- Assert -----
            coVerify(exactly = 1) {
                dao.restoreListBookPositions(
                    rows = listOf(
                        ListBookPositionRow(
                            listBookId = 10,
                            position = 4,
                        ),
                        ListBookPositionRow(
                            listBookId = 20,
                            position = null,
                        ),
                    ),
                )
            }
        }
    }
}

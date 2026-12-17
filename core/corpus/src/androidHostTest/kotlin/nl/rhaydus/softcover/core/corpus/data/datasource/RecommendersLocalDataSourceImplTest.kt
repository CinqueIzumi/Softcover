package nl.rhaydus.softcover.core.corpus.data.datasource

import app.cash.turbine.test
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.dao.BookDao
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateRecommendersDao
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookRecommendationEntity
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommendersLocalDataSourceImplTest {
    private lateinit var dao: PrivateRecommendersDao
    private lateinit var bookDao: BookDao
    private lateinit var dataSource: RecommendersLocalDataSourceImpl

    @BeforeEach
    fun setUp() {
        dao = mockk()
        bookDao = mockk()

        dataSource = RecommendersLocalDataSourceImpl(
            dao = dao,
            bookDao = bookDao,
        )
    }

    @Nested
    inner class ObserveLibraryRecommendationCounts {
        @Test
        fun `counts only recommendations for books currently in the library`() = runTest {
            // ----- Arrange -----
            val recommendations = MutableStateFlow(
                listOf(
                    PrivateBookRecommendationEntity(
                        userId = 1,
                        bookId = 1,
                        recommenderId = 10L,
                        note = null,
                    ),
                    PrivateBookRecommendationEntity(
                        userId = 1,
                        bookId = 2,
                        recommenderId = 10L,
                        note = null,
                    ),
                    PrivateBookRecommendationEntity(
                        userId = 1,
                        bookId = 3,
                        recommenderId = 10L,
                        note = null,
                    ),
                    PrivateBookRecommendationEntity(
                        userId = 1,
                        bookId = 3,
                        recommenderId = 20L,
                        note = null,
                    ),
                ),
            )

            every {
                dao.observeAllBookRecommendations(userId = 1)
            } returns recommendations

            every {
                bookDao.observeLibraryBookIdsAmong(bookIds = listOf(1, 2, 3))
            } returns MutableStateFlow(listOf(1, 2))

            // ----- Act & Assert -----
            dataSource.observeLibraryRecommendationCounts(userId = 1).test {
                awaitItem() shouldBe mapOf(10L to 2)
                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `returns emptyMap and skips bookDao when user has no recommendations`() = runTest {
            // ----- Arrange -----
            every {
                dao.observeAllBookRecommendations(userId = 1)
            } returns MutableStateFlow(emptyList())

            // ----- Act & Assert -----
            dataSource.observeLibraryRecommendationCounts(userId = 1).test {
                awaitItem() shouldBe emptyMap()
                cancelAndIgnoreRemainingEvents()
            }

            verify(exactly = 0) {
                bookDao.observeLibraryBookIdsAmong(bookIds = any())
            }
        }

        @Test
        fun `reacts when library membership or recommendations change`() = runTest {
            // ----- Arrange -----
            val recommendations = MutableStateFlow(
                listOf(
                    PrivateBookRecommendationEntity(
                        userId = 1,
                        bookId = 1,
                        recommenderId = 10L,
                        note = null,
                    ),
                ),
            )

            val libraryIdsForOne = MutableStateFlow(listOf(1))
            val libraryIdsForOneAndTwo = MutableStateFlow(listOf(1, 2))

            every {
                dao.observeAllBookRecommendations(userId = 1)
            } returns recommendations

            every {
                bookDao.observeLibraryBookIdsAmong(bookIds = listOf(1))
            } returns libraryIdsForOne

            every {
                bookDao.observeLibraryBookIdsAmong(bookIds = listOf(1, 2))
            } returns libraryIdsForOneAndTwo

            // ----- Act & Assert -----
            dataSource.observeLibraryRecommendationCounts(userId = 1).test {
                awaitItem() shouldBe mapOf(10L to 1)

                libraryIdsForOne.value = emptyList()
                awaitItem() shouldBe emptyMap()

                recommendations.value = listOf(
                    PrivateBookRecommendationEntity(
                        userId = 1,
                        bookId = 1,
                        recommenderId = 10L,
                        note = null,
                    ),
                    PrivateBookRecommendationEntity(
                        userId = 1,
                        bookId = 2,
                        recommenderId = 20L,
                        note = null,
                    ),
                )

                awaitItem() shouldBe mapOf(
                    10L to 1,
                    20L to 1,
                )

                cancelAndIgnoreRemainingEvents()
            }
        }
    }
}

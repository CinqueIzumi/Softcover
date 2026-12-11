package nl.rhaydus.softcover.core.book.domain.usecase

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.BookShelf
import nl.rhaydus.softcover.core.domain.model.LibrarySortMode
import nl.rhaydus.softcover.core.domain.model.LibrarySortSettings
import nl.rhaydus.softcover.core.domain.model.ShelfQuery
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ReorderShelfBooksUseCaseTest {
    private lateinit var booksRepository: BooksRepository
    private lateinit var useCase: ReorderShelfBooksUseCase

    private val query = ShelfQuery(sort = LibrarySortSettings.defaultFor(mode = LibrarySortMode.MANUAL))

    @BeforeEach
    fun setUp() {
        booksRepository = mockk(relaxed = true)
        useCase = ReorderShelfBooksUseCase(booksRepository = booksRepository)
    }

    @Nested
    inner class Invoke {
        @Test
        fun `delegates the range to the repository`() = runTest {
            // ----- Arrange -----
            val shelf = BookShelf.Status(status = UserBookStatus.READ)
            val bookIds = listOf(3, 1, 2)

            // ----- Act -----
            useCase(
                shelf = shelf,
                query = query,
                startPosition = 2,
                orderedBookIds = bookIds,
            )

            // ----- Assert -----
            coVerify {
                booksRepository.applyShelfManualOrderRange(
                    shelf = shelf,
                    query = query,
                    startPosition = 2,
                    orderedBookIds = bookIds,
                )
            }
        }

        @Test
        fun `returns success when repository succeeds`() = runTest {
            // ----- Arrange -----
            val shelf = BookShelf.Status(status = UserBookStatus.WANT_TO_READ)
            val bookIds = listOf(10, 20)

            // ----- Act -----
            val result = useCase(
                shelf = shelf,
                query = query,
                startPosition = 2,
                orderedBookIds = bookIds,
            )

            // ----- Assert -----
            result.isSuccess shouldBe true
        }

        @Test
        fun `returns failure and does not throw when repository throws`() = runTest {
            // ----- Arrange -----
            val shelf = BookShelf.Status(status = UserBookStatus.CURRENTLY_READING)
            val bookIds = listOf(5, 7)
            val expectedError = RuntimeException("db write failed")

            coEvery {
                booksRepository.applyShelfManualOrderRange(
                    shelf = shelf,
                    query = query,
                    startPosition = 2,
                    orderedBookIds = bookIds,
                )
            } throws expectedError

            // ----- Act -----
            val result = useCase(
                shelf = shelf,
                query = query,
                startPosition = 2,
                orderedBookIds = bookIds,
            )

            // ----- Assert -----
            result.isFailure shouldBe true
            result.exceptionOrNull() shouldBe expectedError
        }
    }
}

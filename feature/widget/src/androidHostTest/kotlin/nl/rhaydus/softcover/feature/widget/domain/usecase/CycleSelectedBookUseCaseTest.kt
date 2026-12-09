package nl.rhaydus.softcover.feature.widget.domain.usecase

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.ShelfSpot
import nl.rhaydus.softcover.feature.widget.domain.repository.CurrentlyReadingRepository
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class CycleSelectedBookUseCaseTest {
    private val appWidgetId = 4
    private val currentlyReadingRepository = mockk<CurrentlyReadingRepository>()
    private val booksRepository = mockk<BooksRepository>()
    private val useCase = CycleSelectedBookUseCase(
        currentlyReadingRepository = currentlyReadingRepository,
        booksRepository = booksRepository,
    )
    private var written: Int? = -1

    private fun stubStored(storedBookId: Int?) {
        coEvery {
            currentlyReadingRepository.updateSelectedBookId(
                appWidgetId = appWidgetId,
                transform = any(),
            )
        } coAnswers {
            written = secondArg<suspend (Int?) -> Int?>().invoke(storedBookId)
        }
    }

    private fun stubSpot(
        storedBookId: Int?,
        spot: ShelfSpot?,
    ) {
        every {
            booksRepository.observeCurrentlyReadingSpot(preferredBookId = storedBookId)
        } returns flowOf(spot)
    }

    private fun spotAt(
        position: Int,
        count: Int,
    ) = ShelfSpot(
        book = mockk<Book>(),
        position = position,
        count = count,
    )

    private fun stubBookAt(
        position: Int,
        bookId: Int,
    ) {
        coEvery {
            booksRepository.getCurrentlyReadingBookIdAt(position = position)
        } returns bookId
    }

    @Nested
    inner class Invoke {
        @Test
        fun `steps forward from the shown book's position`() = runTest {
            // ----- Arrange -----
            stubStored(storedBookId = 7)

            stubSpot(
                storedBookId = 7,
                spot = spotAt(
                    position = 1,
                    count = 3,
                ),
            )

            stubBookAt(
                position = 2,
                bookId = 9,
            )

            // ----- Act -----
            val result = useCase(
                appWidgetId = appWidgetId,
                step = 1,
            )

            // ----- Assert -----
            result.isSuccess shouldBe true
            written shouldBe 9
        }

        @Test
        fun `stepping forward from the last book wraps to the first`() = runTest {
            // ----- Arrange -----
            stubStored(storedBookId = 7)

            stubSpot(
                storedBookId = 7,
                spot = spotAt(
                    position = 2,
                    count = 3,
                ),
            )

            stubBookAt(
                position = 0,
                bookId = 5,
            )

            // ----- Act -----
            useCase(
                appWidgetId = appWidgetId,
                step = 1,
            )

            // ----- Assert -----
            written shouldBe 5
        }

        @Test
        fun `stepping back from the first book wraps to the last`() = runTest {
            // ----- Arrange -----
            stubStored(storedBookId = null)

            stubSpot(
                storedBookId = null,
                spot = spotAt(
                    position = 0,
                    count = 3,
                ),
            )

            stubBookAt(
                position = 2,
                bookId = 8,
            )

            // ----- Act -----
            useCase(
                appWidgetId = appWidgetId,
                step = -1,
            )

            // ----- Assert -----
            written shouldBe 8
        }

        @Test
        fun `an empty shelf clears the selection without looking up a position`() = runTest {
            // ----- Arrange -----
            stubStored(storedBookId = 7)

            stubSpot(
                storedBookId = 7,
                spot = null,
            )

            // ----- Act -----
            useCase(
                appWidgetId = appWidgetId,
                step = 1,
            )

            // ----- Assert -----
            written.shouldBeNull()

            coVerify(exactly = 0) {
                booksRepository.getCurrentlyReadingBookIdAt(position = any())
            }
        }
    }
}

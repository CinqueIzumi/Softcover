package nl.rhaydus.softcover.core.book.domain.usecase

import app.cash.turbine.test
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.Book
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class GetWantToReadUserBooksUseCaseTest {
    private lateinit var booksRepository: BooksRepository
    private lateinit var useCase: GetWantToReadUserBooksUseCase

    @BeforeEach
    fun setUp() {
        booksRepository = mockk()
        useCase = GetWantToReadUserBooksUseCase(booksRepository = booksRepository)
    }

    private fun stubBook(): Book = mockk()

    @Nested
    inner class Invoke {
        @Test
        fun `delegates to the repository with the limit`() = runTest {
            // ----- Arrange -----
            val book = stubBook()

            every {
                booksRepository.observeNewestWantToReadBooks(limit = 3)
            } returns flowOf(listOf(book))

            // ----- Act & Assert -----
            useCase(limit = 3).test {
                awaitItem() shouldBe listOf(book)
                awaitComplete()
            }
        }
    }
}

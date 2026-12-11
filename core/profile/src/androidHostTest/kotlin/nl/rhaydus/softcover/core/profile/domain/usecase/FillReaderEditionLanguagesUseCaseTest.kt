package nl.rhaydus.softcover.core.profile.domain.usecase

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.book.domain.usecase.FillEditionLanguagesUseCase
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class FillReaderEditionLanguagesUseCaseTest {
    private lateinit var booksRepository: BooksRepository
    private lateinit var fillEditionLanguagesUseCase: FillEditionLanguagesUseCase
    private lateinit var useCase: FillReaderEditionLanguagesUseCase

    @BeforeEach
    fun setUp() {
        booksRepository = mockk()
        fillEditionLanguagesUseCase = mockk()

        coEvery {
            fillEditionLanguagesUseCase(editionIds = any())
        } returns Result.success(Unit)

        useCase = FillReaderEditionLanguagesUseCase(
            booksRepository = booksRepository,
            fillEditionLanguagesUseCase = fillEditionLanguagesUseCase,
        )
    }

    @Nested
    inner class Invoke {
        @Test
        fun `fills the unfetched reader editions of the started books`() = runTest {
            // ----- Arrange -----
            coEvery {
                booksRepository.getUnfetchedReaderEditionIds(statuses = STARTED_STATUSES)
            } returns setOf(1, 2)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isSuccess shouldBe true
            coVerify(exactly = 1) { fillEditionLanguagesUseCase(editionIds = setOf(1, 2)) }
        }

        @Test
        fun `does not fill when no edition is left to fetch`() = runTest {
            // ----- Arrange -----
            coEvery {
                booksRepository.getUnfetchedReaderEditionIds(statuses = any())
            } returns emptySet()

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isSuccess shouldBe true
            coVerify(exactly = 0) { fillEditionLanguagesUseCase(editionIds = any()) }
        }

        @Test
        fun `returns the failure when the ids cannot be read`() = runTest {
            // ----- Arrange -----
            val exception = RuntimeException("read failed")

            coEvery {
                booksRepository.getUnfetchedReaderEditionIds(statuses = any())
            } throws exception

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.exceptionOrNull() shouldBe exception
            coVerify(exactly = 0) { fillEditionLanguagesUseCase(editionIds = any()) }
        }
    }
}

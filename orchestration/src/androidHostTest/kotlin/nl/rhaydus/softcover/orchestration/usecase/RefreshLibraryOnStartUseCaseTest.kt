package nl.rhaydus.softcover.orchestration.usecase

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.book.domain.usecase.FillUnfetchedUserBooksUseCase
import nl.rhaydus.softcover.core.domain.account.RefreshLibraryUseCase
import nl.rhaydus.softcover.core.domain.model.RefreshScope
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RefreshLibraryOnStartUseCaseTest {
    private lateinit var refreshLibraryUseCase: RefreshLibraryUseCase
    private lateinit var fillUnfetchedUserBooksUseCase: FillUnfetchedUserBooksUseCase
    private lateinit var useCase: RefreshLibraryOnStartUseCase

    private val activeScope = RefreshScope.ByStatuses(
        statuses = setOf(UserBookStatus.CURRENTLY_READING, UserBookStatus.PAUSED),
    )

    @BeforeEach
    fun setUp() {
        refreshLibraryUseCase = mockk()
        fillUnfetchedUserBooksUseCase = mockk()

        coEvery {
            fillUnfetchedUserBooksUseCase()
        } returns Result.success(Unit)

        useCase = RefreshLibraryOnStartUseCase(
            refreshLibraryUseCase = refreshLibraryUseCase,
            fillUnfetchedUserBooksUseCase = fillUnfetchedUserBooksUseCase,
        )
    }

    @Nested
    inner class Invoke {
        @Test
        fun `refreshes only currently reading and paused`() = runTest {
            // ----- Arrange -----
            coEvery {
                refreshLibraryUseCase(scope = any())
            } returns Result.success(Unit)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isSuccess shouldBe true
            coVerify(exactly = 1) { refreshLibraryUseCase(scope = activeScope) }
        }

        @Test
        fun `returns the failure when the refresh fails`() = runTest {
            // ----- Arrange -----
            val expectedError = RuntimeException("refresh error")

            coEvery {
                refreshLibraryUseCase(scope = any())
            } returns Result.failure(expectedError)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isFailure shouldBe true
            result.exceptionOrNull() shouldBe expectedError
        }

        @Test
        fun `still fills the unfetched books when the refresh fails`() = runTest {
            // ----- Arrange -----
            coEvery {
                refreshLibraryUseCase(scope = any())
            } returns Result.failure(RuntimeException("refresh error"))

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify(exactly = 1) { fillUnfetchedUserBooksUseCase() }
        }

        @Test
        fun `fills the unfetched books`() = runTest {
            // ----- Arrange -----
            coEvery {
                refreshLibraryUseCase(scope = any())
            } returns Result.success(Unit)

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify(exactly = 1) { fillUnfetchedUserBooksUseCase() }
        }

        @Test
        fun `returns the failure when the fill fails`() = runTest {
            // ----- Arrange -----
            val expectedError = RuntimeException("fill error")

            coEvery {
                refreshLibraryUseCase(scope = any())
            } returns Result.success(Unit)

            coEvery {
                fillUnfetchedUserBooksUseCase()
            } returns Result.failure(expectedError)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.exceptionOrNull() shouldBe expectedError
        }
    }
}

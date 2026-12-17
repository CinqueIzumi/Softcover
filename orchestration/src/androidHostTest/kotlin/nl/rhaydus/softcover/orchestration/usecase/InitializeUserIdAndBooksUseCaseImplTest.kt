package nl.rhaydus.softcover.orchestration.usecase

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.domain.account.RefreshLibraryUseCase
import nl.rhaydus.softcover.core.preferences.domain.repository.SettingsRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class InitializeUserIdAndBooksUseCaseImplTest {
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var claimLegacyPrivateRecordsUseCase: ClaimLegacyPrivateRecordsUseCase
    private lateinit var refreshLibraryUseCase: RefreshLibraryUseCase
    private lateinit var useCase: InitializeUserIdAndBooksUseCaseImpl

    @BeforeEach
    fun setUp() {
        settingsRepository = mockk(relaxed = true)
        claimLegacyPrivateRecordsUseCase = mockk()
        refreshLibraryUseCase = mockk()

        coEvery {
            claimLegacyPrivateRecordsUseCase(userId = any())
        } returns Result.success(Unit)

        useCase = InitializeUserIdAndBooksUseCaseImpl(
            settingsRepository = settingsRepository,
            claimLegacyPrivateRecordsUseCase = claimLegacyPrivateRecordsUseCase,
            refreshLibraryUseCase = refreshLibraryUseCase,
        )
    }

    @Nested
    inner class Invoke {
        @Test
        fun `claims legacy records before storing user id, refreshes the library once and returns success`() = runTest {
            // ----- Arrange -----
            val userId = 7

            coEvery {
                settingsRepository.getUserIdFromBackend()
            } returns userId

            coEvery {
                refreshLibraryUseCase()
            } returns Result.success(Unit)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isSuccess shouldBe true

            coVerifyOrder {
                claimLegacyPrivateRecordsUseCase(userId = userId)
                settingsRepository.updateUserId(id = userId)
            }

            coVerify(exactly = 1) { refreshLibraryUseCase() }
        }

        @Test
        fun `continues signing in when claiming legacy records fails`() = runTest {
            // ----- Arrange -----
            val userId = 7

            coEvery {
                settingsRepository.getUserIdFromBackend()
            } returns userId

            coEvery {
                claimLegacyPrivateRecordsUseCase(userId = userId)
            } returns Result.failure(RuntimeException("claim failed"))

            coEvery {
                refreshLibraryUseCase()
            } returns Result.success(Unit)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isSuccess shouldBe true
            coVerify { settingsRepository.updateUserId(id = userId) }
        }

        @Test
        fun `returns failure when getUserIdFromBackend throws`() = runTest {
            // ----- Arrange -----
            val expectedError = RuntimeException("backend error")

            coEvery {
                settingsRepository.getUserIdFromBackend()
            } throws expectedError

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isFailure shouldBe true
            result.exceptionOrNull() shouldBe expectedError
        }

        @Test
        fun `returns failure when refreshLibraryUseCase returns failure`() = runTest {
            // ----- Arrange -----
            val userId = 3
            val expectedError = RuntimeException("refresh error")

            coEvery {
                settingsRepository.getUserIdFromBackend()
            } returns userId

            coEvery {
                refreshLibraryUseCase()
            } returns Result.failure(expectedError)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isFailure shouldBe true
            result.exceptionOrNull() shouldBe expectedError
        }
    }
}

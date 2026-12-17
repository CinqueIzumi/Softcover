package nl.rhaydus.softcover.orchestration.usecase

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.orchestration.domain.repository.PrivateRecordOwnershipRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ClaimLegacyPrivateRecordsUseCaseTest {
    private lateinit var repository: PrivateRecordOwnershipRepository
    private lateinit var useCase: ClaimLegacyPrivateRecordsUseCase

    @BeforeEach
    fun setUp() {
        repository = mockk(relaxed = true)
        useCase = ClaimLegacyPrivateRecordsUseCase(repository = repository)
    }

    @Nested
    inner class Invoke {
        @Test
        fun `delegates to repository and returns success`() = runTest {
            // ----- Arrange -----
            // (relaxed repository)

            // ----- Act -----
            val result = useCase(userId = 42)

            // ----- Assert -----
            result.isSuccess shouldBe true
            coVerify(exactly = 1) { repository.claimLegacyRows(userId = 42) }
        }

        @Test
        fun `returns failure when repository throws`() = runTest {
            // ----- Arrange -----
            val expectedError = RuntimeException("disk error")

            coEvery {
                repository.claimLegacyRows(userId = 42)
            } throws expectedError

            // ----- Act -----
            val result = useCase(userId = 42)

            // ----- Assert -----
            result.isFailure shouldBe true
            result.exceptionOrNull() shouldBe expectedError
        }
    }
}

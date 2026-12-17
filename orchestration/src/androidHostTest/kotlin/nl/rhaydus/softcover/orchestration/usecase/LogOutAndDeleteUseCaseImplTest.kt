package nl.rhaydus.softcover.orchestration.usecase

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.domain.account.ResetUserDataUseCase
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import nl.rhaydus.softcover.orchestration.domain.repository.PrivateRecordOwnershipRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class LogOutAndDeleteUseCaseImplTest {
    private lateinit var userIdentityRepository: UserIdentityRepository
    private lateinit var privateRecordOwnershipRepository: PrivateRecordOwnershipRepository
    private lateinit var resetUserDataUseCase: ResetUserDataUseCase
    private lateinit var useCase: LogOutAndDeleteUseCaseImpl

    @BeforeEach
    fun setUp() {
        userIdentityRepository = mockk()
        privateRecordOwnershipRepository = mockk(relaxed = true)
        resetUserDataUseCase = mockk()

        coEvery {
            userIdentityRepository.getActiveUserIdOrNull()
        } returns 42

        coEvery {
            resetUserDataUseCase()
        } returns Result.success(Unit)

        useCase = LogOutAndDeleteUseCaseImpl(
            userIdentityRepository = userIdentityRepository,
            privateRecordOwnershipRepository = privateRecordOwnershipRepository,
            resetUserDataUseCase = resetUserDataUseCase,
        )
    }

    @Nested
    inner class Invoke {
        @Test
        fun `deletes the signed-in user's private records before the reset clears the user id`() = runTest {
            // ----- Arrange -----
            // (signed in as user 42 by default)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isSuccess shouldBe true

            coVerifyOrder {
                privateRecordOwnershipRepository.deleteUserRecords(userId = 42)
                resetUserDataUseCase()
            }
        }

        @Test
        fun `a failed delete keeps the user signed in`() = runTest {
            // ----- Arrange -----
            val expectedError = RuntimeException("db error")

            coEvery {
                privateRecordOwnershipRepository.deleteUserRecords(userId = 42)
            } throws expectedError

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.exceptionOrNull() shouldBe expectedError
            coVerify(exactly = 0) { resetUserDataUseCase() }
        }

        @Test
        fun `a retry after the user id is gone still finishes the reset`() = runTest {
            // ----- Arrange -----
            coEvery {
                userIdentityRepository.getActiveUserIdOrNull()
            } returns null

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isSuccess shouldBe true
            coVerify(exactly = 0) { privateRecordOwnershipRepository.deleteUserRecords(userId = any()) }
        }

        @Test
        fun `returns the failure of the reset`() = runTest {
            // ----- Arrange -----
            val expectedError = RuntimeException("reset failed")

            coEvery {
                resetUserDataUseCase()
            } returns Result.failure(expectedError)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.exceptionOrNull() shouldBe expectedError
        }
    }
}

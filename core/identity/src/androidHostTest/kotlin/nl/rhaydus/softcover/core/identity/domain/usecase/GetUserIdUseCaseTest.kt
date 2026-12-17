package nl.rhaydus.softcover.core.identity.domain.usecase

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.domain.exception.NoUserIdFoundException
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class GetUserIdUseCaseTest {
    private lateinit var userIdentityRepository: UserIdentityRepository
    private lateinit var useCase: GetUserIdUseCase

    @BeforeEach
    fun setUp() {
        userIdentityRepository = mockk()
        useCase = GetUserIdUseCase(userIdentityRepository = userIdentityRepository)
    }

    @Nested
    inner class Invoke {
        @Test
        fun `returns success with the userId when the repository returns a valid id`() = runTest {
            // ----- Arrange -----
            coEvery {
                userIdentityRepository.requireActiveUserId()
            } returns 42

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isSuccess shouldBe true
            result.getOrNull() shouldBe 42
        }

        @Test
        fun `returns failure with NoUserIdFoundException when the repository throws`() = runTest {
            // ----- Arrange -----
            coEvery {
                userIdentityRepository.requireActiveUserId()
            } throws NoUserIdFoundException()

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isFailure shouldBe true
            result.exceptionOrNull().shouldBeInstanceOf<NoUserIdFoundException>()
        }
    }
}

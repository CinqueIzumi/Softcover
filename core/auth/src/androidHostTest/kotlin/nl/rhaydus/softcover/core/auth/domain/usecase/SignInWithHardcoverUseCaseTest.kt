package nl.rhaydus.softcover.core.auth.domain.usecase

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.auth.domain.model.SignInOutcome
import nl.rhaydus.softcover.core.auth.domain.repository.CredentialRepository
import nl.rhaydus.softcover.core.domain.auth.Credential
import nl.rhaydus.softcover.core.domain.exception.OfflineException
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class SignInWithHardcoverUseCaseTest {
    private val credential = Credential.OAuth(
        accessToken = "hc_at_new",
        refreshToken = "hc_rt_new",
        expiresAt = Instant.fromEpochSeconds(1_800_000_000),
    )

    private lateinit var authorizeWithHardcoverUseCase: AuthorizeWithHardcoverUseCase
    private lateinit var credentialRepository: CredentialRepository
    private lateinit var useCase: SignInWithHardcoverUseCase

    @BeforeEach
    fun setUp() {
        authorizeWithHardcoverUseCase = mockk()
        credentialRepository = mockk(relaxed = true)

        useCase = SignInWithHardcoverUseCase(
            authorizeWithHardcoverUseCase = authorizeWithHardcoverUseCase,
            credentialRepository = credentialRepository,
        )
    }

    @Nested
    inner class Invoke {
        @Test
        fun `Hardcover authorizes the reader — saves the credential and signs in`() = runTest {
            // ----- Arrange -----
            coEvery {
                authorizeWithHardcoverUseCase()
            } returns Result.success(credential)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.getOrThrow() shouldBe SignInOutcome.SIGNED_IN
            coVerify(exactly = 1) { credentialRepository.save(credential = credential) }
        }

        @Test
        fun `authorization does not finish — reports not finished and saves nothing`() = runTest {
            // ----- Arrange -----
            coEvery {
                authorizeWithHardcoverUseCase()
            } returns Result.success(null)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.getOrThrow() shouldBe SignInOutcome.NOT_FINISHED
            coVerify(exactly = 0) { credentialRepository.save(credential = any()) }
        }

        @Test
        fun `authorization fails — surfaces the failure and saves nothing`() = runTest {
            // ----- Arrange -----
            val expectedError = OfflineException()

            coEvery {
                authorizeWithHardcoverUseCase()
            } returns Result.failure(expectedError)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.exceptionOrNull() shouldBe expectedError
            coVerify(exactly = 0) { credentialRepository.save(credential = any()) }
        }
    }
}

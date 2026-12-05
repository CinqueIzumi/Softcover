package nl.rhaydus.softcover.core.auth.domain.usecase

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.auth.domain.exception.AuthorizationRejectedException
import nl.rhaydus.softcover.core.auth.domain.launcher.AuthorizationLauncher
import nl.rhaydus.softcover.core.auth.domain.repository.CredentialRepository
import nl.rhaydus.softcover.core.domain.auth.Credential
import nl.rhaydus.softcover.core.domain.exception.OfflineException
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.time.Instant

private const val REDIRECT_URI = "softcover://oauth/callback"
private const val AUTHORIZATION_URL = "https://hardcover.app/oauth2/authorize?state=expected-state"
private const val ISSUER = "https%3A%2F%2Fapi.hardcover.app"

class AuthorizeWithHardcoverUseCaseTest {
    private val credential = Credential.OAuth(
        accessToken = "hc_at_new",
        refreshToken = "hc_rt_new",
        expiresAt = Instant.fromEpochSeconds(1_800_000_000),
    )

    private lateinit var credentialRepository: CredentialRepository
    private lateinit var authorizationLauncher: AuthorizationLauncher
    private lateinit var useCase: AuthorizeWithHardcoverUseCase

    @BeforeEach
    fun setUp() {
        credentialRepository = mockk(relaxed = true)
        authorizationLauncher = mockk()

        every {
            authorizationLauncher.redirectUri
        } returns REDIRECT_URI

        every {
            authorizationLauncher.consumeInterruptedRedirect()
        } returns null

        coEvery {
            credentialRepository.startAuthorization(
                redirectUri = REDIRECT_URI,
                scopes = any(),
            )
        } returns AUTHORIZATION_URL

        coEvery {
            credentialRepository.getPendingAuthorizationState()
        } returns "expected-state"

        coEvery {
            credentialRepository.completeAuthorization(code = "the-code")
        } returns credential

        useCase = AuthorizeWithHardcoverUseCase(
            credentialRepository = credentialRepository,
            authorizationLauncher = authorizationLauncher,
        )
    }

    private fun givenRedirect(redirect: String?) {
        coEvery {
            authorizationLauncher.launch(authorizationUrl = AUTHORIZATION_URL)
        } returns redirect
    }

    @Nested
    inner class Invoke {
        @Test
        fun `redirect with the expected state and issuer — exchanges the code and returns the credential without saving it`() = runTest {
            // ----- Arrange -----
            givenRedirect(redirect = "$REDIRECT_URI?code=the-code&state=expected-state&iss=$ISSUER")

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.getOrThrow() shouldBe credential
            coVerify(exactly = 0) { credentialRepository.save(credential = any()) }
        }

        @Test
        fun `reader returns without a redirect — returns no credential and exchanges nothing`() = runTest {
            // ----- Arrange -----
            givenRedirect(redirect = null)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.getOrThrow().shouldBeNull()
            coVerify(exactly = 0) { credentialRepository.completeAuthorization(code = any()) }
        }

        @Test
        fun `reader denies access on Hardcover — returns no credential`() = runTest {
            // ----- Arrange -----
            givenRedirect(redirect = "$REDIRECT_URI?error=access_denied&state=expected-state&iss=$ISSUER")

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.getOrThrow().shouldBeNull()
        }

        @Test
        fun `redirect with another state — is rejected without exchanging the code`() = runTest {
            // ----- Arrange -----
            givenRedirect(redirect = "$REDIRECT_URI?code=the-code&state=forged-state&iss=$ISSUER")

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.exceptionOrNull().shouldBeInstanceOf<AuthorizationRejectedException>()
            coVerify(exactly = 0) { credentialRepository.completeAuthorization(code = any()) }
        }

        @Test
        fun `redirect while no sign-in is pending — is rejected without exchanging the code`() = runTest {
            // ----- Arrange -----
            givenRedirect(redirect = "$REDIRECT_URI?code=the-code&iss=$ISSUER")

            coEvery {
                credentialRepository.getPendingAuthorizationState()
            } returns null

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.exceptionOrNull().shouldBeInstanceOf<AuthorizationRejectedException>()
            coVerify(exactly = 0) { credentialRepository.completeAuthorization(code = any()) }
        }

        @Test
        fun `redirect from another issuer — is rejected without exchanging the code`() = runTest {
            // ----- Arrange -----
            givenRedirect(redirect = "$REDIRECT_URI?code=the-code&state=expected-state&iss=https%3A%2F%2Fevil.example")

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.exceptionOrNull().shouldBeInstanceOf<AuthorizationRejectedException>()
            coVerify(exactly = 0) { credentialRepository.completeAuthorization(code = any()) }
        }

        @Test
        fun `redirect without an issuer — is rejected without exchanging the code`() = runTest {
            // ----- Arrange -----
            givenRedirect(redirect = "$REDIRECT_URI?code=the-code&state=expected-state")

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.exceptionOrNull().shouldBeInstanceOf<AuthorizationRejectedException>()
            coVerify(exactly = 0) { credentialRepository.completeAuthorization(code = any()) }
        }

        @Test
        fun `Hardcover reports another error — fails instead of returning no credential`() = runTest {
            // ----- Arrange -----
            givenRedirect(redirect = "$REDIRECT_URI?error=invalid_scope&state=expected-state&iss=$ISSUER")

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.exceptionOrNull().shouldBeInstanceOf<AuthorizationRejectedException>()
        }

        @Test
        fun `code exchange fails — surfaces the failure`() = runTest {
            // ----- Arrange -----
            givenRedirect(redirect = "$REDIRECT_URI?code=the-code&state=expected-state&iss=$ISSUER")

            coEvery {
                credentialRepository.completeAuthorization(code = "the-code")
            } throws OfflineException()

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.exceptionOrNull().shouldBeInstanceOf<OfflineException>()
        }

        @Test
        fun `redirect of an interrupted sign-in — finishes it without opening the browser again`() = runTest {
            // ----- Arrange -----
            every {
                authorizationLauncher.consumeInterruptedRedirect()
            } returns "$REDIRECT_URI?code=the-code&state=expected-state&iss=$ISSUER"

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.getOrThrow() shouldBe credential
            coVerify(exactly = 0) { authorizationLauncher.launch(authorizationUrl = any()) }

            coVerify(exactly = 0) {
                credentialRepository.startAuthorization(
                    redirectUri = any(),
                    scopes = any(),
                )
            }
        }
    }
}

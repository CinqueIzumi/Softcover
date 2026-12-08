package nl.rhaydus.softcover.core.auth.domain.usecase

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.domain.auth.AuthTokenProvider
import nl.rhaydus.softcover.core.domain.auth.CredentialKind
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class IsSignedInWithLegacyKeyUseCaseTest {
    private lateinit var authTokenProvider: AuthTokenProvider
    private lateinit var useCase: IsSignedInWithLegacyKeyUseCase

    @BeforeEach
    fun setUp() {
        authTokenProvider = mockk()
        useCase = IsSignedInWithLegacyKeyUseCase(authTokenProvider = authTokenProvider)
    }

    @Nested
    inner class Invoke {
        @Test
        fun `a pasted key counts as a legacy sign-in`() = runTest {
            // ----- Arrange -----
            coEvery {
                authTokenProvider.credentialKind()
            } returns CredentialKind.LEGACY_KEY

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result shouldBe true
        }

        @Test
        fun `a Hardcover sign-in does not`() = runTest {
            // ----- Arrange -----
            coEvery {
                authTokenProvider.credentialKind()
            } returns CredentialKind.OAUTH

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `no credential at all does not`() = runTest {
            // ----- Arrange -----
            coEvery {
                authTokenProvider.credentialKind()
            } returns null

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result shouldBe false
        }
    }
}

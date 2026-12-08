package nl.rhaydus.softcover.orchestration.usecase

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.auth.domain.repository.CredentialRepository
import nl.rhaydus.softcover.core.auth.domain.usecase.AuthorizeWithHardcoverUseCase
import nl.rhaydus.softcover.core.domain.account.ReAuthOutcome
import nl.rhaydus.softcover.core.domain.account.RefreshLibraryUseCase
import nl.rhaydus.softcover.core.domain.auth.Credential
import nl.rhaydus.softcover.core.domain.exception.InvalidTokenException
import nl.rhaydus.softcover.core.domain.exception.OfflineException
import nl.rhaydus.softcover.core.preferences.domain.repository.SettingsRepository
import nl.rhaydus.softcover.core.profile.domain.model.UserProfileData
import nl.rhaydus.softcover.core.profile.domain.repository.ProfileRepository
import nl.rhaydus.softcover.core.profile.domain.usecase.RefreshUserProfileStatsUseCase
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class ReAuthenticateUseCaseImplTest {
    private val newCredential = Credential.OAuth(
        accessToken = "hc_at_new",
        refreshToken = "hc_rt_new",
        expiresAt = Instant.fromEpochSeconds(1_800_000_000),
    )

    private lateinit var settingsRepository: SettingsRepository
    private lateinit var credentialRepository: CredentialRepository
    private lateinit var profileRepository: ProfileRepository
    private lateinit var authorizeWithHardcoverUseCase: AuthorizeWithHardcoverUseCase
    private lateinit var refreshLibraryUseCase: RefreshLibraryUseCase
    private lateinit var refreshUserProfileStatsUseCase: RefreshUserProfileStatsUseCase
    private lateinit var useCase: ReAuthenticateUseCaseImpl

    @BeforeEach
    fun setUp() {
        settingsRepository = mockk(relaxed = true)
        credentialRepository = mockk(relaxed = true)
        profileRepository = mockk(relaxed = true)
        authorizeWithHardcoverUseCase = mockk(relaxed = true)
        refreshLibraryUseCase = mockk(relaxed = true)
        refreshUserProfileStatsUseCase = mockk(relaxed = true)

        useCase = ReAuthenticateUseCaseImpl(
            settingsRepository = settingsRepository,
            credentialRepository = credentialRepository,
            profileRepository = profileRepository,
            authorizeWithHardcoverUseCase = authorizeWithHardcoverUseCase,
            refreshLibraryUseCase = refreshLibraryUseCase,
            refreshUserProfileStatsUseCase = refreshUserProfileStatsUseCase,
        )

        every {
            settingsRepository.getUserId()
        } returns flowOf(42)

        coEvery {
            authorizeWithHardcoverUseCase()
        } returns Result.success(newCredential)

        every {
            profileRepository.observeUserProfileData()
        } returns flowOf(null)

        coEvery {
            refreshLibraryUseCase()
        } returns Result.success(Unit)

        coEvery {
            refreshUserProfileStatsUseCase()
        } returns Result.success(Unit)
    }

    private fun givenSignedInAccount(userId: Int) {
        coEvery {
            settingsRepository.getUserIdForAccessToken(accessToken = "hc_at_new")
        } returns userId
    }

    @Nested
    inner class Invoke {
        @Test
        fun `the same account signing in again saves the new sign-in and refreshes the library`() = runTest {
            // ----- Arrange -----
            givenSignedInAccount(userId = 42)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.getOrNull() shouldBe ReAuthOutcome.SignedIn
            coVerify(exactly = 1) { credentialRepository.save(credential = newCredential) }
            coVerify { refreshLibraryUseCase() }
            coVerify(exactly = 0) { credentialRepository.revoke(credential = any()) }
        }

        @Test
        fun `a sign-in that did not finish reports it without asking who signed in`() = runTest {
            // ----- Arrange -----
            coEvery {
                authorizeWithHardcoverUseCase()
            } returns Result.success(null)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.getOrNull() shouldBe ReAuthOutcome.NotFinished
            coVerify(exactly = 0) { settingsRepository.getUserIdForAccessToken(accessToken = any()) }
            coVerify(exactly = 0) { credentialRepository.save(credential = any()) }
            coVerify(exactly = 0) { refreshLibraryUseCase() }
        }

        @Test
        fun `a different account is refused, its tokens revoked and the stored credential left alone`() = runTest {
            // ----- Arrange -----
            givenSignedInAccount(userId = 99)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.getOrNull() shouldBe ReAuthOutcome.DifferentAccount(expectedUsername = null)
            coVerify(exactly = 1) { credentialRepository.revoke(credential = newCredential) }
            coVerify(exactly = 0) { credentialRepository.save(credential = any()) }
            coVerify(exactly = 0) { credentialRepository.clear() }
            coVerify(exactly = 0) { settingsRepository.updateUserId(id = any()) }
            coVerify(exactly = 0) { refreshLibraryUseCase() }
        }

        @Test
        fun `a different account is told which account this device belongs to`() = runTest {
            // ----- Arrange -----
            val profile = mockk<UserProfileData>()

            every {
                profile.username
            } returns "inkwell"

            every {
                profileRepository.observeUserProfileData()
            } returns flowOf(profile)

            givenSignedInAccount(userId = 99)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.getOrNull() shouldBe ReAuthOutcome.DifferentAccount(expectedUsername = "inkwell")
        }

        @Test
        fun `a different account is still refused when revoking its tokens fails`() = runTest {
            // ----- Arrange -----
            givenSignedInAccount(userId = 99)

            coEvery {
                credentialRepository.revoke(credential = newCredential)
            } throws RuntimeException("offline")

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.getOrNull() shouldBe ReAuthOutcome.DifferentAccount(expectedUsername = null)
            coVerify(exactly = 0) { credentialRepository.save(credential = any()) }
        }

        @Test
        fun `a failed sign-in fails without touching the stored credential`() = runTest {
            // ----- Arrange -----
            val expectedError = RuntimeException("exchange failed")

            coEvery {
                authorizeWithHardcoverUseCase()
            } returns Result.failure(expectedError)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.exceptionOrNull() shouldBe expectedError
            coVerify(exactly = 0) { credentialRepository.save(credential = any()) }
            coVerify(exactly = 0) { credentialRepository.clear() }
        }

        @Test
        fun `an account check Hardcover rejects fails, revokes the new tokens and saves nothing`() = runTest {
            // ----- Arrange -----
            val expectedError = InvalidTokenException()

            coEvery {
                settingsRepository.getUserIdForAccessToken(accessToken = "hc_at_new")
            } throws expectedError

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.exceptionOrNull() shouldBe expectedError
            coVerify(exactly = 1) { credentialRepository.revoke(credential = newCredential) }
            coVerify(exactly = 0) { credentialRepository.save(credential = any()) }
            coVerify(exactly = 0) { refreshLibraryUseCase() }
        }

        @Test
        fun `an account check that cannot reach Hardcover fails without revoking or saving`() = runTest {
            // ----- Arrange -----
            val expectedError = OfflineException()

            coEvery {
                settingsRepository.getUserIdForAccessToken(accessToken = "hc_at_new")
            } throws expectedError

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.exceptionOrNull() shouldBe expectedError
            coVerify(exactly = 0) { credentialRepository.revoke(credential = any()) }
            coVerify(exactly = 0) { credentialRepository.save(credential = any()) }
        }

        @Test
        fun `an account check cancelled midway revokes the new tokens and saves nothing`() = runTest {
            // ----- Arrange -----
            coEvery {
                settingsRepository.getUserIdForAccessToken(accessToken = "hc_at_new")
            } coAnswers { awaitCancellation() }

            val job = launch(start = CoroutineStart.UNDISPATCHED) { useCase() }

            // ----- Act -----
            job.cancelAndJoin()

            // ----- Assert -----
            coVerify(exactly = 1) { credentialRepository.revoke(credential = newCredential) }
            coVerify(exactly = 0) { credentialRepository.save(credential = any()) }
        }

        @Test
        fun `the next try checks the tokens kept from an unreachable account check without a new sign-in`() = runTest {
            // ----- Arrange -----
            coEvery {
                settingsRepository.getUserIdForAccessToken(accessToken = "hc_at_new")
            } throws OfflineException() andThen 42

            useCase()

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.getOrNull() shouldBe ReAuthOutcome.SignedIn
            coVerify(exactly = 1) { authorizeWithHardcoverUseCase() }
            coVerify(exactly = 1) { credentialRepository.save(credential = newCredential) }
        }

        @Test
        fun `kept tokens that Hardcover rejects on the next try are revoked and a later try signs in afresh`() = runTest {
            // ----- Arrange -----
            coEvery {
                settingsRepository.getUserIdForAccessToken(accessToken = "hc_at_new")
            } throws OfflineException() andThenThrows InvalidTokenException() andThen 42

            useCase()
            useCase()

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify(exactly = 1) { credentialRepository.revoke(credential = newCredential) }
            coVerify(exactly = 2) { authorizeWithHardcoverUseCase() }
        }

        @Test
        fun `tokens kept for one account are revoked unchecked once another account is signed in`() = runTest {
            // ----- Arrange -----
            val otherCredential = newCredential.copy(accessToken = "hc_at_other")

            every {
                settingsRepository.getUserId()
            } returns flowOf(42) andThen flowOf(7)

            coEvery {
                authorizeWithHardcoverUseCase()
            } returns Result.success(newCredential) andThen Result.success(otherCredential)

            coEvery {
                settingsRepository.getUserIdForAccessToken(accessToken = "hc_at_new")
            } throws OfflineException()

            coEvery {
                settingsRepository.getUserIdForAccessToken(accessToken = "hc_at_other")
            } returns 7

            useCase()

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.getOrNull() shouldBe ReAuthOutcome.SignedIn
            coVerify(exactly = 1) { credentialRepository.revoke(credential = newCredential) }
            coVerify(exactly = 1) { credentialRepository.save(credential = otherCredential) }
        }

        @Test
        fun `a failed library refresh does not fail the sign-in`() = runTest {
            // ----- Arrange -----
            givenSignedInAccount(userId = 42)

            coEvery {
                refreshLibraryUseCase()
            } returns Result.failure(RuntimeException("library down"))

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.getOrNull() shouldBe ReAuthOutcome.SignedIn
        }

        @Test
        fun `a failed profile refresh does not fail the sign-in`() = runTest {
            // ----- Arrange -----
            givenSignedInAccount(userId = 42)

            coEvery {
                refreshUserProfileStatsUseCase()
            } returns Result.failure(RuntimeException("profile down"))

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.getOrNull() shouldBe ReAuthOutcome.SignedIn
        }
    }
}

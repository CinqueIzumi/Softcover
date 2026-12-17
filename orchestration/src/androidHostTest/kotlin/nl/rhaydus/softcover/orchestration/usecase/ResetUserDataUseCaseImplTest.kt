package nl.rhaydus.softcover.orchestration.usecase

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import nl.rhaydus.platform.NetworkAvailabilityProvider
import nl.rhaydus.softcover.core.auth.domain.repository.CredentialRepository
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.cache.NetworkCacheCleaner
import nl.rhaydus.softcover.core.domain.model.ReadingSession
import nl.rhaydus.softcover.core.personal.domain.repository.ReadingSessionRepository
import nl.rhaydus.softcover.core.preferences.domain.repository.SettingsRepository
import nl.rhaydus.softcover.core.profile.domain.repository.ProfileRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ResetUserDataUseCaseImplTest {
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var credentialRepository: CredentialRepository
    private lateinit var booksRepository: BooksRepository
    private lateinit var profileRepository: ProfileRepository
    private lateinit var readingSessionRepository: ReadingSessionRepository
    private lateinit var networkCacheCleaner: NetworkCacheCleaner
    private lateinit var networkAvailabilityProvider: NetworkAvailabilityProvider
    private lateinit var useCase: ResetUserDataUseCaseImpl

    @BeforeEach
    fun setUp() {
        settingsRepository = mockk(relaxed = true)
        credentialRepository = mockk(relaxed = true)
        booksRepository = mockk(relaxed = true)
        profileRepository = mockk(relaxed = true)
        readingSessionRepository = mockk(relaxed = true)
        networkCacheCleaner = mockk(relaxed = true)
        networkAvailabilityProvider = mockk()

        every {
            networkAvailabilityProvider.isOnline
        } returns MutableStateFlow(true)

        every {
            readingSessionRepository.observeActive()
        } returns flowOf(null)

        useCase = ResetUserDataUseCaseImpl(
            settingsRepository = settingsRepository,
            credentialRepository = credentialRepository,
            booksRepository = booksRepository,
            profileRepository = profileRepository,
            readingSessionRepository = readingSessionRepository,
            networkCacheCleaner = networkCacheCleaner,
            networkAvailabilityProvider = networkAvailabilityProvider,
        )
    }

    @Nested
    inner class Invoke {
        @Test
        fun `returns success and wipes the token, books, profile, settings and network cache`() = runTest {
            // ----- Arrange -----
            // (all deps are relaxed, so all calls succeed by default)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isSuccess shouldBe true

            coVerify {
                credentialRepository.clear()
                booksRepository.removeAllBooks()
                profileRepository.clearProfileCache()
                settingsRepository.resetAllSettings()
                networkCacheCleaner.clearAll()
            }
        }

        @Test
        fun `revokes the sign-in at Hardcover before clearing the credential`() = runTest {
            // ----- Arrange -----
            // (online by default)

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerifyOrder {
                credentialRepository.revoke()
                credentialRepository.clear()
            }
        }

        @Test
        fun `offline skips the revoke and still wipes`() = runTest {
            // ----- Arrange -----
            every {
                networkAvailabilityProvider.isOnline
            } returns MutableStateFlow(false)

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isSuccess shouldBe true
            coVerify(exactly = 0) { credentialRepository.revoke() }
            coVerify { credentialRepository.clear() }
        }

        @Test
        fun `a failed revoke does not stop the wipe`() = runTest {
            // ----- Arrange -----
            coEvery {
                credentialRepository.revoke()
            } throws RuntimeException("revoke refused")

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isSuccess shouldBe true
            coVerify { credentialRepository.clear() }
            coVerify { booksRepository.removeAllBooks() }
        }

        @Test
        fun `discards the active reading session while the user is still known`() = runTest {
            // ----- Arrange -----
            val session = mockk<ReadingSession>()

            every {
                session.id
            } returns 7L

            every {
                readingSessionRepository.observeActive()
            } returns flowOf(session)

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerifyOrder {
                readingSessionRepository.delete(id = 7L)
                settingsRepository.resetAllSettings()
            }
        }

        @Test
        fun `returns failure when clearing the credential throws`() = runTest {
            // ----- Arrange -----
            val expectedError = RuntimeException("storage error")

            coEvery {
                credentialRepository.clear()
            } throws expectedError

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isFailure shouldBe true
            result.exceptionOrNull() shouldBe expectedError
        }

        @Test
        fun `returns failure when removeAllBooks throws`() = runTest {
            // ----- Arrange -----
            val expectedError = RuntimeException("db error")

            coEvery {
                booksRepository.removeAllBooks()
            } throws expectedError

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isFailure shouldBe true
            result.exceptionOrNull() shouldBe expectedError
        }

        @Test
        fun `returns failure when networkCacheCleaner clearAll throws`() = runTest {
            // ----- Arrange -----
            val expectedError = RuntimeException("network cache error")

            coEvery {
                networkCacheCleaner.clearAll()
            } throws expectedError

            // ----- Act -----
            val result = useCase()

            // ----- Assert -----
            result.isFailure shouldBe true
            result.exceptionOrNull() shouldBe expectedError
        }
    }
}

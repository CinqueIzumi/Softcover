package nl.rhaydus.softcover.core.auth.data.repository

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.auth.data.datasource.CredentialLocalDataSource
import nl.rhaydus.softcover.core.auth.data.datasource.OAuthRemoteDataSource
import nl.rhaydus.softcover.core.auth.data.datasource.PendingAuthorizationLocalDataSource
import nl.rhaydus.softcover.core.auth.data.model.PendingAuthorizationEntity
import nl.rhaydus.softcover.core.auth.domain.exception.AuthorizationRejectedException
import nl.rhaydus.softcover.core.domain.auth.AuthorizationRequest
import nl.rhaydus.softcover.core.domain.auth.Credential
import nl.rhaydus.softcover.core.domain.exception.OfflineException
import nl.rhaydus.softcover.core.domain.exception.UnexpectedApiException
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CredentialRepositoryImplTest {
    private lateinit var credentialLocalDataSource: CredentialLocalDataSource
    private lateinit var oAuthRemoteDataSource: OAuthRemoteDataSource
    private lateinit var pendingAuthorizationLocalDataSource: PendingAuthorizationLocalDataSource
    private lateinit var clock: Clock
    private lateinit var repository: CredentialRepositoryImpl

    private val now = Instant.fromEpochSeconds(1_800_000_000)

    private var storedCredential: Credential? = null

    private var storedPendingAuthorization: PendingAuthorizationEntity? = null

    private val refreshedCredential = Credential.OAuth(
        accessToken = "hc_at_new",
        refreshToken = "hc_rt_new",
        expiresAt = now + 7.days,
    )

    @BeforeEach
    fun setUp() {
        storedCredential = null
        storedPendingAuthorization = null
        credentialLocalDataSource = mockk(relaxed = true)
        oAuthRemoteDataSource = mockk()
        pendingAuthorizationLocalDataSource = mockk()

        coEvery {
            pendingAuthorizationLocalDataSource.get()
        } answers {
            storedPendingAuthorization
        }

        coEvery {
            pendingAuthorizationLocalDataSource.save(pendingAuthorization = any())
        } answers {
            storedPendingAuthorization = firstArg()
        }

        coEvery {
            pendingAuthorizationLocalDataSource.clear()
        } answers {
            storedPendingAuthorization = null
        }

        clock = mockk()

        every {
            clock.now()
        } returns now

        coEvery {
            credentialLocalDataSource.getCredential()
        } answers {
            storedCredential
        }

        coEvery {
            credentialLocalDataSource.saveCredential(credential = any())
        } answers {
            storedCredential = firstArg()
        }

        coEvery {
            oAuthRemoteDataSource.refresh(refreshToken = "hc_rt_old")
        } returns refreshedCredential

        repository = CredentialRepositoryImpl(
            credentialLocalDataSource = credentialLocalDataSource,
            oAuthRemoteDataSource = oAuthRemoteDataSource,
            pendingAuthorizationLocalDataSource = pendingAuthorizationLocalDataSource,
            clock = clock,
        )
    }

    private fun oAuthCredentialExpiringAt(expiresAt: Instant): Credential.OAuth = Credential.OAuth(
        accessToken = "hc_at_old",
        refreshToken = "hc_rt_old",
        expiresAt = expiresAt,
    )

    @Nested
    inner class AccessToken {
        @Test
        fun `no stored credential — returns null`() = runTest {
            // ----- Arrange -----
            storedCredential = null

            // ----- Act -----
            val result = repository.accessToken()

            // ----- Assert -----
            result.shouldBeNull()
        }

        @Test
        fun `legacy key — returns the key without refreshing`() = runTest {
            // ----- Arrange -----
            storedCredential = Credential.LegacyKey(key = "legacy-key")

            // ----- Act -----
            val result = repository.accessToken()

            // ----- Assert -----
            result shouldBe "legacy-key"
            coVerify(exactly = 0) { oAuthRemoteDataSource.refresh(refreshToken = any()) }
        }

        @Test
        fun `OAuth credential well before expiry — returns the stored access token without refreshing`() = runTest {
            // ----- Arrange -----
            storedCredential = oAuthCredentialExpiringAt(expiresAt = now + 6.minutes)

            // ----- Act -----
            val result = repository.accessToken()

            // ----- Assert -----
            result shouldBe "hc_at_old"
            coVerify(exactly = 0) { oAuthRemoteDataSource.refresh(refreshToken = any()) }
        }

        @Test
        fun `OAuth credential inside the refresh margin — returns the refreshed access token`() = runTest {
            // ----- Arrange -----
            storedCredential = oAuthCredentialExpiringAt(expiresAt = now + 5.minutes)

            // ----- Act -----
            val result = repository.accessToken()

            // ----- Assert -----
            result shouldBe "hc_at_new"
        }

        @Test
        fun `expired OAuth credential — saves the rotated credential after the refresh`() = runTest {
            // ----- Arrange -----
            storedCredential = oAuthCredentialExpiringAt(expiresAt = now - 1.minutes)

            // ----- Act -----
            repository.accessToken()

            // ----- Assert -----
            coVerifyOrder {
                oAuthRemoteDataSource.refresh(refreshToken = "hc_rt_old")
                credentialLocalDataSource.saveCredential(credential = refreshedCredential)
            }
        }

        @Test
        fun `caller is cancelled while Hardcover rotates the token — still saves the rotated credential`() = runTest {
            // ----- Arrange -----
            val rotated = CompletableDeferred<Credential.OAuth>()

            storedCredential = oAuthCredentialExpiringAt(expiresAt = now - 1.minutes)

            coEvery {
                oAuthRemoteDataSource.refresh(refreshToken = "hc_rt_old")
            } coAnswers {
                rotated.await()
            }

            val caller = launch { repository.accessToken() }

            runCurrent()

            // ----- Act -----
            caller.cancel()
            rotated.complete(refreshedCredential)
            caller.join()

            // ----- Assert -----
            storedCredential shouldBe refreshedCredential
        }

        @Test
        fun `expired OAuth credential and concurrent callers — refreshes once and gives every caller the new token`() = runTest {
            // ----- Arrange -----
            storedCredential = oAuthCredentialExpiringAt(expiresAt = now - 1.minutes)

            coEvery {
                oAuthRemoteDataSource.refresh(refreshToken = "hc_rt_old")
            } coAnswers {
                delay(1_000)
                refreshedCredential
            }

            // ----- Act -----
            val results = List(3) { async { repository.accessToken() } }.awaitAll()

            // ----- Assert -----
            results shouldBe listOf(
                "hc_at_new",
                "hc_at_new",
                "hc_at_new",
            )

            coVerify(exactly = 1) { oAuthRemoteDataSource.refresh(refreshToken = any()) }
        }

        @Test
        fun `refresh fails — returns the stored access token and keeps the stored credential`() = runTest {
            // ----- Arrange -----
            val expired = oAuthCredentialExpiringAt(expiresAt = now - 1.minutes)
            storedCredential = expired

            coEvery {
                oAuthRemoteDataSource.refresh(refreshToken = "hc_rt_old")
            } throws OfflineException()

            // ----- Act -----
            val result = repository.accessToken()

            // ----- Assert -----
            result shouldBe "hc_at_old"
            storedCredential shouldBe expired
        }
    }

    @Nested
    inner class RefreshedAccessToken {
        @Test
        fun `legacy key — returns null without refreshing`() = runTest {
            // ----- Arrange -----
            storedCredential = Credential.LegacyKey(key = "legacy-key")

            // ----- Act -----
            val result = repository.refreshedAccessToken(rejectedToken = "legacy-key")

            // ----- Assert -----
            result.shouldBeNull()
            coVerify(exactly = 0) { oAuthRemoteDataSource.refresh(refreshToken = any()) }
        }

        @Test
        fun `stored access token is the rejected one — refreshes, saves and returns the new token`() = runTest {
            // ----- Arrange -----
            storedCredential = oAuthCredentialExpiringAt(expiresAt = now + 6.days)

            // ----- Act -----
            val result = repository.refreshedAccessToken(rejectedToken = "hc_at_old")

            // ----- Assert -----
            result shouldBe "hc_at_new"
            storedCredential shouldBe refreshedCredential
        }

        @Test
        fun `stored access token is newer than the rejected one — returns it without refreshing`() = runTest {
            // ----- Arrange -----
            storedCredential = refreshedCredential

            // ----- Act -----
            val result = repository.refreshedAccessToken(rejectedToken = "hc_at_old")

            // ----- Assert -----
            result shouldBe "hc_at_new"
            coVerify(exactly = 0) { oAuthRemoteDataSource.refresh(refreshToken = any()) }
        }

        @Test
        fun `concurrent callers with the same rejected token — refreshes once and gives every caller the new token`() = runTest {
            // ----- Arrange -----
            storedCredential = oAuthCredentialExpiringAt(expiresAt = now + 6.days)

            coEvery {
                oAuthRemoteDataSource.refresh(refreshToken = "hc_rt_old")
            } coAnswers {
                delay(1_000)
                refreshedCredential
            }

            // ----- Act -----
            val results = List(3) {
                async { repository.refreshedAccessToken(rejectedToken = "hc_at_old") }
            }.awaitAll()

            // ----- Assert -----
            results shouldBe listOf(
                "hc_at_new",
                "hc_at_new",
                "hc_at_new",
            )

            coVerify(exactly = 1) { oAuthRemoteDataSource.refresh(refreshToken = any()) }
        }

        @Test
        fun `Hardcover rejects the refresh — returns null and keeps the stored credential`() = runTest {
            // ----- Arrange -----
            val rejected = oAuthCredentialExpiringAt(expiresAt = now + 6.days)
            storedCredential = rejected

            coEvery {
                oAuthRemoteDataSource.refresh(refreshToken = "hc_rt_old")
            } throws UnexpectedApiException("HTTP 400 for POST https://api.hardcover.app/oauth2/token")

            // ----- Act -----
            val result = repository.refreshedAccessToken(rejectedToken = "hc_at_old")

            // ----- Assert -----
            result.shouldBeNull()
            storedCredential shouldBe rejected
        }

        @Test
        fun `refresh cannot reach Hardcover — throws the transient failure and keeps the stored credential`() = runTest {
            // ----- Arrange -----
            val rejected = oAuthCredentialExpiringAt(expiresAt = now + 6.days)
            storedCredential = rejected

            coEvery {
                oAuthRemoteDataSource.refresh(refreshToken = "hc_rt_old")
            } throws OfflineException()

            // ----- Act & Assert -----
            shouldThrow<OfflineException> {
                repository.refreshedAccessToken(rejectedToken = "hc_at_old")
            }

            storedCredential shouldBe rejected
        }
    }

    @Nested
    inner class Save {
        @Test
        fun `stores the credential in the local data source`() = runTest {
            // ----- Arrange -----
            val credential = Credential.LegacyKey(key = "legacy-key")

            // ----- Act -----
            repository.save(credential = credential)

            // ----- Assert -----
            coVerify(exactly = 1) { credentialLocalDataSource.saveCredential(credential = credential) }
        }
    }

    @Nested
    inner class Clear {
        @Test
        fun `clears the local data source`() = runTest {
            // ----- Arrange -----
            storedCredential = Credential.LegacyKey(key = "legacy-key")

            // ----- Act -----
            repository.clear()

            // ----- Assert -----
            coVerify(exactly = 1) { credentialLocalDataSource.clear() }
        }
    }

    @Nested
    inner class GetCredential {
        @Test
        fun `returns the stored credential as it is, without refreshing an expired one`() = runTest {
            // ----- Arrange -----
            val credential = oAuthCredentialExpiringAt(expiresAt = now - 1.days)
            storedCredential = credential

            // ----- Act -----
            val result = repository.getCredential()

            // ----- Assert -----
            result shouldBe credential
            coVerify(exactly = 0) { oAuthRemoteDataSource.refresh(refreshToken = any()) }
        }
    }

    @Nested
    inner class Revoke {
        @Test
        fun `OAuth credential — revokes its refresh token at Hardcover and keeps it stored`() = runTest {
            // ----- Arrange -----
            val credential = oAuthCredentialExpiringAt(expiresAt = now + 7.days)
            storedCredential = credential

            coEvery {
                oAuthRemoteDataSource.revoke(refreshToken = "hc_rt_old")
            } returns Unit

            // ----- Act -----
            repository.revoke()

            // ----- Assert -----
            coVerify(exactly = 1) { oAuthRemoteDataSource.revoke(refreshToken = "hc_rt_old") }
            storedCredential shouldBe credential
        }

        @Test
        fun `credential that was never stored — revokes its refresh token and stores nothing`() = runTest {
            // ----- Arrange -----
            val credential = oAuthCredentialExpiringAt(expiresAt = now + 7.days)

            coEvery {
                oAuthRemoteDataSource.revoke(refreshToken = "hc_rt_old")
            } returns Unit

            // ----- Act -----
            repository.revoke(credential = credential)

            // ----- Assert -----
            coVerify(exactly = 1) { oAuthRemoteDataSource.revoke(refreshToken = "hc_rt_old") }
            storedCredential.shouldBeNull()
        }

        @Test
        fun `legacy key — revokes nothing`() = runTest {
            // ----- Arrange -----
            storedCredential = Credential.LegacyKey(key = "legacy-key")

            // ----- Act -----
            repository.revoke()

            // ----- Assert -----
            coVerify(exactly = 0) { oAuthRemoteDataSource.revoke(refreshToken = any()) }
        }

        @Test
        fun `no stored credential — revokes nothing`() = runTest {
            // ----- Arrange -----
            storedCredential = null

            // ----- Act -----
            repository.revoke()

            // ----- Assert -----
            coVerify(exactly = 0) { oAuthRemoteDataSource.revoke(refreshToken = any()) }
        }
    }

    @Nested
    inner class CompleteAuthorization {
        private val signedInCredential = Credential.OAuth(
            accessToken = "hc_at_first",
            refreshToken = "hc_rt_first",
            expiresAt = now + 7.days,
        )

        private fun givenStartedAuthorization() {
            every {
                oAuthRemoteDataSource.createAuthorizationRequest(
                    redirectUri = "softcover://oauth/callback",
                    scopes = listOf("read:me"),
                )
            } returns AuthorizationRequest(
                url = "https://hardcover.app/oauth2/authorize?state=the-state",
                codeVerifier = "the-verifier",
                state = "the-state",
            )
        }

        @Test
        fun `started sign-in — exchanges the code with the verifier it was started with and returns the credential unsaved`() = runTest {
            // ----- Arrange -----
            givenStartedAuthorization()

            coEvery {
                oAuthRemoteDataSource.exchangeCode(
                    code = "the-code",
                    codeVerifier = "the-verifier",
                    redirectUri = "softcover://oauth/callback",
                )
            } returns signedInCredential

            repository.startAuthorization(
                redirectUri = "softcover://oauth/callback",
                scopes = listOf("read:me"),
            )

            // ----- Act -----
            val result = repository.completeAuthorization(code = "the-code")

            // ----- Assert -----
            result shouldBe signedInCredential
            storedCredential.shouldBeNull()
            repository.getPendingAuthorizationState().shouldBeNull()
        }

        @Test
        fun `started sign-in — exposes the state the redirect must carry`() = runTest {
            // ----- Arrange -----
            givenStartedAuthorization()

            repository.startAuthorization(
                redirectUri = "softcover://oauth/callback",
                scopes = listOf("read:me"),
            )

            // ----- Act -----
            val result = repository.getPendingAuthorizationState()

            // ----- Assert -----
            result shouldBe "the-state"
        }

        @Test
        fun `no sign-in started — is rejected and stores nothing`() = runTest {
            // ----- Arrange -----
            storedPendingAuthorization = null

            // ----- Act -----
            val result = runCatching { repository.completeAuthorization(code = "the-code") }

            // ----- Assert -----
            result.exceptionOrNull().shouldBeInstanceOf<AuthorizationRejectedException>()
            storedCredential.shouldBeNull()
        }

        @Test
        fun `code exchange fails — clears the pending sign-in and stores nothing`() = runTest {
            // ----- Arrange -----
            givenStartedAuthorization()

            coEvery {
                oAuthRemoteDataSource.exchangeCode(
                    code = any(),
                    codeVerifier = any(),
                    redirectUri = any(),
                )
            } throws OfflineException()

            repository.startAuthorization(
                redirectUri = "softcover://oauth/callback",
                scopes = listOf("read:me"),
            )

            // ----- Act -----
            val result = runCatching { repository.completeAuthorization(code = "the-code") }

            // ----- Assert -----
            result.exceptionOrNull().shouldBeInstanceOf<OfflineException>()
            storedCredential.shouldBeNull()
            repository.getPendingAuthorizationState().shouldBeNull()
        }
    }
}

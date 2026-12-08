package nl.rhaydus.softcover.core.auth.data.datasource

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.platform.SecureStorage
import nl.rhaydus.softcover.core.auth.data.security.LegacySecureApiKeyStorage
import nl.rhaydus.softcover.core.domain.auth.Credential
import nl.rhaydus.softcover.core.preferences.data.datasource.PlainTextApiKeyLocalDataSource
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.time.Instant

private const val API_KEY = "api_key"
private const val OAUTH_CREDENTIAL = "oauth_credential"

class CredentialLocalDataSourceImplTest {
    private lateinit var plainTextApiKeyLocalDataSource: PlainTextApiKeyLocalDataSource
    private lateinit var secureStorage: SecureStorage
    private lateinit var legacySecureStorage: LegacySecureApiKeyStorage
    private lateinit var dispatchers: AppDispatchers

    private var storedKey: String? = null
    private var storedOAuthCredential: String? = null

    private val oAuthCredential = Credential.OAuth(
        accessToken = "hc_at_access",
        refreshToken = "hc_rt_refresh",
        expiresAt = Instant.fromEpochSeconds(1_800_000_000),
    )

    @BeforeEach
    fun setUp() {
        plainTextApiKeyLocalDataSource = mockk(relaxed = true)
        storedKey = null
        storedOAuthCredential = null

        secureStorage = mockk(relaxed = true)

        coEvery {
            secureStorage.read(API_KEY)
        } answers {
            storedKey
        }

        coEvery {
            secureStorage.write(
                API_KEY,
                any(),
            )
        } answers {
            storedKey = secondArg()
        }

        coEvery {
            secureStorage.delete(API_KEY)
        } answers {
            storedKey = null
        }

        coEvery {
            secureStorage.read(OAUTH_CREDENTIAL)
        } answers {
            storedOAuthCredential
        }

        coEvery {
            secureStorage.write(
                OAUTH_CREDENTIAL,
                any(),
            )
        } answers {
            storedOAuthCredential = secondArg()
        }

        coEvery {
            secureStorage.delete(OAUTH_CREDENTIAL)
        } answers {
            storedOAuthCredential = null
        }

        legacySecureStorage = mockk(relaxed = true)

        coEvery {
            legacySecureStorage.read()
        } returns null

        val dispatcher = UnconfinedTestDispatcher()

        dispatchers = AppDispatchers(
            main = dispatcher,
            io = dispatcher,
            default = dispatcher,
        )
    }

    private fun stubLegacyKey(apiKey: String) {
        coEvery {
            plainTextApiKeyLocalDataSource.read()
        } returns apiKey
    }

    private fun buildDataSource(
        legacySecureStorage: LegacySecureApiKeyStorage? = this.legacySecureStorage,
    ): CredentialLocalDataSourceImpl = CredentialLocalDataSourceImpl(
        secureStorage = secureStorage,
        plainTextApiKeyLocalDataSource = plainTextApiKeyLocalDataSource,
        dispatchers = dispatchers,
        legacySecureStorage = legacySecureStorage,
    )

    @Nested
    inner class GetCredential {
        @Test
        fun `foundation store already has a key and the plain-text field is non-blank — clears the residue`() = runTest {
            // ----- Arrange -----
            storedKey = "existing-key"
            stubLegacyKey(apiKey = "leftover-plaintext-key")

            // ----- Act -----
            buildDataSource().getCredential()

            // ----- Assert -----
            coVerify(exactly = 1) { plainTextApiKeyLocalDataSource.clear() }
        }

        @Test
        fun `foundation store already has a key and the plain-text field is blank — does not touch the store`() = runTest {
            // ----- Arrange -----
            storedKey = "existing-key"
            stubLegacyKey(apiKey = "")

            // ----- Act -----
            buildDataSource().getCredential()

            // ----- Assert -----
            coVerify(exactly = 0) { plainTextApiKeyLocalDataSource.clear() }
        }

        @Test
        fun `both secure stores are empty and the secure write throws — does not clear the plain-text field`() = runTest {
            // ----- Arrange -----
            coEvery {
                legacySecureStorage.read()
            } returns "legacy-secure-key"

            coEvery {
                secureStorage.write(
                    API_KEY,
                    any(),
                )
            } throws RuntimeException("write failed")

            stubLegacyKey(apiKey = "")

            // ----- Act -----
            buildDataSource().getCredential()

            // ----- Assert -----
            coVerify(exactly = 0) { plainTextApiKeyLocalDataSource.clear() }
        }

        @Test
        fun `clearing the plain-text field throws — the stored key is still returned`() = runTest {
            // ----- Arrange -----
            storedKey = "existing-key"

            coEvery {
                plainTextApiKeyLocalDataSource.read()
            } returns "leftover-plaintext-key"

            coEvery {
                plainTextApiKeyLocalDataSource.clear()
            } throws RuntimeException("disk full")

            // ----- Act -----
            val dataSource = buildDataSource()

            // ----- Assert -----
            dataSource.getCredential() shouldBe Credential.LegacyKey(key = "existing-key")
        }

        @Test
        fun `legacy secure store has a key — moves it to the foundation store and deletes the legacy copy`() = runTest {
            // ----- Arrange -----
            coEvery {
                legacySecureStorage.read()
            } returns "legacy-secure-key"

            // ----- Act -----
            buildDataSource().getCredential()

            // ----- Assert -----
            coVerify(exactly = 1) {
                secureStorage.write(
                    API_KEY,
                    "legacy-secure-key",
                )
            }

            coVerify(exactly = 1) { legacySecureStorage.delete() }
        }

        @Test
        fun `foundation store has a key and the legacy store has another — keeps the foundation key`() = runTest {
            // ----- Arrange -----
            storedKey = "new"

            coEvery {
                legacySecureStorage.read()
            } returns "old"

            // ----- Act -----
            val result = buildDataSource().getCredential()

            // ----- Assert -----
            coVerify(exactly = 0) {
                secureStorage.write(
                    API_KEY,
                    "old",
                )
            }

            result shouldBe Credential.LegacyKey(key = "new")
        }

        @Test
        fun `legacy secure store has a key but the write fails — does not delete the legacy copy`() = runTest {
            // ----- Arrange -----
            coEvery {
                legacySecureStorage.read()
            } returns "legacy-secure-key"

            coEvery {
                secureStorage.write(
                    API_KEY,
                    any(),
                )
            } throws RuntimeException("write failed")

            // ----- Act -----
            buildDataSource().getCredential()

            // ----- Assert -----
            coVerify(exactly = 0) { legacySecureStorage.delete() }
        }

        @Test
        fun `both secure stores are empty — clears the plain-text settings field after writing`() = runTest {
            // ----- Arrange -----
            stubLegacyKey(apiKey = "legacy-plaintext-api-key")

            // ----- Act -----
            buildDataSource().getCredential()

            // ----- Assert -----
            coVerifyOrder {
                secureStorage.write(
                    API_KEY,
                    "legacy-plaintext-api-key",
                )

                plainTextApiKeyLocalDataSource.clear()
            }
        }

        @Test
        fun `both secure stores are empty — returns the migrated key`() = runTest {
            // ----- Arrange -----
            val legacyKey = "legacy-plaintext-api-key"
            stubLegacyKey(apiKey = legacyKey)

            // ----- Act -----
            val dataSource = buildDataSource()

            // ----- Assert -----
            dataSource.getCredential() shouldBe Credential.LegacyKey(key = legacyKey)
        }

        @Test
        fun `skips migration — writes nothing and leaves the data store untouched when legacy key is blank`() = runTest {
            // ----- Arrange -----
            stubLegacyKey(apiKey = "")

            // ----- Act -----
            buildDataSource().getCredential()

            // ----- Assert -----
            coVerify(exactly = 0) {
                secureStorage.write(
                    any(),
                    any(),
                )
            }

            coVerify(exactly = 0) { plainTextApiKeyLocalDataSource.clear() }
        }

        @Test
        fun `legacySecureStorage is null — migrates the plain-text settings key without throwing`() = runTest {
            // ----- Arrange -----
            val legacyKey = "legacy-plaintext-api-key"
            stubLegacyKey(apiKey = legacyKey)

            // ----- Act -----
            val dataSource = buildDataSource(legacySecureStorage = null)

            // ----- Assert -----
            dataSource.getCredential() shouldBe Credential.LegacyKey(key = legacyKey)
        }

        @Test
        fun `legacy secure store read throws — falls through to the plain-text settings leg instead of propagating`() = runTest {
            // ----- Arrange -----
            val legacyKey = "legacy-plaintext-api-key"
            stubLegacyKey(apiKey = legacyKey)

            coEvery {
                legacySecureStorage.read()
            } throws RuntimeException("keystore unavailable")

            // ----- Act -----
            val dataSource = buildDataSource()

            // ----- Assert -----
            dataSource.getCredential() shouldBe Credential.LegacyKey(key = legacyKey)
        }

        @Test
        fun `nothing to migrate — returns no credential`() = runTest {
            // ----- Arrange -----
            stubLegacyKey(apiKey = "")

            // ----- Act -----
            val dataSource = buildDataSource()

            // ----- Assert -----
            dataSource.getCredential() shouldBe null
        }
    }

    @Nested
    inner class SaveCredential {
        @Test
        fun `non-blank key — returns the new key and persists it in the secure store`() = runTest {
            // ----- Arrange -----
            stubLegacyKey(apiKey = "")
            val dataSource = buildDataSource()
            val newKey = "my-new-api-key"

            // ----- Act -----
            dataSource.saveCredential(credential = Credential.LegacyKey(key = newKey))

            // ----- Assert -----
            storedKey shouldBe newKey

            dataSource.getCredential() shouldBe Credential.LegacyKey(key = newKey)
        }

        @Test
        fun `blank key — returns no credential and removes the key from the secure store`() = runTest {
            // ----- Arrange -----
            stubLegacyKey(apiKey = "")
            val dataSource = buildDataSource()
            dataSource.saveCredential(credential = Credential.LegacyKey(key = "initial-key"))

            // ----- Act -----
            dataSource.saveCredential(credential = Credential.LegacyKey(key = ""))

            // ----- Assert -----
            storedKey.shouldBeNull()

            dataSource.getCredential() shouldBe null
        }

        @Test
        fun `whitespace-only key — is treated as blank and removes the stored key`() = runTest {
            // ----- Arrange -----
            stubLegacyKey(apiKey = "")
            val dataSource = buildDataSource()
            dataSource.saveCredential(credential = Credential.LegacyKey(key = "initial-key"))

            // ----- Act -----
            dataSource.saveCredential(credential = Credential.LegacyKey(key = "   "))

            // ----- Assert -----
            storedKey.shouldBeNull()

            dataSource.getCredential() shouldBe null
        }
    }

    @Nested
    inner class OAuthCredential {
        @Test
        fun `saved OAuth credential — a new instance reads the same credential back`() = runTest {
            // ----- Arrange -----
            stubLegacyKey(apiKey = "")
            buildDataSource().saveCredential(credential = oAuthCredential)

            // ----- Act -----
            val result = buildDataSource().getCredential()

            // ----- Assert -----
            result shouldBe oAuthCredential
        }

        @Test
        fun `saving an OAuth credential over a legacy key — removes the legacy key`() = runTest {
            // ----- Arrange -----
            stubLegacyKey(apiKey = "")
            val dataSource = buildDataSource()
            dataSource.saveCredential(credential = Credential.LegacyKey(key = "legacy-key"))

            // ----- Act -----
            dataSource.saveCredential(credential = oAuthCredential)

            // ----- Assert -----
            storedKey.shouldBeNull()
            dataSource.getCredential() shouldBe oAuthCredential
        }

        @Test
        fun `saving a legacy key over an OAuth credential — removes the OAuth credential`() = runTest {
            // ----- Arrange -----
            stubLegacyKey(apiKey = "")
            val dataSource = buildDataSource()
            dataSource.saveCredential(credential = oAuthCredential)

            // ----- Act -----
            dataSource.saveCredential(credential = Credential.LegacyKey(key = "legacy-key"))

            // ----- Assert -----
            storedOAuthCredential.shouldBeNull()
            dataSource.getCredential() shouldBe Credential.LegacyKey(key = "legacy-key")
        }

        @Test
        fun `stored OAuth credential and a pre-foundation key — keeps the OAuth credential and migrates nothing`() = runTest {
            // ----- Arrange -----
            stubLegacyKey(apiKey = "")
            buildDataSource().saveCredential(credential = oAuthCredential)

            coEvery {
                legacySecureStorage.read()
            } returns "legacy-secure-key"

            // ----- Act -----
            val result = buildDataSource().getCredential()

            // ----- Assert -----
            result shouldBe oAuthCredential
            storedKey.shouldBeNull()
        }

        @Test
        fun `stored OAuth credential and a plain-text leftover — clears the leftover`() = runTest {
            // ----- Arrange -----
            stubLegacyKey(apiKey = "")
            buildDataSource().saveCredential(credential = oAuthCredential)
            stubLegacyKey(apiKey = "leftover-plaintext-key")

            // ----- Act -----
            buildDataSource().getCredential()

            // ----- Assert -----
            coVerify(exactly = 1) { plainTextApiKeyLocalDataSource.clear() }
        }

        @Test
        fun `unreadable stored OAuth credential — returns no credential instead of throwing`() = runTest {
            // ----- Arrange -----
            stubLegacyKey(apiKey = "")
            storedOAuthCredential = "not-json"

            // ----- Act -----
            val result = buildDataSource().getCredential()

            // ----- Assert -----
            result.shouldBeNull()
        }

        @Test
        fun `clear — removes the stored OAuth credential`() = runTest {
            // ----- Arrange -----
            stubLegacyKey(apiKey = "")
            val dataSource = buildDataSource()
            dataSource.saveCredential(credential = oAuthCredential)

            // ----- Act -----
            dataSource.clear()

            // ----- Assert -----
            storedOAuthCredential.shouldBeNull()
            dataSource.getCredential().shouldBeNull()
        }
    }

    @Nested
    inner class Clear {
        @Test
        fun `returns no credential and removes the key from the secure store`() = runTest {
            // ----- Arrange -----
            stubLegacyKey(apiKey = "")
            val dataSource = buildDataSource()
            dataSource.saveCredential(credential = Credential.LegacyKey(key = "active-key"))

            // ----- Act -----
            dataSource.clear()

            // ----- Assert -----
            storedKey.shouldBeNull()

            dataSource.getCredential() shouldBe null
        }
    }
}

package nl.rhaydus.softcover.core.auth.data.datasource

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.common.AppLog
import nl.rhaydus.common.runCatchingCancellable
import nl.rhaydus.platform.SecureStorage
import nl.rhaydus.softcover.core.auth.data.model.OAuthCredentialEntity
import nl.rhaydus.softcover.core.auth.data.security.LegacySecureApiKeyStorage
import nl.rhaydus.softcover.core.domain.auth.Credential
import nl.rhaydus.softcover.core.preferences.data.datasource.PlainTextApiKeyLocalDataSource
import kotlin.concurrent.Volatile
import kotlin.time.Instant

private const val API_KEY = "api_key"
private const val OAUTH_CREDENTIAL = "oauth_credential"

internal interface CredentialLocalDataSource {
    suspend fun getCredential(): Credential?

    /** Saving one kind of credential deletes the other, so at most one is ever stored. */
    suspend fun saveCredential(credential: Credential)

    suspend fun clear()
}

internal class CredentialLocalDataSourceImpl(
    private val secureStorage: SecureStorage,
    private val plainTextApiKeyLocalDataSource: PlainTextApiKeyLocalDataSource,
    private val dispatchers: AppDispatchers,
    // Null where there is nothing to migrate from.
    private val legacySecureStorage: LegacySecureApiKeyStorage? = null,
) : CredentialLocalDataSource {
    private val json = Json { ignoreUnknownKeys = true }
    private val diskMutex = Mutex()

    @Volatile
    private var credential: Credential? = null

    @Volatile
    private var hasLoaded = false

    private suspend fun load() = withContext(dispatchers.io) {
        diskMutex.withLock {
            if (hasLoaded) return@withLock

            val oAuthCredential = readOAuthCredential()

            // With an OAuth credential in place a plain-text key is only a leftover, so it is cleared
            // instead of migrated.
            if (oAuthCredential == null) migrateLegacyKeyIfNeeded() else clearPlainTextApiKey()

            credential = oAuthCredential ?: readSecureKey()?.let { Credential.LegacyKey(key = it) }
            hasLoaded = true
        }
    }

    override suspend fun getCredential(): Credential? {
        if (hasLoaded.not()) load()

        return credential
    }

    override suspend fun saveCredential(credential: Credential) {
        withContext(dispatchers.io) {
            diskMutex.withLock {
                when (credential) {
                    is Credential.LegacyKey -> saveLegacyKey(key = credential.key)
                    is Credential.OAuth -> saveOAuthCredential(credential = credential)
                }

                hasLoaded = true
            }
        }
    }

    override suspend fun clear() {
        withContext(dispatchers.io) {
            diskMutex.withLock {
                clearStoredCredential()

                hasLoaded = true
            }
        }
    }

    private suspend fun saveLegacyKey(key: String) {
        if (key.isBlank()) {
            clearStoredCredential()

            return
        }

        secureStorage.write(
            key = API_KEY,
            value = key,
        )

        credential = Credential.LegacyKey(key = key)

        secureStorage.delete(key = OAUTH_CREDENTIAL)
    }

    private suspend fun saveOAuthCredential(credential: Credential.OAuth) {
        val entity = OAuthCredentialEntity(
            accessToken = credential.accessToken,
            refreshToken = credential.refreshToken,
            expiresAtEpochSeconds = credential.expiresAt.epochSeconds,
        )

        secureStorage.write(
            key = OAUTH_CREDENTIAL,
            value = json.encodeToString(entity),
        )

        this.credential = credential

        secureStorage.delete(key = API_KEY)
    }

    private suspend fun clearStoredCredential() {
        secureStorage.delete(key = API_KEY)
        secureStorage.delete(key = OAUTH_CREDENTIAL)

        credential = null
    }

    /**
     * Carries the API key forward into [SecureStorage] from the pre-foundation secure store, then from the
     * plain-text settings field. Every call is wrapped: this runs inside the first credential read, where
     * a throw would fail that read on every start, and a failed migration should cost a re-login, never a
     * crash loop.
     */
    private suspend fun migrateLegacyKeyIfNeeded() {
        if (readSecureKey() == null) {
            val carried = migrateFromLegacySecureStorage() || migrateFromPlainTextSettings()

            if (carried.not()) return
        }

        // Runs on every start, not only on the launch that migrates: clearing the plain-text field can
        // fail, and short-circuiting on a present secure key would then leave the secret readable on disk
        // forever. Guarded on the secure copy existing, so a failed write never destroys the only copy.
        if (readSecureKey() != null) clearPlainTextApiKey()
    }

    private suspend fun migrateFromLegacySecureStorage(): Boolean {
        val legacyKey = runCatchingCancellable { legacySecureStorage?.read() }
            .onFailure { error ->
                AppLog.e(
                    error,
                    "Failed to read the pre-foundation secure API key",
                )
            }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: return false

        val written = runCatchingCancellable {
            secureStorage.write(
                key = API_KEY,
                value = legacyKey,
            )
        }.onFailure { error ->
            AppLog.e(
                error,
                "Failed to migrate the pre-foundation API key into secure storage",
            )
        }.isSuccess

        if (written) {
            runCatchingCancellable { legacySecureStorage?.delete() }
                .onFailure { error ->
                    AppLog.e(
                        error,
                        "Migrated the API key but failed to remove the pre-foundation copy",
                    )
                }
        }

        return written
    }

    private suspend fun migrateFromPlainTextSettings(): Boolean {
        val legacyKey = readPlainTextApiKey()

        if (legacyKey.isBlank()) return false

        return runCatchingCancellable {
            secureStorage.write(
                key = API_KEY,
                value = legacyKey,
            )
        }.onFailure { error ->
            AppLog.e(
                error,
                "Failed to migrate legacy API key to secure storage",
            )
        }.isSuccess
    }

    /**
     * A terminal read re-throws an upstream failure even in its `firstOrNull()` form (DataStore raises
     * `CorruptionException` on a damaged file): an absent OR unreadable snapshot alike means there is
     * nothing to migrate.
     */
    private suspend fun readPlainTextApiKey(): String = runCatchingCancellable {
        plainTextApiKeyLocalDataSource.read()
    }.onFailure { error ->
        AppLog.e(
            error,
            "Failed to read legacy settings while migrating the API key",
        )
    }.getOrNull().orEmpty()

    private suspend fun clearPlainTextApiKey() {
        if (readPlainTextApiKey().isBlank()) return

        runCatchingCancellable {
            plainTextApiKeyLocalDataSource.clear()
        }.onFailure { error ->
            AppLog.e(
                error,
                "Failed to clear the plain-text API key from settings; will retry on next start",
            )
        }
    }

    private suspend fun readSecureKey(): String? = runCatchingCancellable {
        secureStorage.read(key = API_KEY)
    }.onFailure { error ->
        AppLog.e(
            error,
            "Failed to read the API key from secure storage",
        )
    }.getOrNull()

    private suspend fun readOAuthCredential(): Credential.OAuth? = runCatchingCancellable {
        secureStorage
            .read(key = OAUTH_CREDENTIAL)
            ?.let { json.decodeFromString<OAuthCredentialEntity>(it) }
    }.onFailure { error ->
        AppLog.e(
            error,
            "Failed to read the OAuth credential from secure storage",
        )
    }.getOrNull()?.let { entity ->
        Credential.OAuth(
            accessToken = entity.accessToken,
            refreshToken = entity.refreshToken,
            expiresAt = Instant.fromEpochSeconds(entity.expiresAtEpochSeconds),
        )
    }
}

package nl.rhaydus.softcover.core.auth.data.repository

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import nl.rhaydus.common.AppLog
import nl.rhaydus.common.runCatchingCancellable
import nl.rhaydus.softcover.core.auth.data.datasource.CredentialLocalDataSource
import nl.rhaydus.softcover.core.auth.data.datasource.OAuthRemoteDataSource
import nl.rhaydus.softcover.core.auth.data.datasource.PendingAuthorizationLocalDataSource
import nl.rhaydus.softcover.core.auth.data.model.PendingAuthorizationEntity
import nl.rhaydus.softcover.core.auth.domain.exception.AuthorizationRejectedException
import nl.rhaydus.softcover.core.auth.domain.repository.CredentialRepository
import nl.rhaydus.softcover.core.domain.auth.AuthTokenProvider
import nl.rhaydus.softcover.core.domain.auth.Credential
import nl.rhaydus.softcover.core.domain.auth.CredentialKind
import nl.rhaydus.softcover.core.domain.exception.RetryableSyncException
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

private val REFRESH_MARGIN = 5.minutes

internal class CredentialRepositoryImpl(
    private val credentialLocalDataSource: CredentialLocalDataSource,
    private val oAuthRemoteDataSource: OAuthRemoteDataSource,
    private val pendingAuthorizationLocalDataSource: PendingAuthorizationLocalDataSource,
    private val clock: Clock,
) : CredentialRepository,
    AuthTokenProvider {
    // Hardcover rotates the refresh token on every use, and presenting a used one revokes the whole
    // chain. One lock around read, refresh and save keeps concurrent callers from reusing a token.
    private val mutex = Mutex()

    override suspend fun accessToken(): String? = mutex.withLock {
        when (val credential = credentialLocalDataSource.getCredential()) {
            null -> null
            is Credential.LegacyKey -> credential.key
            is Credential.OAuth -> credential.validAccessToken()
        }
    }

    override suspend fun refreshedAccessToken(rejectedToken: String): String? = mutex.withLock {
        val credential = credentialLocalDataSource.getCredential() as? Credential.OAuth ?: return@withLock null

        if (credential.accessToken != rejectedToken) return@withLock credential.accessToken

        runCatchingCancellable {
            credential.refreshed().accessToken
        }.onFailure { error ->
            AppLog.e(
                error,
                "Failed to refresh the Hardcover access token the API rejected",
            )
        }.getOrElse { error ->
            if (error is RetryableSyncException) throw error

            null
        }
    }

    override suspend fun credentialKind(): CredentialKind? = when (credentialLocalDataSource.getCredential()) {
        null -> null
        is Credential.LegacyKey -> CredentialKind.LEGACY_KEY
        is Credential.OAuth -> CredentialKind.OAUTH
    }

    override suspend fun getCredential(): Credential? = mutex.withLock {
        credentialLocalDataSource.getCredential()
    }

    override suspend fun save(credential: Credential) {
        mutex.withLock {
            credentialLocalDataSource.saveCredential(credential = credential)
        }
    }

    override suspend fun clear() {
        mutex.withLock {
            credentialLocalDataSource.clear()
        }
    }

    override suspend fun revoke() {
        val credential = getCredential() as? Credential.OAuth ?: return

        revoke(credential = credential)
    }

    override suspend fun revoke(credential: Credential.OAuth) {
        oAuthRemoteDataSource.revoke(refreshToken = credential.refreshToken)
    }

    override suspend fun startAuthorization(
        redirectUri: String,
        scopes: List<String>,
    ): String {
        val request = oAuthRemoteDataSource.createAuthorizationRequest(
            redirectUri = redirectUri,
            scopes = scopes,
        )

        val pendingAuthorization = PendingAuthorizationEntity(
            state = request.state,
            codeVerifier = request.codeVerifier,
            redirectUri = redirectUri,
        )

        pendingAuthorizationLocalDataSource.save(pendingAuthorization = pendingAuthorization)

        return request.url
    }

    override suspend fun getPendingAuthorizationState(): String? = pendingAuthorizationLocalDataSource.get()?.state

    override suspend fun completeAuthorization(code: String): Credential.OAuth {
        val pendingAuthorization = pendingAuthorizationLocalDataSource.get()
            ?: throw AuthorizationRejectedException("No sign-in is waiting for an authorization code")

        try {
            return oAuthRemoteDataSource.exchangeCode(
                code = code,
                codeVerifier = pendingAuthorization.codeVerifier,
                redirectUri = pendingAuthorization.redirectUri,
            )
        } finally {
            withContext(NonCancellable) {
                pendingAuthorizationLocalDataSource.clear()
            }
        }
    }

    // A failed refresh deliberately returns the stored token: the API's verdict on it, not a failed
    // refresh that may be transient, decides whether the session is over. Nothing local is deleted here.
    private suspend fun Credential.OAuth.validAccessToken(): String {
        if (clock.now() < expiresAt - REFRESH_MARGIN) return accessToken

        return runCatchingCancellable {
            refreshed().accessToken
        }.onFailure { error ->
            AppLog.e(
                error,
                "Failed to refresh the Hardcover access token",
            )
        }.getOrDefault(accessToken)
    }

    private suspend fun Credential.OAuth.refreshed(): Credential.OAuth = withContext(NonCancellable) {
        val refreshed = oAuthRemoteDataSource.refresh(refreshToken = refreshToken)

        // Saved before the token is handed out: losing the rotated refresh token would end the session.
        credentialLocalDataSource.saveCredential(credential = refreshed)

        refreshed
    }
}

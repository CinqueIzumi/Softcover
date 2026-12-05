package nl.rhaydus.softcover.core.auth.domain.repository

import nl.rhaydus.softcover.core.domain.auth.Credential

interface CredentialRepository {
    suspend fun getCredential(): Credential?

    suspend fun save(credential: Credential)

    suspend fun clear()

    suspend fun revoke()

    suspend fun revoke(credential: Credential.OAuth)

    suspend fun startAuthorization(
        redirectUri: String,
        scopes: List<String>,
    ): String

    suspend fun getPendingAuthorizationState(): String?

    suspend fun completeAuthorization(code: String): Credential.OAuth
}

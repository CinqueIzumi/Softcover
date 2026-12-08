package nl.rhaydus.softcover.core.domain.auth

import kotlin.time.Instant

sealed interface Credential {
    data class LegacyKey(val key: String) : Credential

    data class OAuth(
        val accessToken: String,
        val refreshToken: String,
        val expiresAt: Instant,
    ) : Credential
}

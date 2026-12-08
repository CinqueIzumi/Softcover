package nl.rhaydus.softcover.core.domain.auth

import nl.rhaydus.softcover.core.domain.exception.RetryableSyncException

interface AuthTokenProvider {
    /** A token fit to send now, refreshed first when it is about to expire; null when signed out. */
    suspend fun accessToken(): String?

    /**
     * A token newer than [rejectedToken], which the API refused, refreshing first when none exists yet.
     * Null when there is nothing newer to offer: a legacy key, signed out, or Hardcover rejected the refresh.
     *
     * @throws RetryableSyncException when the refresh could not reach Hardcover, so the session may still be valid.
     */
    suspend fun refreshedAccessToken(rejectedToken: String): String?

    /** The kind of the stored credential; null when signed out. */
    suspend fun credentialKind(): CredentialKind?
}

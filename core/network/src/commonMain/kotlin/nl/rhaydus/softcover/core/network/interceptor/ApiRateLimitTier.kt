package nl.rhaydus.softcover.core.network.interceptor

import nl.rhaydus.softcover.core.domain.auth.CredentialKind

/** The rate the API's budget refills at: the published per-minute limit is 60 on every plan. */
internal const val API_REFILL_TOKENS_PER_SECOND = 1.0

/**
 * The burst size of the rate-limit bucket the API grants a credential. Modelled as a tier so the
 * *reason* a size is what it is stays attached to it: the numbers mirror limits the server enforces,
 * and guessing them high means requests are refused rather than delayed. It is the ceiling only until
 * a response reports the server's own limit.
 */
internal enum class ApiRateLimitTier(
    val bucketSize: Int,
) {
    /** The legacy API key, which the API caps at a burst of 5. Also assumed when signed out. */
    LEGACY_JWT(bucketSize = 5),

    /** The Hardcover Free plan, which OAuth credentials get: a burst of 10. */
    FREE(bucketSize = 10),
    ;

    companion object {
        fun of(credentialKind: CredentialKind?): ApiRateLimitTier = when (credentialKind) {
            CredentialKind.OAUTH -> FREE
            CredentialKind.LEGACY_KEY, null -> LEGACY_JWT
        }
    }
}

package nl.rhaydus.softcover.core.auth.data.model

import kotlinx.serialization.Serializable

/**
 * A started sign-in awaiting its redirect. Kept in secure storage rather than memory so the sign-in
 * survives the process dying while the browser is open.
 */
@Serializable
internal data class PendingAuthorizationEntity(
    val state: String,
    val codeVerifier: String,
    val redirectUri: String,
)

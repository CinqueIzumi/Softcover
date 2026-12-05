package nl.rhaydus.softcover.core.auth.data.model

import kotlinx.serialization.Serializable

/**
 * The whole OAuth credential as one JSON value, so access and refresh token are written in a single
 * secure-storage write and can never be stored out of step.
 */
@Serializable
internal data class OAuthCredentialEntity(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSeconds: Long,
)

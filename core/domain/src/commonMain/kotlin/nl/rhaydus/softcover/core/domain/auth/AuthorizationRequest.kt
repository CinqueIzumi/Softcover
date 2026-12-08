package nl.rhaydus.softcover.core.domain.auth

data class AuthorizationRequest(
    val url: String,
    val codeVerifier: String,
    val state: String,
)

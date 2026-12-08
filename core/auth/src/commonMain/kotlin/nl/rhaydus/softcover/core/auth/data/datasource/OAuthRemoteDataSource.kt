package nl.rhaydus.softcover.core.auth.data.datasource

import com.apollographql.apollo.network.http.HttpEngine
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.auth.data.model.OAuthTokenResponse
import nl.rhaydus.softcover.core.domain.auth.AuthorizationRequest
import nl.rhaydus.softcover.core.domain.auth.Credential
import nl.rhaydus.softcover.core.domain.exception.UnexpectedApiException
import nl.rhaydus.softcover.core.network.helper.formUrlEncoded
import nl.rhaydus.softcover.core.network.helper.safePostForm
import okio.ByteString
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid

private const val CLIENT_ID = "c1bf07f5-e30c-4be5-8e9c-55e43db87c73"
private const val AUTHORIZE_URL = "https://hardcover.app/oauth2/authorize"
private const val TOKEN_URL = "https://api.hardcover.app/oauth2/token"
private const val REVOKE_URL = "https://api.hardcover.app/oauth2/revoke"
private const val CODE_VERIFIER_UUID_COUNT = 3

internal interface OAuthRemoteDataSource {
    fun createAuthorizationRequest(
        redirectUri: String,
        scopes: List<String>,
    ): AuthorizationRequest

    suspend fun exchangeCode(
        code: String,
        codeVerifier: String,
        redirectUri: String,
    ): Credential.OAuth

    suspend fun refresh(refreshToken: String): Credential.OAuth

    suspend fun revoke(refreshToken: String)
}

internal class OAuthRemoteDataSourceImpl(
    private val httpEngine: HttpEngine,
    private val appDispatchers: AppDispatchers,
    private val clock: Clock,
) : OAuthRemoteDataSource {
    private val json = Json { ignoreUnknownKeys = true }

    override fun createAuthorizationRequest(
        redirectUri: String,
        scopes: List<String>,
    ): AuthorizationRequest {
        // Three random UUIDs because Uuid.random() is the cryptographically secure source available in
        // common code, and a PKCE verifier needs at least 256 bits of it.
        val codeVerifier = (1..CODE_VERIFIER_UUID_COUNT)
            .flatMap { Uuid.random().toByteArray().asIterable() }
            .toByteArray()
            .toByteString()
            .base64UrlWithoutPadding()

        val state = Uuid.random().toHexString()

        val query = mapOf(
            "response_type" to "code",
            "client_id" to CLIENT_ID,
            "redirect_uri" to redirectUri,
            "state" to state,
            "code_challenge" to codeVerifier.encodeUtf8().sha256().base64UrlWithoutPadding(),
            "code_challenge_method" to "S256",
            "scope" to scopes.joinToString(separator = " "),
        ).formUrlEncoded()

        return AuthorizationRequest(
            url = "$AUTHORIZE_URL?$query",
            codeVerifier = codeVerifier,
            state = state,
        )
    }

    override suspend fun exchangeCode(
        code: String,
        codeVerifier: String,
        redirectUri: String,
    ): Credential.OAuth = requestToken(
        parameters = mapOf(
            "grant_type" to "authorization_code",
            "code" to code,
            "redirect_uri" to redirectUri,
            "code_verifier" to codeVerifier,
            "client_id" to CLIENT_ID,
        ),
    )

    override suspend fun refresh(refreshToken: String): Credential.OAuth = requestToken(
        parameters = mapOf(
            "grant_type" to "refresh_token",
            "refresh_token" to refreshToken,
            "client_id" to CLIENT_ID,
        ),
    )

    override suspend fun revoke(refreshToken: String) {
        withContext(appDispatchers.io) {
            httpEngine.safePostForm(
                url = REVOKE_URL,
                parameters = mapOf(
                    "token" to refreshToken,
                    "token_type_hint" to "refresh_token",
                    "client_id" to CLIENT_ID,
                ),
            )
        }
    }

    private suspend fun requestToken(parameters: Map<String, String>): Credential.OAuth {
        val body = withContext(appDispatchers.io) {
            httpEngine.safePostForm(
                url = TOKEN_URL,
                parameters = parameters,
            )
        }

        val requestedAt = clock.now()

        val response = try {
            json.decodeFromString<OAuthTokenResponse>(body)
        } catch (exception: SerializationException) {
            throw UnexpectedApiException(
                "Hardcover returned an unreadable token response",
                exception,
            )
        }

        return Credential.OAuth(
            accessToken = response.accessToken,
            refreshToken = response.refreshToken,
            expiresAt = requestedAt + response.expiresInSeconds.seconds,
        )
    }
}

private fun ByteString.base64UrlWithoutPadding(): String = base64Url().trimEnd('=')

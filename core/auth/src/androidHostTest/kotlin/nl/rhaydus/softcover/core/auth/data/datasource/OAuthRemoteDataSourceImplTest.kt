package nl.rhaydus.softcover.core.auth.data.datasource

import com.apollographql.apollo.api.http.HttpMethod
import com.apollographql.apollo.api.http.HttpRequest
import com.apollographql.apollo.api.http.HttpResponse
import com.apollographql.apollo.network.http.HttpEngine
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldStartWith
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.platform.NetworkAvailability
import nl.rhaydus.softcover.core.domain.auth.Credential
import nl.rhaydus.softcover.core.domain.exception.UnexpectedApiException
import okio.Buffer
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.net.URLDecoder
import java.security.MessageDigest
import java.util.Base64
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val CLIENT_ID = "c1bf07f5-e30c-4be5-8e9c-55e43db87c73"
private const val REDIRECT_URI = "softcover://oauth/callback"

private const val TOKEN_RESPONSE = """
    {
      "access_token": "hc_at_access",
      "refresh_token": "hc_rt_refresh",
      "token_type": "Bearer",
      "expires_in": 604800
    }
"""

class OAuthRemoteDataSourceImplTest {
    private class FakeHttpEngine : HttpEngine {
        var lastRequest: HttpRequest? = null
            private set
        var lastBody: String? = null
            private set
        var responseToReturn: HttpResponse? = null

        override suspend fun execute(request: HttpRequest): HttpResponse {
            lastRequest = request

            lastBody = request.body?.let { body ->
                val buffer = Buffer()
                body.writeTo(buffer)
                buffer.readUtf8()
            }

            return responseToReturn
                ?: error("FakeHttpEngine.execute called with no response configured")
        }
    }

    private lateinit var engine: FakeHttpEngine
    private lateinit var clock: Clock
    private lateinit var dataSource: OAuthRemoteDataSourceImpl

    private val now = Instant.fromEpochSeconds(1_800_000_000)

    @BeforeEach
    fun setUp() {
        engine = FakeHttpEngine()
        clock = mockk()

        every {
            clock.now()
        } returns now

        mockkObject(NetworkAvailability)

        every {
            NetworkAvailability.isOnline()
        } returns true

        val dispatcher = UnconfinedTestDispatcher()

        val dispatchers = AppDispatchers(
            main = dispatcher,
            io = dispatcher,
            default = dispatcher,
        )

        dataSource = OAuthRemoteDataSourceImpl(
            httpEngine = engine,
            appDispatchers = dispatchers,
            clock = clock,
        )
    }

    private fun respondWith(body: String) {
        engine.responseToReturn = HttpResponse.Builder(200)
            .body(Buffer().writeUtf8(body))
            .build()
    }

    private fun parameters(encoded: String): Map<String, String> = encoded
        .split("&")
        .associate { pair ->
            val name = pair.substringBefore("=")
            val value = pair.substringAfter("=")

            name to URLDecoder.decode(
                value,
                Charsets.UTF_8,
            )
        }

    @Nested
    inner class CreateAuthorizationRequest {
        @Test
        fun `code challenge is the unpadded base64url SHA-256 of the code verifier`() {
            // ----- Arrange -----
            val encoder = Base64.getUrlEncoder().withoutPadding()

            // ----- Act -----
            val request = dataSource.createAuthorizationRequest(
                redirectUri = REDIRECT_URI,
                scopes = listOf("read:library"),
            )

            // ----- Assert -----
            val digest = MessageDigest
                .getInstance("SHA-256")
                .digest(request.codeVerifier.toByteArray(Charsets.US_ASCII))

            val query = parameters(encoded = request.url.substringAfter("?"))

            query["code_challenge"] shouldBe encoder.encodeToString(digest)
        }

        @Test
        fun `url points at Hardcover's authorize page and carries every authorize parameter`() {
            // ----- Arrange -----
            val scopes = listOf(
                "read:library",
                "offline_access",
            )

            // ----- Act -----
            val request = dataSource.createAuthorizationRequest(
                redirectUri = REDIRECT_URI,
                scopes = scopes,
            )

            // ----- Assert -----
            request.url shouldStartWith "https://hardcover.app/oauth2/authorize?"

            val query = parameters(encoded = request.url.substringAfter("?"))

            query - "code_challenge" shouldBe mapOf(
                "response_type" to "code",
                "client_id" to CLIENT_ID,
                "redirect_uri" to REDIRECT_URI,
                "state" to request.state,
                "code_challenge_method" to "S256",
                "scope" to "read:library offline_access",
            )
        }

        @Test
        fun `code verifier is long enough to carry 256 bits and uses only URL-safe characters`() {
            // ----- Arrange -----
            val scopes = emptyList<String>()

            // ----- Act -----
            val request = dataSource.createAuthorizationRequest(
                redirectUri = REDIRECT_URI,
                scopes = scopes,
            )

            // ----- Assert -----
            request.codeVerifier.length shouldBeGreaterThanOrEqual 43
            request.codeVerifier.all { it.isLetterOrDigit() || it in "-_" } shouldBe true
        }

        @Test
        fun `two requests — differ in code verifier and state`() {
            // ----- Arrange -----
            val scopes = emptyList<String>()

            // ----- Act -----
            val first = dataSource.createAuthorizationRequest(
                redirectUri = REDIRECT_URI,
                scopes = scopes,
            )

            val second = dataSource.createAuthorizationRequest(
                redirectUri = REDIRECT_URI,
                scopes = scopes,
            )

            // ----- Assert -----
            first.codeVerifier shouldNotBe second.codeVerifier
            first.state shouldNotBe second.state
        }
    }

    @Nested
    inner class ExchangeCode {
        @Test
        fun `posts the authorization code grant as a form to the token endpoint`() = runTest {
            // ----- Arrange -----
            respondWith(body = TOKEN_RESPONSE)

            // ----- Act -----
            dataSource.exchangeCode(
                code = "the-code",
                codeVerifier = "the-verifier",
                redirectUri = REDIRECT_URI,
            )

            // ----- Assert -----
            engine.lastRequest?.method shouldBe HttpMethod.Post
            engine.lastRequest?.url shouldBe "https://api.hardcover.app/oauth2/token"
            engine.lastRequest?.body?.contentType shouldBe "application/x-www-form-urlencoded"

            parameters(encoded = engine.lastBody.orEmpty()) shouldBe mapOf(
                "grant_type" to "authorization_code",
                "code" to "the-code",
                "redirect_uri" to REDIRECT_URI,
                "code_verifier" to "the-verifier",
                "client_id" to CLIENT_ID,
            )
        }

        @Test
        fun `token response — becomes a credential that expires expires_in seconds from now`() = runTest {
            // ----- Arrange -----
            respondWith(body = TOKEN_RESPONSE)

            // ----- Act -----
            val result = dataSource.exchangeCode(
                code = "the-code",
                codeVerifier = "the-verifier",
                redirectUri = REDIRECT_URI,
            )

            // ----- Assert -----
            result shouldBe Credential.OAuth(
                accessToken = "hc_at_access",
                refreshToken = "hc_rt_refresh",
                expiresAt = now + 604_800.seconds,
            )
        }

        @Test
        fun `response without tokens — throws UnexpectedApiException`() = runTest {
            // ----- Arrange -----
            respondWith(body = """{"error":"invalid_grant"}""")

            // ----- Act & Assert -----
            shouldThrow<UnexpectedApiException> {
                dataSource.exchangeCode(
                    code = "the-code",
                    codeVerifier = "the-verifier",
                    redirectUri = REDIRECT_URI,
                )
            }
        }
    }

    @Nested
    inner class Refresh {
        @Test
        fun `posts the refresh token grant as a form to the token endpoint`() = runTest {
            // ----- Arrange -----
            respondWith(body = TOKEN_RESPONSE)

            // ----- Act -----
            dataSource.refresh(refreshToken = "hc_rt_old")

            // ----- Assert -----
            engine.lastRequest?.url shouldBe "https://api.hardcover.app/oauth2/token"

            parameters(encoded = engine.lastBody.orEmpty()) shouldBe mapOf(
                "grant_type" to "refresh_token",
                "refresh_token" to "hc_rt_old",
                "client_id" to CLIENT_ID,
            )
        }

        @Test
        fun `token response — returns the rotated credential`() = runTest {
            // ----- Arrange -----
            respondWith(body = TOKEN_RESPONSE)

            // ----- Act -----
            val result = dataSource.refresh(refreshToken = "hc_rt_old")

            // ----- Assert -----
            result shouldBe Credential.OAuth(
                accessToken = "hc_at_access",
                refreshToken = "hc_rt_refresh",
                expiresAt = now + 604_800.seconds,
            )
        }

        @Test
        fun `body that is not JSON — throws UnexpectedApiException`() = runTest {
            // ----- Arrange -----
            respondWith(body = "<html>Bad gateway</html>")

            // ----- Act & Assert -----
            shouldThrow<UnexpectedApiException> {
                dataSource.refresh(refreshToken = "hc_rt_old")
            }
        }
    }

    @Nested
    inner class Revoke {
        @Test
        fun `posts the refresh token to the revoke endpoint`() = runTest {
            // ----- Arrange -----
            engine.responseToReturn = HttpResponse.Builder(200).build()

            // ----- Act -----
            dataSource.revoke(refreshToken = "hc_rt_old")

            // ----- Assert -----
            engine.lastRequest?.url shouldBe "https://api.hardcover.app/oauth2/revoke"

            parameters(encoded = engine.lastBody.orEmpty()) shouldBe mapOf(
                "token" to "hc_rt_old",
                "token_type_hint" to "refresh_token",
                "client_id" to CLIENT_ID,
            )
        }
    }
}

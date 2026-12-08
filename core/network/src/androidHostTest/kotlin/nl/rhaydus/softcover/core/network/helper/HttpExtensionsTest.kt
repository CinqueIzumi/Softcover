package nl.rhaydus.softcover.core.network.helper

import com.apollographql.apollo.api.http.HttpMethod
import com.apollographql.apollo.api.http.HttpRequest
import com.apollographql.apollo.api.http.HttpResponse
import com.apollographql.apollo.exception.ApolloNetworkException
import com.apollographql.apollo.network.http.HttpEngine
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockkObject
import kotlinx.coroutines.test.runTest
import nl.rhaydus.platform.NetworkAvailability
import nl.rhaydus.softcover.core.domain.exception.OfflineException
import nl.rhaydus.softcover.core.domain.exception.ServerUnavailableException
import nl.rhaydus.softcover.core.domain.exception.UnexpectedApiException
import okio.Buffer
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.coroutines.cancellation.CancellationException

private const val TEST_URL = "https://example.test/resource"

class HttpExtensionsTest {
    private class FakeHttpEngine : HttpEngine {
        var executeCallCount = 0
            private set
        var lastRequest: HttpRequest? = null
            private set
        var responseToReturn: HttpResponse? = null
        var exceptionToThrow: Throwable? = null

        override suspend fun execute(request: HttpRequest): HttpResponse {
            executeCallCount++
            lastRequest = request

            exceptionToThrow?.let { throw it }

            return responseToReturn
                ?: error("FakeHttpEngine.execute called with no response or exception configured")
        }
    }

    private lateinit var engine: FakeHttpEngine

    @BeforeEach
    fun setUp() {
        engine = FakeHttpEngine()

        mockkObject(NetworkAvailability)

        every {
            NetworkAvailability.isOnline()
        } returns true
    }

    private fun responseWithBody(
        statusCode: Int,
        body: String,
    ): HttpResponse =
        HttpResponse.Builder(statusCode)
            .body(Buffer().writeUtf8(body))
            .build()

    private fun responseWithoutBody(statusCode: Int): HttpResponse = HttpResponse.Builder(statusCode).build()

    @Nested
    inner class Offline {
        @Test
        fun `device offline — throws OfflineException without touching the engine`() = runTest {
            // ----- Arrange -----
            every {
                NetworkAvailability.isOnline()
            } returns false

            // ----- Act & Assert -----
            shouldThrow<OfflineException> {
                engine.safeGetText(TEST_URL)
            }

            engine.executeCallCount shouldBe 0
        }
    }

    @Nested
    inner class SuccessfulResponse {
        @Test
        fun `2xx response returns the body text`() = runTest {
            // ----- Arrange -----
            engine.responseToReturn = responseWithBody(
                200,
                "hello world",
            )

            // ----- Act -----
            val result = engine.safeGetText(TEST_URL)

            // ----- Assert -----
            result shouldBe "hello world"
        }
    }

    @Nested
    inner class TransientFailureStatuses {
        @Test
        fun `HTTP 500 throws ServerUnavailableException`() = runTest {
            // ----- Arrange -----
            engine.responseToReturn = responseWithoutBody(500)

            // ----- Act & Assert -----
            shouldThrow<ServerUnavailableException> {
                engine.safeGetText(TEST_URL)
            }
        }

        @Test
        fun `HTTP 408 throws ServerUnavailableException`() = runTest {
            // ----- Arrange -----
            engine.responseToReturn = responseWithoutBody(408)

            // ----- Act & Assert -----
            shouldThrow<ServerUnavailableException> {
                engine.safeGetText(TEST_URL)
            }
        }

        @Test
        fun `HTTP 429 throws ServerUnavailableException`() = runTest {
            // ----- Arrange -----
            engine.responseToReturn = responseWithoutBody(429)

            // ----- Act & Assert -----
            shouldThrow<ServerUnavailableException> {
                engine.safeGetText(TEST_URL)
            }
        }
    }

    @Nested
    inner class NonTransientFailureStatuses {
        @Test
        fun `HTTP 404 throws UnexpectedApiException`() = runTest {
            // ----- Arrange -----
            engine.responseToReturn = responseWithoutBody(404)

            // ----- Act & Assert -----
            shouldThrow<UnexpectedApiException> {
                engine.safeGetText(TEST_URL)
            }
        }
    }

    @Nested
    inner class NullBody {
        @Test
        fun `2xx response with a null body throws UnexpectedApiException`() = runTest {
            // ----- Arrange -----
            engine.responseToReturn = responseWithoutBody(200)

            // ----- Act & Assert -----
            shouldThrow<UnexpectedApiException> {
                engine.safeGetText(TEST_URL)
            }
        }
    }

    @Nested
    inner class TransportFailureMapping {
        @Test
        fun `ApolloNetworkException with device offline — throws OfflineException`() = runTest {
            // ----- Arrange -----
            // First call is the pre-check (online, so the engine gets invoked); the second call is the
            // exception-mapping check once the engine's own network access has failed.
            every {
                NetworkAvailability.isOnline()
            } returnsMany listOf(true, false)

            engine.exceptionToThrow = ApolloNetworkException(message = "connection failed")

            // ----- Act & Assert -----
            shouldThrow<OfflineException> {
                engine.safeGetText(TEST_URL)
            }
        }

        @Test
        fun `ApolloNetworkException with device online — throws ServerUnavailableException`() = runTest {
            // ----- Arrange -----
            engine.exceptionToThrow = ApolloNetworkException(message = "connection failed")

            // ----- Act & Assert -----
            shouldThrow<ServerUnavailableException> {
                engine.safeGetText(TEST_URL)
            }
        }
    }

    @Nested
    inner class Cancellation {
        @Test
        fun `CancellationException from the engine propagates untouched`() = runTest {
            // ----- Arrange -----
            engine.exceptionToThrow = CancellationException("cancelled")

            // ----- Act & Assert -----
            val exception = shouldThrow<CancellationException> {
                engine.safeGetText(TEST_URL)
            }

            exception.message shouldBe "cancelled"
        }
    }

    @Nested
    inner class SafePostForm {
        private val parameters = mapOf(
            "grant_type" to "refresh_token",
            "client_id" to "abc",
        )

        @Test
        fun `device offline — throws OfflineException without touching the engine`() = runTest {
            // ----- Arrange -----
            every {
                NetworkAvailability.isOnline()
            } returns false

            // ----- Act & Assert -----
            shouldThrow<OfflineException> {
                engine.safePostForm(
                    url = TEST_URL,
                    parameters = parameters,
                )
            }

            engine.executeCallCount shouldBe 0
        }

        @Test
        fun `sends a POST with the parameters as a form-urlencoded body`() = runTest {
            // ----- Arrange -----
            engine.responseToReturn = responseWithBody(
                200,
                "{}",
            )

            // ----- Act -----
            engine.safePostForm(
                url = TEST_URL,
                parameters = parameters,
            )

            // ----- Assert -----
            val body = Buffer()
            engine.lastRequest?.body?.writeTo(body)

            engine.lastRequest?.method shouldBe HttpMethod.Post
            engine.lastRequest?.url shouldBe TEST_URL
            engine.lastRequest?.body?.contentType shouldBe "application/x-www-form-urlencoded"
            body.readUtf8() shouldBe "grant_type=refresh_token&client_id=abc"
        }

        @Test
        fun `2xx response returns the body text`() = runTest {
            // ----- Arrange -----
            engine.responseToReturn = responseWithBody(
                200,
                "hello world",
            )

            // ----- Act -----
            val result = engine.safePostForm(
                url = TEST_URL,
                parameters = parameters,
            )

            // ----- Assert -----
            result shouldBe "hello world"
        }

        @Test
        fun `2xx response with a null body returns an empty string`() = runTest {
            // ----- Arrange -----
            engine.responseToReturn = responseWithoutBody(200)

            // ----- Act -----
            val result = engine.safePostForm(
                url = TEST_URL,
                parameters = parameters,
            )

            // ----- Assert -----
            result shouldBe ""
        }

        @Test
        fun `HTTP 400 throws UnexpectedApiException`() = runTest {
            // ----- Arrange -----
            engine.responseToReturn = responseWithoutBody(400)

            // ----- Act & Assert -----
            shouldThrow<UnexpectedApiException> {
                engine.safePostForm(
                    url = TEST_URL,
                    parameters = parameters,
                )
            }
        }

        @Test
        fun `HTTP 503 throws ServerUnavailableException`() = runTest {
            // ----- Arrange -----
            engine.responseToReturn = responseWithoutBody(503)

            // ----- Act & Assert -----
            shouldThrow<ServerUnavailableException> {
                engine.safePostForm(
                    url = TEST_URL,
                    parameters = parameters,
                )
            }
        }
    }

    @Nested
    inner class FormUrlEncoded {
        @Test
        fun `unreserved characters stay as they are`() {
            // ----- Arrange -----
            val parameters = mapOf("name" to "Az09-._~")

            // ----- Act -----
            val result = parameters.formUrlEncoded()

            // ----- Assert -----
            result shouldBe "name=Az09-._~"
        }

        @Test
        fun `reserved characters and spaces are percent-encoded`() {
            // ----- Arrange -----
            val parameters = mapOf("redirect_uri" to "softcover://oauth/callback?a=b&c d+e")

            // ----- Act -----
            val result = parameters.formUrlEncoded()

            // ----- Assert -----
            result shouldBe "redirect_uri=softcover%3A%2F%2Foauth%2Fcallback%3Fa%3Db%26c%20d%2Be"
        }

        @Test
        fun `non-ASCII characters are encoded as their UTF-8 bytes`() {
            // ----- Arrange -----
            val parameters = mapOf("q" to "é")

            // ----- Act -----
            val result = parameters.formUrlEncoded()

            // ----- Assert -----
            result shouldBe "q=%C3%A9"
        }

        @Test
        fun `pairs are joined with an ampersand in insertion order`() {
            // ----- Arrange -----
            val parameters = mapOf(
                "b" to "2",
                "a" to "1",
            )

            // ----- Act -----
            val result = parameters.formUrlEncoded()

            // ----- Assert -----
            result shouldBe "b=2&a=1"
        }

        @Test
        fun `empty map gives an empty string`() {
            // ----- Arrange -----
            val parameters = emptyMap<String, String>()

            // ----- Act -----
            val result = parameters.formUrlEncoded()

            // ----- Assert -----
            result shouldBe ""
        }
    }

    @Nested
    inner class QueryParameters {
        @Test
        fun `percent-encoded values are decoded`() {
            // ----- Arrange -----
            val url = "softcover://oauth/callback?code=a%2Fb&iss=https%3A%2F%2Fapi.hardcover.app"

            // ----- Act -----
            val result = url.queryParameters()

            // ----- Assert -----
            result shouldBe mapOf(
                "code" to "a/b",
                "iss" to "https://api.hardcover.app",
            )
        }

        @Test
        fun `multi-byte escapes and plus signs are decoded`() {
            // ----- Arrange -----
            val url = "http://127.0.0.1/callback?q=caf%C3%A9+au+lait"

            // ----- Act -----
            val result = url.queryParameters()

            // ----- Assert -----
            result shouldBe mapOf("q" to "café au lait")
        }

        @Test
        fun `fragment is not part of the last value`() {
            // ----- Arrange -----
            val url = "softcover://oauth/callback?state=abc#_"

            // ----- Act -----
            val result = url.queryParameters()

            // ----- Assert -----
            result shouldBe mapOf("state" to "abc")
        }

        @Test
        fun `malformed escape is kept as written`() {
            // ----- Arrange -----
            val url = "softcover://oauth/callback?state=50%&code=%zz"

            // ----- Act -----
            val result = url.queryParameters()

            // ----- Assert -----
            result shouldBe mapOf(
                "state" to "50%",
                "code" to "%zz",
            )
        }

        @Test
        fun `URL without a query gives an empty map`() {
            // ----- Arrange -----
            val url = "softcover://oauth/callback"

            // ----- Act -----
            val result = url.queryParameters()

            // ----- Assert -----
            result shouldBe emptyMap()
        }
    }
}

package nl.rhaydus.softcover.core.network.interceptor

import com.apollographql.apollo.api.ApolloRequest
import com.apollographql.apollo.api.ApolloResponse
import com.apollographql.apollo.exception.ApolloHttpException
import com.apollographql.apollo.exception.ApolloNetworkException
import com.apollographql.apollo.interceptor.ApolloInterceptorChain
import com.benasher44.uuid.uuid4
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.GetUserBookListsQuery
import nl.rhaydus.softcover.core.domain.auth.AuthTokenProvider
import nl.rhaydus.softcover.core.domain.exception.OfflineException
import okio.Buffer
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class AuthInterceptorTest {
    private lateinit var authTokenProvider: AuthTokenProvider
    private lateinit var chain: ApolloInterceptorChain

    // Real ApolloRequest built from a concrete generated operation — newBuilder() works without mocking.
    private val baseRequest: ApolloRequest<GetUserBookListsQuery.Data> = ApolloRequest.Builder(
        GetUserBookListsQuery(
            limit = 1,
            offset = 0,
        ),
    ).build()

    @BeforeEach
    fun setUp() {
        authTokenProvider = mockk()
        chain = mockk()

        every {
            chain.proceed(any<ApolloRequest<GetUserBookListsQuery.Data>>())
        } returns emptyFlow()
    }

    private fun buildInterceptor(token: String?): AuthInterceptor {
        coEvery {
            authTokenProvider.accessToken()
        } returns token

        return AuthInterceptor(authTokenProvider = authTokenProvider)
    }

    private fun httpErrorResponse(statusCode: Int): ApolloResponse<GetUserBookListsQuery.Data> {
        val exception = ApolloHttpException(
            statusCode = statusCode,
            headers = emptyList(),
            body = Buffer(),
            message = "HTTP $statusCode",
        )

        return ApolloResponse.Builder(
            operation = baseRequest.operation,
            requestUuid = uuid4(),
        ).exception(exception).build()
    }

    private fun ApolloRequest<GetUserBookListsQuery.Data>.bearer(): String? =
        httpHeaders?.firstOrNull { it.name == "Authorization" }?.value

    @Nested
    inner class Intercept {
        @Test
        fun `HTTP 401 and the provider refreshes the token — retries with the new token and emits its response`() = runTest {
            // ----- Arrange -----
            val interceptor = buildInterceptor("hc_at_old")
            val unauthorized = httpErrorResponse(statusCode = 401)
            val retried = httpErrorResponse(statusCode = 500)
            val sentRequests = mutableListOf<ApolloRequest<GetUserBookListsQuery.Data>>()

            coEvery {
                authTokenProvider.refreshedAccessToken(rejectedToken = "hc_at_old")
            } returns "hc_at_new"

            every {
                chain.proceed(capture(sentRequests))
            } returnsMany listOf(
                flowOf(unauthorized),
                flowOf(retried),
            )

            // ----- Act -----
            val responses = interceptor.intercept(
                baseRequest,
                chain,
            ).toList()

            // ----- Assert -----
            responses shouldBe listOf(retried)

            sentRequests.map { it.bearer() } shouldBe listOf(
                "Bearer hc_at_old",
                "Bearer hc_at_new",
            )
        }

        @Test
        fun `HTTP 401 again after the retry — emits it without refreshing a second time`() = runTest {
            // ----- Arrange -----
            val interceptor = buildInterceptor("hc_at_old")
            val unauthorizedAgain = httpErrorResponse(statusCode = 401)

            coEvery {
                authTokenProvider.refreshedAccessToken(rejectedToken = any())
            } returns "hc_at_new"

            every {
                chain.proceed(any<ApolloRequest<GetUserBookListsQuery.Data>>())
            } returnsMany listOf(
                flowOf(httpErrorResponse(statusCode = 401)),
                flowOf(unauthorizedAgain),
            )

            // ----- Act -----
            val responses = interceptor.intercept(
                baseRequest,
                chain,
            ).toList()

            // ----- Assert -----
            responses shouldBe listOf(unauthorizedAgain)
            coVerify(exactly = 1) { authTokenProvider.refreshedAccessToken(rejectedToken = any()) }
        }

        @Test
        fun `HTTP 401 and the provider has no newer token — emits the 401 without retrying`() = runTest {
            // ----- Arrange -----
            val interceptor = buildInterceptor("legacy-key")
            val unauthorized = httpErrorResponse(statusCode = 401)
            val sentRequests = mutableListOf<ApolloRequest<GetUserBookListsQuery.Data>>()

            coEvery {
                authTokenProvider.refreshedAccessToken(rejectedToken = "legacy-key")
            } returns null

            every {
                chain.proceed(capture(sentRequests))
            } returns flowOf(unauthorized)

            // ----- Act -----
            val responses = interceptor.intercept(
                baseRequest,
                chain,
            ).toList()

            // ----- Assert -----
            responses shouldBe listOf(unauthorized)
            sentRequests.size shouldBe 1
        }

        @Test
        fun `HTTP 401 and the refresh cannot reach Hardcover — emits a network failure instead of the 401`() = runTest {
            // ----- Arrange -----
            val interceptor = buildInterceptor("hc_at_old")

            coEvery {
                authTokenProvider.refreshedAccessToken(rejectedToken = "hc_at_old")
            } throws OfflineException()

            every {
                chain.proceed(any<ApolloRequest<GetUserBookListsQuery.Data>>())
            } returns flowOf(httpErrorResponse(statusCode = 401))

            // ----- Act -----
            val responses = interceptor.intercept(
                baseRequest,
                chain,
            ).toList()

            // ----- Assert -----
            responses.single().exception.shouldBeInstanceOf<ApolloNetworkException>()
        }

        @Test
        fun `HTTP 403 — emits it without refreshing the token`() = runTest {
            // ----- Arrange -----
            val interceptor = buildInterceptor("hc_at_old")
            val forbidden = httpErrorResponse(statusCode = 403)

            every {
                chain.proceed(any<ApolloRequest<GetUserBookListsQuery.Data>>())
            } returns flowOf(forbidden)

            // ----- Act -----
            val responses = interceptor.intercept(
                baseRequest,
                chain,
            ).toList()

            // ----- Assert -----
            responses shouldBe listOf(forbidden)
            coVerify(exactly = 0) { authTokenProvider.refreshedAccessToken(rejectedToken = any()) }
        }

        @Test
        fun `request that carries its own token — is forwarded as it is, and a 401 is not refreshed`() = runTest {
            // ----- Arrange -----
            val interceptor = buildInterceptor("stored-token")
            val unauthorized = httpErrorResponse(statusCode = 401)
            val capturedRequest = slot<ApolloRequest<GetUserBookListsQuery.Data>>()

            val request = baseRequest
                .newBuilder()
                .addHttpHeader(
                    "Authorization",
                    "Bearer unsaved-token",
                )
                .build()

            every {
                chain.proceed(capture(capturedRequest))
            } returns flowOf(unauthorized)

            // ----- Act -----
            val responses = interceptor.intercept(
                request,
                chain,
            ).toList()

            // ----- Assert -----
            responses shouldBe listOf(unauthorized)

            capturedRequest.captured.httpHeaders
                ?.filter { it.name == "Authorization" }
                ?.map { it.value } shouldBe listOf("Bearer unsaved-token")

            coVerify(exactly = 0) { authTokenProvider.accessToken() }
            coVerify(exactly = 0) { authTokenProvider.refreshedAccessToken(rejectedToken = any()) }
        }

        @Test
        fun `adds Authorization Bearer header when the provider returns a non-blank token`() = runTest {
            // ----- Arrange -----
            val interceptor = buildInterceptor("my-secret-key")
            val capturedRequest = slot<ApolloRequest<GetUserBookListsQuery.Data>>()

            every {
                chain.proceed(capture(capturedRequest))
            } returns emptyFlow()

            // ----- Act -----
            interceptor.intercept(
                baseRequest,
                chain,
            ).collect {}

            // ----- Assert -----
            val authHeader = capturedRequest.captured.httpHeaders
                ?.firstOrNull { it.name == "Authorization" }

            authHeader?.value shouldBe "Bearer my-secret-key"
        }

        @Test
        fun `forwards request unchanged when the provider returns null`() = runTest {
            // ----- Arrange -----
            val interceptor = buildInterceptor(null)
            val capturedRequest = slot<ApolloRequest<GetUserBookListsQuery.Data>>()

            every {
                chain.proceed(capture(capturedRequest))
            } returns emptyFlow()

            // ----- Act -----
            interceptor.intercept(
                baseRequest,
                chain,
            ).collect {}

            // ----- Assert -----
            val authHeader = capturedRequest.captured.httpHeaders
                ?.firstOrNull { it.name == "Authorization" }

            authHeader shouldBe null
        }

        @Test
        fun `forwards request unchanged when the provider returns a blank string`() = runTest {
            // ----- Arrange -----
            val interceptor = buildInterceptor("   ")
            val capturedRequest = slot<ApolloRequest<GetUserBookListsQuery.Data>>()

            every {
                chain.proceed(capture(capturedRequest))
            } returns emptyFlow()

            // ----- Act -----
            interceptor.intercept(
                baseRequest,
                chain,
            ).collect {}

            // ----- Assert -----
            val authHeader = capturedRequest.captured.httpHeaders
                ?.firstOrNull { it.name == "Authorization" }

            authHeader shouldBe null
        }

        @Test
        fun `treats empty string as blank and forwards request unchanged`() = runTest {
            // ----- Arrange -----
            val interceptor = buildInterceptor("")
            val capturedRequest = slot<ApolloRequest<GetUserBookListsQuery.Data>>()

            every {
                chain.proceed(capture(capturedRequest))
            } returns emptyFlow()

            // ----- Act -----
            interceptor.intercept(
                baseRequest,
                chain,
            ).collect {}

            // ----- Assert -----
            val authHeader = capturedRequest.captured.httpHeaders
                ?.firstOrNull { it.name == "Authorization" }

            authHeader shouldBe null
        }
    }

    @Nested
    inner class FreshTokenRead {
        @Test
        fun `reads token fresh on every request — token change between calls is reflected`() = runTest {
            // ----- Arrange -----
            coEvery {
                authTokenProvider.accessToken()
            } returnsMany listOf(
                "first-key",
                "second-key",
            )

            val interceptor = AuthInterceptor(authTokenProvider = authTokenProvider)

            val captured1 = slot<ApolloRequest<GetUserBookListsQuery.Data>>()

            every {
                chain.proceed(capture(captured1))
            } returns emptyFlow()

            // ----- Act -----
            // first intercept reads "first-key"
            interceptor.intercept(
                baseRequest,
                chain,
            ).collect {}

            val captured2 = slot<ApolloRequest<GetUserBookListsQuery.Data>>()

            every {
                chain.proceed(capture(captured2))
            } returns emptyFlow()

            // ----- Act -----
            // second intercept reads "second-key" fresh from the provider
            interceptor.intercept(
                baseRequest,
                chain,
            ).collect {}

            // ----- Assert -----
            val header1 = captured1.captured.httpHeaders?.firstOrNull { it.name == "Authorization" }
            val header2 = captured2.captured.httpHeaders?.firstOrNull { it.name == "Authorization" }
            header1?.value shouldBe "Bearer first-key"
            header2?.value shouldBe "Bearer second-key"
        }
    }
}

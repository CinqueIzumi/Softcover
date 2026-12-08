package nl.rhaydus.softcover.core.network.interceptor

import com.apollographql.apollo.api.ApolloRequest
import com.apollographql.apollo.api.ApolloResponse
import com.apollographql.apollo.api.Operation
import com.apollographql.apollo.exception.ApolloNetworkException
import com.apollographql.apollo.interceptor.ApolloInterceptor
import com.apollographql.apollo.interceptor.ApolloInterceptorChain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import nl.rhaydus.softcover.core.domain.auth.AuthTokenProvider
import nl.rhaydus.softcover.core.domain.exception.RetryableSyncException
import nl.rhaydus.softcover.core.network.helper.isRejectedToken

internal const val AUTHORIZATION_HEADER = "Authorization"

internal fun bearer(token: String): String = "Bearer $token"

internal class AuthInterceptor(
    private val authTokenProvider: AuthTokenProvider,
) : ApolloInterceptor {
    override fun <D : Operation.Data> intercept(
        request: ApolloRequest<D>,
        chain: ApolloInterceptorChain,
    ): Flow<ApolloResponse<D>> = flow {
        val token = if (request.carriesAccessToken()) null else authTokenProvider.accessToken()?.ifBlank { null }

        if (token == null) {
            emitAll(chain.proceed(request))

            return@flow
        }

        chain.proceed(request.withBearer(token = token)).collect { response ->
            if (response.exception?.isRejectedToken() == true) {
                emitRetryWithRefreshedToken(
                    rejected = response,
                    rejectedToken = token,
                    request = request,
                    chain = chain,
                )
            } else {
                emit(response)
            }
        }
    }

    /**
     * Replays [request] once with a refreshed token; the replayed response is emitted as it comes, so a
     * second 401 is not refreshed again. A refresh that could not reach Hardcover is emitted as an
     * [ApolloNetworkException] rather than the 401, so it classifies as retryable and does not prompt
     * re-auth.
     */
    private suspend fun <D : Operation.Data> FlowCollector<ApolloResponse<D>>.emitRetryWithRefreshedToken(
        rejected: ApolloResponse<D>,
        rejectedToken: String,
        request: ApolloRequest<D>,
        chain: ApolloInterceptorChain,
    ) {
        val refreshedToken = try {
            authTokenProvider.refreshedAccessToken(rejectedToken = rejectedToken)
        } catch (exception: RetryableSyncException) {
            val refreshUnavailable = ApolloNetworkException(
                message = "Token refresh failed: ${exception.message}",
                platformCause = exception,
            )

            emit(rejected.newBuilder().exception(refreshUnavailable).build())

            return
        }

        if (refreshedToken == null) {
            emit(rejected)
        } else {
            emitAll(chain.proceed(request.withBearer(token = refreshedToken)))
        }
    }
}

private fun <D : Operation.Data> ApolloRequest<D>.carriesAccessToken(): Boolean =
    httpHeaders.orEmpty().any { it.name == AUTHORIZATION_HEADER }

private fun <D : Operation.Data> ApolloRequest<D>.withBearer(token: String): ApolloRequest<D> = newBuilder()
    .addHttpHeader(
        AUTHORIZATION_HEADER,
        bearer(token = token),
    )
    .build()

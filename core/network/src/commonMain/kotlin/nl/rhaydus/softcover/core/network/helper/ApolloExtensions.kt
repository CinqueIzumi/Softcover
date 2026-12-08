package nl.rhaydus.softcover.core.network.helper

import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.ApolloResponse
import com.apollographql.apollo.api.Mutation
import com.apollographql.apollo.api.Operation
import com.apollographql.apollo.api.Query
import com.apollographql.apollo.exception.ApolloHttpException
import com.apollographql.apollo.exception.ApolloNetworkException
import com.apollographql.apollo.exception.CacheMissException
import com.apollographql.cache.normalized.FetchPolicy
import com.apollographql.cache.normalized.fetchPolicy
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import nl.rhaydus.platform.NetworkAvailability
import nl.rhaydus.softcover.core.domain.exception.ApiException
import nl.rhaydus.softcover.core.domain.exception.InvalidTokenException
import nl.rhaydus.softcover.core.domain.exception.OfflineException
import nl.rhaydus.softcover.core.domain.exception.RetryableSyncException
import nl.rhaydus.softcover.core.domain.exception.ServerUnavailableException
import nl.rhaydus.softcover.core.domain.exception.UnexpectedApiException
import nl.rhaydus.softcover.core.domain.message.SessionExpiredNotifier
import nl.rhaydus.softcover.core.network.interceptor.AUTHORIZATION_HEADER
import nl.rhaydus.softcover.core.network.interceptor.bearer
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// Bounded so a genuinely unavailable server still surfaces `ServerUnavailableException` instead of
// retrying forever; small so a startup burst does not turn one 429 into a multi-second stall. Doubles
// each attempt (1s, 2s, 4s) when the server gives no `Retry-After` hint.
private const val MAX_TRANSIENT_RETRIES = 3
private val BASE_RETRY_BACKOFF = 1.seconds

private const val HTTP_UNAUTHORIZED = 401

/**
 * True when [statusCode] reflects the server failing to process the request rather than rejecting it:
 * any 5xx, plus 408 (request timeout) and 429 (too many requests). These are transient and worth
 * retrying; a 4xx means the server understood and refused the request, so retrying is pointless.
 *
 * `internal` rather than private: [nl.rhaydus.softcover.core.network.helper.safeGetText] classifies a
 * plain-HTTP status with the same rule, so the two seams cannot drift on what counts as transient.
 */
internal fun isTransientHttpStatus(statusCode: Int): Boolean =
    statusCode in 500..599 || statusCode == 408 || statusCode == 429

/**
 * Maps a transport-level Apollo failure to a [RetryableSyncException] when it is transient — the
 * request never got a processable response (offline, an online network failure, or a 5xx/throttle).
 * Returns null for everything else (4xx, parse errors, …): the server processed and rejected the
 * request, so replaying it would fail identically and the caller should surface a genuine error.
 *
 * Shared by [requireData], [safeQueryFlow], and [safeGetText] so every path classifies failures
 * identically.
 */
internal fun retryableTransportFailureOrNull(exception: Throwable): RetryableSyncException? = when {
    exception is ApolloNetworkException && NetworkAvailability.isOnline().not() -> OfflineException()

    exception is ApolloNetworkException ->
        ServerUnavailableException(
            "Server unreachable: ${exception.message}",
            exception,
        )

    exception is ApolloHttpException && isTransientHttpStatus(exception.statusCode) ->
        ServerUnavailableException(
            "Server error ${exception.statusCode}: ${exception.message}",
            exception,
        )

    else -> null
}

/**
 * Maps an HTTP 401 to an [InvalidTokenException] — the server rejected the token, so the stored
 * credential is bad and replaying is pointless. Returns null for everything else, including a 403,
 * which is a missing scope, an unsupported operation or no access, never a bad token. Emitting on
 * this lets the app prompt a non-destructive re-auth instead of a generic error.
 */
private fun authFailureOrNull(exception: Throwable): InvalidTokenException? =
    if (exception.isRejectedToken()) InvalidTokenException("Auth rejected ($HTTP_UNAUTHORIZED)") else null

internal fun Throwable.isRejectedToken(): Boolean = this is ApolloHttpException && statusCode == HTTP_UNAUTHORIZED

/**
 * Retries [block] when it throws [ServerUnavailableException] — the app's only classification for a
 * 429/408/5xx or an unreachable-but-online server (see [retryableTransportFailureOrNull]). Reads have
 * no other replay path (only the offline write queue replays a failed write), so a refused read must
 * recover here or the fetch is simply lost. Honours the server's `Retry-After` header when the
 * underlying failure carried one, otherwise backs off exponentially from [BASE_RETRY_BACKOFF].
 *
 * Deliberately does not catch [OfflineException]: retrying while the device itself is offline is
 * pointless without a connectivity signal, so that failure still surfaces immediately.
 *
 * Each retry calls [block] again from scratch, so it re-enters the `ApolloClient` and passes back
 * through the token-bucket rate limiter — re-acquiring a token before hitting the network again is
 * the correct behaviour, not a bypass of the gate.
 */
private suspend fun <T> retryTransientFailures(block: suspend () -> T): T {
    var attempt = 0

    while (true) {
        try {
            return block()
        } catch (exception: ServerUnavailableException) {
            if (attempt >= MAX_TRANSIENT_RETRIES) throw exception

            delay(
                retryDelayFor(
                    exception,
                    attempt,
                ),
            )

            attempt++
        }
    }
}

private fun retryDelayFor(
    exception: ServerUnavailableException,
    attempt: Int,
): Duration = exception.retryAfterDurationOrNull() ?: BASE_RETRY_BACKOFF * (1 shl attempt)

private fun ServerUnavailableException.retryAfterDurationOrNull(): Duration? =
    (cause as? ApolloHttpException)?.retryAfterOrNull()

private fun apiExceptionFor(exception: Throwable): ApiException =
    retryableTransportFailureOrNull(exception)
        ?: authFailureOrNull(exception)?.also { SessionExpiredNotifier.notifySessionExpired() }
        ?: UnexpectedApiException(
            "Apollo error: ${exception.message}",
            exception,
        )

private fun <T : Operation.Data> requireData(response: ApolloResponse<T>): T {
    response.exception?.let { throw apiExceptionFor(it) }

    if (response.errors.isNullOrEmpty().not()) {
        val message = response.errors?.joinToString { error ->
            buildString {
                append(error.message)

                error.path?.let { path ->
                    append(" | path=$path")
                }

                error.extensions?.let { append(" | extensions=$it") }
            }
        }.orEmpty()

        throw UnexpectedApiException("Apollo GraphQL error(s): \n$message")
    }

    return response.data ?: throw UnexpectedApiException("Apollo response had no data and no errors")
}

private suspend fun <T : Operation.Data> executeCall(
    requireNetwork: Boolean,
    retryOnTransientFailure: Boolean,
    call: suspend () -> ApolloResponse<T>,
): T {
    if (requireNetwork && NetworkAvailability.isOnline().not()) {
        throw OfflineException()
    }

    return if (retryOnTransientFailure) {
        retryTransientFailures { requireData(call()) }
    } else {
        requireData(call())
    }
}

// Writes are never retried here: an optimistic write that hits a transient failure is already
// captured by the offline write queue, which owns replay. Retrying it here too would double-apply it.
suspend fun <T : Mutation.Data> ApolloClient.safeMutation(mutation: Mutation<T>): T = executeCall(
    requireNetwork = true,
    retryOnTransientFailure = false,
) {
    this.mutation(mutation).execute()
}

suspend fun <T : Query.Data> ApolloClient.safeQuery(
    query: Query<T>,
    fetchPolicy: FetchPolicy = FetchPolicy.NetworkOnly,
    accessToken: String? = null,
): T = executeCall(
    requireNetwork = fetchPolicy == FetchPolicy.NetworkOnly,
    retryOnTransientFailure = true,
) {
    // Apollo Kotlin v4's CacheFirst/NetworkFirst interceptors emit TWO responses
    // on the failure path (the failed-stage response, then the fallback). Calling
    // .execute() surfaces the first emission, so a cache miss reaches us as a
    // CacheMissException even though the network leg would have succeeded.
    // Consume the flow and pick the last data-bearing response; fall back to the
    // last emission so genuine errors (offline, GraphQL errors) still propagate.
    val call = this.query(query).fetchPolicy(fetchPolicy)

    if (accessToken != null) {
        call.addHttpHeader(
            AUTHORIZATION_HEADER,
            bearer(token = accessToken),
        )
    }

    val responses = call.toFlow().toList()

    responses.lastOrNull { it.data != null && it.errors.isNullOrEmpty() }
        ?: responses.last()
}

internal fun <T : Query.Data> ApolloClient.safeQueryFlow(
    query: Query<T>,
    fetchPolicy: FetchPolicy = FetchPolicy.CacheAndNetwork,
): Flow<T> = flow {
    // Retrying re-runs this whole block, which is only reachable when nothing was emitted yet (see
    // the throw below) — so a retry never re-emits data a caller already received.
    retryTransientFailures {
        var lastFailure: Throwable? = null
        var emittedAny = false

        this@safeQueryFlow.query(query).fetchPolicy(fetchPolicy).toFlow().collect { response ->
            val data = response.data

            if (data != null && response.errors.isNullOrEmpty()) {
                emit(data)
                emittedAny = true
            } else {
                response.exception?.let { exception ->
                    if (exception !is CacheMissException) {
                        lastFailure = exception
                    }
                }
            }
        }

        val failure = lastFailure

        // Surface a rejected token regardless of whether cached data was already emitted — a
        // CacheAndNetwork hit must still raise re-auth when the network leg returns 401. Only
        // throw when nothing was emitted; otherwise the cached data stands and we just signal re-auth.
        failure?.let { authFailureOrNull(it) }?.let { invalid ->
            SessionExpiredNotifier.notifySessionExpired()

            if (emittedAny.not()) throw invalid

            return@retryTransientFailures
        }

        if (emittedAny.not()) {
            if (failure != null) {
                retryableTransportFailureOrNull(failure)?.let { throw it }
            }

            throw UnexpectedApiException(
                message = "Apollo flow failed: ${failure?.message ?: "completed with no data"}",
                cause = failure,
            )
        }
    }
}

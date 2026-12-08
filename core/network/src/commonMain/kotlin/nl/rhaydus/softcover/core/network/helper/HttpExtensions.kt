package nl.rhaydus.softcover.core.network.helper

import com.apollographql.apollo.api.http.ByteStringHttpBody
import com.apollographql.apollo.api.http.HttpMethod
import com.apollographql.apollo.api.http.HttpRequest
import com.apollographql.apollo.api.http.HttpResponse
import com.apollographql.apollo.exception.ApolloException
import com.apollographql.apollo.network.http.HttpEngine
import nl.rhaydus.platform.NetworkAvailability
import nl.rhaydus.softcover.core.domain.exception.OfflineException
import nl.rhaydus.softcover.core.domain.exception.ServerUnavailableException
import nl.rhaydus.softcover.core.domain.exception.UnexpectedApiException

// Apollo's `HttpResponse` carries a bare `statusCode: Int` and no `isSuccessful`-style accessor, so
// the 2xx test has to be written once somewhere. It lives here, beside `isTransientHttpStatus`, so
// the module has exactly one vocabulary for reading an HTTP status.
private val SUCCESSFUL_HTTP_STATUS = 200..299

private const val FORM_CONTENT_TYPE = "application/x-www-form-urlencoded"
private const val UNRESERVED_CHARACTERS = "-._~"
private const val HEX_RADIX = 16
private const val BYTE_MASK = 0xFF
private const val ESCAPE_LENGTH = 3

/**
 * The plain-HTTP sibling of [safeQuery] / [safeMutation]: GETs [url] and returns the body as text.
 * Same shape as the GraphQL seam by design — an offline pre-check, then every failure raised as the
 * sealed `ApiException` model rather than a bare transport exception, so presentation maps it to copy
 * through the one `Throwable.toUserMessage()` table and callers never special-case this seam.
 *
 * Rides Apollo's multiplatform [HttpEngine] because `apollo-runtime` already ships one on every
 * target; a plain-text GET needs no second HTTP stack.
 *
 * The `catch` is the seam's own job, not error-hiding: [HttpEngine.execute] *throws* its transport
 * failure where Apollo's GraphQL path returns it on the response, so this is the same translation
 * `requireData` performs, at the only point the untyped exception exists. `CancellationException` is
 * not an [ApolloException] and so is never caught. Unlike the GraphQL seam there is no 401 →
 * re-auth path: this seam sends no credentials, so a rejected status says nothing about the session.
 */
suspend fun HttpEngine.safeGetText(url: String): String {
    val request = HttpRequest.Builder(
        method = HttpMethod.Get,
        url = url,
    ).build()

    return safeExecute(request = request).body?.readUtf8()
        ?: throw UnexpectedApiException("HTTP response had no body for $url")
}

suspend fun HttpEngine.safePostForm(
    url: String,
    parameters: Map<String, String>,
): String {
    val body = ByteStringHttpBody(
        contentType = FORM_CONTENT_TYPE,
        string = parameters.formUrlEncoded(),
    )

    val request = HttpRequest.Builder(
        method = HttpMethod.Post,
        url = url,
    ).body(body).build()

    return safeExecute(request = request).body?.readUtf8().orEmpty()
}

fun Map<String, String>.formUrlEncoded(): String = entries.joinToString(separator = "&") { (name, value) ->
    "${name.percentEncoded()}=${value.percentEncoded()}"
}

fun String.queryParameters(): Map<String, String> = substringBefore(delimiter = '#')
    .substringAfter(
        delimiter = '?',
        missingDelimiterValue = "",
    )
    .split("&")
    .filter { it.isNotEmpty() }
    .associate { pair ->
        val name = pair.substringBefore(delimiter = '=')

        val value = pair.substringAfter(
            delimiter = '=',
            missingDelimiterValue = "",
        )

        name.percentDecoded() to value.percentDecoded()
    }

private suspend fun HttpEngine.safeExecute(request: HttpRequest): HttpResponse {
    if (NetworkAvailability.isOnline().not()) throw OfflineException()

    // Method and URL only, never the body: a form body carries tokens and must not reach an exception
    // message or the log.
    val description = "${request.method.name.uppercase()} ${request.url}"

    val response = try {
        execute(request)
    } catch (exception: ApolloException) {
        throw retryableTransportFailureOrNull(exception) ?: UnexpectedApiException(
            "HTTP $description failed: ${exception.message}",
            exception,
        )
    }

    if (response.statusCode !in SUCCESSFUL_HTTP_STATUS) {
        throw if (isTransientHttpStatus(response.statusCode)) {
            ServerUnavailableException("HTTP ${response.statusCode} for $description")
        } else {
            UnexpectedApiException("HTTP ${response.statusCode} for $description")
        }
    }

    return response
}

private fun String.percentEncoded(): String = encodeToByteArray().joinToString(separator = "") { byte ->
    val character = byte.toInt().toChar()

    if (byte >= 0 && (character.isLetterOrDigit() || character in UNRESERVED_CHARACTERS)) {
        character.toString()
    } else {
        val hex = (byte.toInt() and BYTE_MASK)
            .toString(radix = HEX_RADIX)
            .uppercase()
            .padStart(
                length = 2,
                padChar = '0',
            )

        "%$hex"
    }
}

private fun String.percentDecoded(): String {
    val bytes = mutableListOf<Byte>()
    var index = 0

    while (index < length) {
        val character = this[index]

        val escapedByte = if (character == '%' && index + 2 <= lastIndex) {
            substring(
                startIndex = index + 1,
                endIndex = index + ESCAPE_LENGTH,
            ).toIntOrNull(radix = HEX_RADIX)
        } else {
            null
        }

        when {
            escapedByte != null -> {
                bytes += escapedByte.toByte()
                index += ESCAPE_LENGTH
            }

            character == '+' -> {
                bytes += ' '.code.toByte()
                index++
            }

            else -> {
                bytes += character.toString().encodeToByteArray().asList()
                index++
            }
        }
    }

    return bytes.toByteArray().decodeToString()
}

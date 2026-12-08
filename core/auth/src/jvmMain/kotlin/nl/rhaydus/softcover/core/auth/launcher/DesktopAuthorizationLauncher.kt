package nl.rhaydus.softcover.core.auth.launcher

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.softcover.core.auth.domain.launcher.AuthorizationLauncher
import nl.rhaydus.softcover.core.network.helper.queryParameters
import java.awt.Desktop
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI

private const val LOOPBACK = "127.0.0.1"
private const val CALLBACK_PATH = "/callback"
private const val GET = "GET"
private const val STATE = "state"

internal fun isAwaitedRedirect(
    method: String,
    path: String,
    state: String?,
    expectedState: String?,
): Boolean = method == GET && path == CALLBACK_PATH && expectedState != null && state == expectedState

internal class DesktopAuthorizationLauncher(
    private val dispatchers: AppDispatchers,
) : AuthorizationLauncher {
    private val lock = Any()
    private var listener: HttpServer? = null
    private var awaitedRedirect = CompletableDeferred<String>()
    private var expectedState: String? = null
    private val _pendingAuthorizationUrl = MutableStateFlow<String?>(null)

    override val pendingAuthorizationUrl: StateFlow<String?> = _pendingAuthorizationUrl.asStateFlow()

    override val hasInterruptedRedirect: StateFlow<Boolean> = MutableStateFlow(false)

    // Reading this binds the listener: the authorization URL needs the port before launch.
    override val redirectUri: String
        get() = "http://$LOOPBACK:${boundListener().address.port}$CALLBACK_PATH"

    override fun consumeInterruptedRedirect(): String? = null

    override suspend fun launch(authorizationUrl: String): String? {
        val server = boundListener()

        val redirect = synchronized(lock) {
            expectedState = authorizationUrl.queryParameters()[STATE]

            awaitedRedirect
        }

        _pendingAuthorizationUrl.value = authorizationUrl

        try {
            // Started on io so the listener's dispatcher thread is a daemon and cannot keep the app alive on quit.
            withContext(dispatchers.io) {
                server.start()

                // A failed open is only logged: the reader can still open the link by hand, so the wait continues.
                runCatchingLogged(context = "The sign-in browser could not be opened") {
                    Desktop.getDesktop().browse(URI(authorizationUrl))
                }
            }

            return redirect.await()
        } finally {
            _pendingAuthorizationUrl.value = null

            synchronized(lock) {
                if (listener === server) listener = null
            }

            server.stop(0)
        }
    }

    private fun boundListener(): HttpServer = synchronized(lock) {
        listener ?: newListener()
    }

    private fun newListener(): HttpServer {
        val address = InetSocketAddress(
            InetAddress.getByName(LOOPBACK),
            0,
        )

        val server = HttpServer.create(
            address,
            0,
        )

        val redirect = CompletableDeferred<String>()

        server.createContext(CALLBACK_PATH) { exchange ->
            exchange.answer(redirect = redirect)
        }

        awaitedRedirect = redirect
        listener = server

        return server
    }

    private fun HttpExchange.answer(redirect: CompletableDeferred<String>) {
        val url = "http://$LOOPBACK:${localAddress.port}$requestURI"

        val awaited = isAwaitedRedirect(
            method = requestMethod,
            path = requestURI.path,
            state = url.queryParameters()[STATE],
            expectedState = synchronized(lock) { expectedState },
        )

        if (awaited.not()) {
            sendResponseHeaders(
                HttpURLConnection.HTTP_NOT_FOUND,
                -1,
            )

            close()

            return
        }

        try {
            val page = SignInDonePage.forRedirect(redirect = url).encodeToByteArray()

            responseHeaders.add(
                "Content-Type",
                "text/html; charset=utf-8",
            )

            sendResponseHeaders(
                HttpURLConnection.HTTP_OK,
                page.size.toLong(),
            )

            responseBody.use { it.write(page) }
        } finally {
            // Completed after the write so stopping the listener cannot cut the page off.
            redirect.complete(url)
        }
    }
}

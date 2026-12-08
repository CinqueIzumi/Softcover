package nl.rhaydus.softcover.core.auth.launcher

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.auth.domain.launcher.AuthorizationLauncher
import platform.AuthenticationServices.ASWebAuthenticationSession
import platform.AuthenticationServices.ASWebAuthenticationSessionErrorCodeCanceledLogin
import platform.Foundation.NSError
import platform.Foundation.NSURL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val REDIRECT_URI = "softcover://oauth/callback"
private const val CALLBACK_SCHEME = "softcover"

internal class IosAuthorizationLauncher(
    private val dispatchers: AppDispatchers,
) : AuthorizationLauncher {
    private val presentationAnchorProvider = PresentationAnchorProvider()

    override val redirectUri: String = REDIRECT_URI

    override val pendingAuthorizationUrl: StateFlow<String?> = MutableStateFlow(null)

    override val hasInterruptedRedirect: StateFlow<Boolean> = MutableStateFlow(false)

    override fun consumeInterruptedRedirect(): String? = null

    override suspend fun launch(authorizationUrl: String): String? = withContext(dispatchers.main) {
        val url = NSURL.URLWithString(authorizationUrl)
            ?: error("The authorization URL is not a valid URL")

        suspendCancellableCoroutine { continuation ->
            val session = ASWebAuthenticationSession(
                uRL = url,
                callbackURLScheme = CALLBACK_SCHEME,
            ) { callbackUrl, error ->
                if (continuation.isActive.not()) return@ASWebAuthenticationSession

                val redirect = callbackUrl?.absoluteString

                when {
                    redirect != null -> continuation.resume(redirect)
                    error == null || error.isCanceledLogin() -> continuation.resume(null)
                    else -> continuation.resumeWithException(IllegalStateException(error.localizedDescription))
                }
            }

            session.presentationContextProvider = presentationAnchorProvider

            continuation.invokeOnCancellation { session.cancel() }

            if (session.start().not() && continuation.isActive) {
                continuation.resumeWithException(IllegalStateException("The sign-in browser could not be opened"))
            }
        }
    }

    private fun NSError.isCanceledLogin(): Boolean = code == ASWebAuthenticationSessionErrorCodeCanceledLogin
}

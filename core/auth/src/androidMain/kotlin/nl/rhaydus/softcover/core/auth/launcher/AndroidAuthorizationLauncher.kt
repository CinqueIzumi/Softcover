package nl.rhaydus.softcover.core.auth.launcher

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import nl.rhaydus.softcover.core.auth.domain.launcher.AuthorizationLauncher

private const val REDIRECT_URI = "softcover://oauth/callback"

internal class AndroidAuthorizationLauncher(
    private val context: Context,
) : AuthorizationLauncher,
    OAuthRedirectReceiver {
    private val lock = Any()
    private var awaitedRedirect: CompletableDeferred<String?>? = null
    private var interruptedRedirect: String? = null
    private val _hasInterruptedRedirect = MutableStateFlow(false)

    override val redirectUri: String = REDIRECT_URI

    override val pendingAuthorizationUrl: StateFlow<String?> = MutableStateFlow(null)

    override val hasInterruptedRedirect: StateFlow<Boolean> = _hasInterruptedRedirect.asStateFlow()

    override fun consumeInterruptedRedirect(): String? = synchronized(lock) {
        val redirect = interruptedRedirect

        interruptedRedirect = null
        _hasInterruptedRedirect.value = false

        redirect
    }

    override suspend fun launch(authorizationUrl: String): String? {
        val redirect = CompletableDeferred<String?>()

        synchronized(lock) {
            awaitedRedirect?.complete(null)
            awaitedRedirect = redirect
        }

        try {
            val intent = Intent(
                Intent.ACTION_VIEW,
                authorizationUrl.toUri(),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            context.startActivity(intent)

            return redirect.await()
        } finally {
            synchronized(lock) {
                if (awaitedRedirect === redirect) awaitedRedirect = null
            }
        }
    }

    override fun onRedirect(url: String): Boolean {
        if (url.substringBefore(delimiter = '?') != REDIRECT_URI) return false

        synchronized(lock) {
            val redirect = awaitedRedirect

            if (redirect == null) {
                interruptedRedirect = url
                _hasInterruptedRedirect.value = true
            } else {
                redirect.complete(url)
            }
        }

        return true
    }

    override fun onAppResumed() {
        synchronized(lock) {
            awaitedRedirect?.complete(null)
        }
    }
}

package nl.rhaydus.softcover.core.auth.domain.launcher

import kotlinx.coroutines.flow.StateFlow

interface AuthorizationLauncher {
    val redirectUri: String

    /**
     * The authorization URL while a [launch] waits on a browser the app cannot see, or null when nothing
     * waits. Stays null where the system shows the sign-in itself.
     */
    val pendingAuthorizationUrl: StateFlow<String?>

    val hasInterruptedRedirect: StateFlow<Boolean>

    /**
     * Returns, once, a redirect that arrived while no [launch] was waiting: the process died while the
     * browser was open, or the reader came back early and approved later.
     */
    fun consumeInterruptedRedirect(): String?

    /** Returns the redirect URL the browser was sent back to, or null when the reader came back without finishing. */
    suspend fun launch(authorizationUrl: String): String?
}

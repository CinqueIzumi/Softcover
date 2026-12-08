package nl.rhaydus.softcover.core.presentation.error

import nl.rhaydus.softcover.core.domain.exception.OfflineException

const val SIGN_IN_NOT_FINISHED_NOTICE = "Sign-in didn't finish. Try again when you're ready."

fun Throwable.toSignInNotice(fallback: String): String = when (this) {
    is OfflineException -> "Couldn't reach Hardcover. Check your connection and try again."
    else -> toUserMessage() ?: fallback
}

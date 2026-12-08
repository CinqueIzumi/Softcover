package nl.rhaydus.softcover.orchestration.presentation

import nl.rhaydus.softcover.core.domain.account.ReAuthOutcome
import nl.rhaydus.softcover.core.presentation.error.SIGN_IN_NOT_FINISHED_NOTICE
import nl.rhaydus.softcover.core.presentation.error.toSignInNotice

internal fun ReAuthOutcome.toSignInNotice(logOutOffered: Boolean): String? = when (this) {
    ReAuthOutcome.SignedIn -> null

    ReAuthOutcome.NotFinished -> SIGN_IN_NOT_FINISHED_NOTICE

    is ReAuthOutcome.DifferentAccount -> {
        val account = expectedUsername?.let { username -> "as @$username" } ?: "with the account you used before"
        val ending = if (logOutOffered) ", or log out to start over." else "."

        "That's a different Hardcover account. Sign in $account to keep syncing$ending"
    }
}

internal fun Throwable.toReAuthNotice(): String =
    toSignInNotice(fallback = "Something went wrong signing in. Please try again.")

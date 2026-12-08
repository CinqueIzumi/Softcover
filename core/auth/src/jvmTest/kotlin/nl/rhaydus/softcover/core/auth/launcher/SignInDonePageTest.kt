package nl.rhaydus.softcover.core.auth.launcher

import io.kotest.matchers.string.shouldContain
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

private const val CALLBACK = "http://127.0.0.1:51234/callback"
private const val SIGNED_IN_HEADLINE = "You’re signed in"
private const val NOT_FINISHED_HEADLINE = "Sign-in didn’t finish"

class SignInDonePageTest {
    @Nested
    inner class ForRedirect {
        @Test
        fun `redirect carries a code — says the reader is signed in`() {
            // ----- Arrange -----
            val redirect = "$CALLBACK?code=the-code&state=the-state"

            // ----- Act -----
            val result = SignInDonePage.forRedirect(redirect = redirect)

            // ----- Assert -----
            result shouldContain SIGNED_IN_HEADLINE
        }

        @Test
        fun `redirect carries an error — says sign-in did not finish`() {
            // ----- Arrange -----
            val redirect = "$CALLBACK?error=access_denied&state=the-state"

            // ----- Act -----
            val result = SignInDonePage.forRedirect(redirect = redirect)

            // ----- Assert -----
            result shouldContain NOT_FINISHED_HEADLINE
        }

        @Test
        fun `redirect carries no query — says sign-in did not finish`() {
            // ----- Arrange -----

            // ----- Act -----
            val result = SignInDonePage.forRedirect(redirect = CALLBACK)

            // ----- Assert -----
            result shouldContain NOT_FINISHED_HEADLINE
        }
    }
}

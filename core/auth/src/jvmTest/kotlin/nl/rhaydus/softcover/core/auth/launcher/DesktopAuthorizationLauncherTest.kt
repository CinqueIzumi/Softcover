package nl.rhaydus.softcover.core.auth.launcher

import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class DesktopAuthorizationLauncherTest {
    @Nested
    inner class IsAwaitedRedirect {
        @Test
        fun `GET on the callback path with the state the sign-in started with — is the awaited redirect`() {
            // ----- Act -----
            val result = isAwaitedRedirect(
                method = "GET",
                path = "/callback",
                state = "the-state",
                expectedState = "the-state",
            )

            // ----- Assert -----
            result.shouldBeTrue()
        }

        @Test
        fun `request with another state — is not the awaited redirect`() {
            // ----- Act -----
            val result = isAwaitedRedirect(
                method = "GET",
                path = "/callback",
                state = "forged-state",
                expectedState = "the-state",
            )

            // ----- Assert -----
            result.shouldBeFalse()
        }

        @Test
        fun `request without a state — is not the awaited redirect`() {
            // ----- Act -----
            val result = isAwaitedRedirect(
                method = "GET",
                path = "/callback",
                state = null,
                expectedState = "the-state",
            )

            // ----- Assert -----
            result.shouldBeFalse()
        }

        @Test
        fun `request before a sign-in was launched — is not the awaited redirect`() {
            // ----- Act -----
            val result = isAwaitedRedirect(
                method = "GET",
                path = "/callback",
                state = null,
                expectedState = null,
            )

            // ----- Assert -----
            result.shouldBeFalse()
        }

        @Test
        fun `path that only starts like the callback — is not the awaited redirect`() {
            // ----- Act -----
            val result = isAwaitedRedirect(
                method = "GET",
                path = "/callback/favicon.ico",
                state = "the-state",
                expectedState = "the-state",
            )

            // ----- Assert -----
            result.shouldBeFalse()
        }

        @Test
        fun `POST to the callback — is not the awaited redirect`() {
            // ----- Act -----
            val result = isAwaitedRedirect(
                method = "POST",
                path = "/callback",
                state = "the-state",
                expectedState = "the-state",
            )

            // ----- Assert -----
            result.shouldBeFalse()
        }
    }
}

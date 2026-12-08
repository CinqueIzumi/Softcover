package nl.rhaydus.softcover.core.presentation.error

import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.domain.exception.OfflineException
import nl.rhaydus.softcover.core.domain.exception.ServerUnavailableException
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class SignInNoticeTest {
    @Nested
    inner class ToSignInNotice {
        @Test
        fun `being offline points at the connection`() {
            // ----- Arrange -----
            val error = OfflineException()

            // ----- Act -----
            val result = error.toSignInNotice(fallback = "Fallback")

            // ----- Assert -----
            result shouldBe "Couldn't reach Hardcover. Check your connection and try again."
        }

        @Test
        fun `an API failure keeps its own message`() {
            // ----- Arrange -----
            val error = ServerUnavailableException(message = "503")

            // ----- Act -----
            val result = error.toSignInNotice(fallback = "Fallback")

            // ----- Assert -----
            result shouldBe error.toUserMessage()
        }

        @Test
        fun `an unknown failure falls back to the caller's notice`() {
            // ----- Arrange -----
            val error = IllegalStateException("boom")

            // ----- Act -----
            val result = error.toSignInNotice(fallback = "Fallback")

            // ----- Assert -----
            result shouldBe "Fallback"
        }
    }
}

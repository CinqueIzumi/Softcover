package nl.rhaydus.softcover.orchestration.presentation

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.domain.account.ReAuthOutcome
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class SignInNoticeMapperTest {
    @Nested
    inner class OutcomeToSignInNotice {
        @Test
        fun `a finished sign-in has no notice`() {
            // ----- Arrange -----
            val outcome = ReAuthOutcome.SignedIn

            // ----- Act -----
            val result = outcome.toSignInNotice(logOutOffered = true)

            // ----- Assert -----
            result.shouldBeNull()
        }

        @Test
        fun `an unfinished sign-in invites another try`() {
            // ----- Arrange -----
            val outcome = ReAuthOutcome.NotFinished

            // ----- Act -----
            val result = outcome.toSignInNotice(logOutOffered = true)

            // ----- Assert -----
            result shouldBe "Sign-in didn't finish. Try again when you're ready."
        }

        @Test
        fun `a different account names the expected one and the log-out way out`() {
            // ----- Arrange -----
            val outcome = ReAuthOutcome.DifferentAccount(expectedUsername = "inkwell")

            // ----- Act -----
            val result = outcome.toSignInNotice(logOutOffered = true)

            // ----- Assert -----
            result shouldBe "That's a different Hardcover account. Sign in as @inkwell to keep syncing, " +
                "or log out to start over."
        }

        @Test
        fun `a different account leaves log out unmentioned where the sheet has no such button`() {
            // ----- Arrange -----
            val outcome = ReAuthOutcome.DifferentAccount(expectedUsername = "inkwell")

            // ----- Act -----
            val result = outcome.toSignInNotice(logOutOffered = false)

            // ----- Assert -----
            result shouldBe "That's a different Hardcover account. Sign in as @inkwell to keep syncing."
        }

        @Test
        fun `a different account without a known username still reads as a sentence`() {
            // ----- Arrange -----
            val outcome = ReAuthOutcome.DifferentAccount(expectedUsername = null)

            // ----- Act -----
            val result = outcome.toSignInNotice(logOutOffered = false)

            // ----- Assert -----
            result shouldBe "That's a different Hardcover account. Sign in with the account you used before " +
                "to keep syncing."
        }
    }
}

package nl.rhaydus.softcover.core.auth.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

private const val AUTHORIZATION_URL = "https://hardcover.app/oauth2/authorize"
private const val REDIRECT = "softcover://oauth/callback?code=the-code"

@OptIn(ExperimentalCoroutinesApi::class)
class AndroidAuthorizationLauncherTest {
    private lateinit var launcher: AndroidAuthorizationLauncher

    @BeforeEach
    fun setUp() {
        mockkStatic(Uri::class)
        mockkConstructor(Intent::class)

        every {
            Uri.parse(any())
        } returns mockk()

        every {
            anyConstructed<Intent>().addFlags(any())
        } returns mockk()

        launcher = AndroidAuthorizationLauncher(context = mockk<Context>(relaxed = true))
    }

    @AfterEach
    fun tearDown() {
        unmockkAll()
    }

    @Nested
    inner class Launch {
        @Test
        fun `redirect arrives while the browser is open — returns it`() = runTest {
            // ----- Arrange -----
            val launched = async { launcher.launch(authorizationUrl = AUTHORIZATION_URL) }

            runCurrent()

            // ----- Act -----
            launcher.onRedirect(url = REDIRECT)

            // ----- Assert -----
            launched.await() shouldBe REDIRECT
            launcher.consumeInterruptedRedirect().shouldBeNull()
        }

        @Test
        fun `app resumes without a redirect — returns null`() = runTest {
            // ----- Arrange -----
            val launched = async { launcher.launch(authorizationUrl = AUTHORIZATION_URL) }

            runCurrent()

            // ----- Act -----
            launcher.onAppResumed()

            // ----- Assert -----
            launched.await().shouldBeNull()
        }

        @Test
        fun `app resumes after the redirect arrived — still returns the redirect`() = runTest {
            // ----- Arrange -----
            val launched = async { launcher.launch(authorizationUrl = AUTHORIZATION_URL) }

            runCurrent()
            launcher.onRedirect(url = REDIRECT)

            // ----- Act -----
            launcher.onAppResumed()

            // ----- Assert -----
            launched.await() shouldBe REDIRECT
        }
    }

    @Nested
    inner class OnRedirect {
        @Test
        fun `redirect arrives while nothing waits for it — is kept and handed out once`() {
            // ----- Arrange -----
            val url = REDIRECT

            // ----- Act -----
            val handled = launcher.onRedirect(url = url)

            // ----- Assert -----
            handled.shouldBeTrue()
            launcher.consumeInterruptedRedirect() shouldBe REDIRECT
            launcher.consumeInterruptedRedirect().shouldBeNull()
        }

        @Test
        fun `redirect arrives while nothing waits for it — is announced until it is handed out`() {
            // ----- Arrange -----
            val before = launcher.hasInterruptedRedirect.value

            // ----- Act -----
            launcher.onRedirect(url = REDIRECT)
            val whileKept = launcher.hasInterruptedRedirect.value

            launcher.consumeInterruptedRedirect()
            val afterHandOut = launcher.hasInterruptedRedirect.value

            // ----- Assert -----
            before.shouldBeFalse()
            whileKept.shouldBeTrue()
            afterHandOut.shouldBeFalse()
        }

        @Test
        fun `redirect arrives after the reader came back without finishing — is kept for the next sign-in`() = runTest {
            // ----- Arrange -----
            val launched = async { launcher.launch(authorizationUrl = AUTHORIZATION_URL) }

            runCurrent()
            launcher.onAppResumed()
            launched.await()

            // ----- Act -----
            launcher.onRedirect(url = REDIRECT)

            // ----- Assert -----
            launcher.consumeInterruptedRedirect() shouldBe REDIRECT
        }

        @Test
        fun `deep link that only starts like the redirect — is not handled and not kept`() {
            // ----- Arrange -----
            val url = "softcover://oauth/callback-elsewhere?code=the-code"

            // ----- Act -----
            val handled = launcher.onRedirect(url = url)

            // ----- Assert -----
            handled.shouldBeFalse()
            launcher.consumeInterruptedRedirect().shouldBeNull()
        }

        @Test
        fun `another deep link — is not handled and not kept`() {
            // ----- Arrange -----
            val url = "softcover://open/focus"

            // ----- Act -----
            val handled = launcher.onRedirect(url = url)

            // ----- Assert -----
            handled.shouldBeFalse()
            launcher.consumeInterruptedRedirect().shouldBeNull()
        }
    }
}

package nl.rhaydus.softcover.core.diagnostics.data

import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.loggerConfigInit
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import nl.rhaydus.softcover.core.diagnostics.data.datasource.DiagnosticLogLocalDataSourceImpl
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.time.Clock
import kotlin.time.Instant

class DiagnosticLogWriterTest {
    @TempDir
    lateinit var directory: File

    private val dispatcher = StandardTestDispatcher()

    private lateinit var localDataSource: DiagnosticLogLocalDataSourceImpl
    private lateinit var writer: DiagnosticLogWriter
    private lateinit var logger: Logger

    @BeforeEach
    fun setUp() {
        localDataSource = DiagnosticLogLocalDataSourceImpl(
            fileSystem = FileSystem.SYSTEM,
            path = directory.toOkioPath() / "diagnostic.log",
        ).apply { setRecording(enabled = true) }

        writer = DiagnosticLogWriter(
            localDataSource = localDataSource,
            clock = object : Clock {
                override fun now(): Instant = Instant.parse("2026-12-03T08:24:17.123Z")
            },
            timeZone = TimeZone.UTC,
            ioDispatcher = dispatcher,
        )

        logger = Logger(
            config = loggerConfigInit(writer),
            tag = "Test",
        )
    }

    @Nested
    inner class Log {
        @Test
        fun `writes a stamped line per entry with the trace indented below it`() {
            // ----- Arrange -----
            val failure = IllegalStateException("boom")

            // ----- Act -----
            logger.i { "LibraryScreenModel › start" }
            logger.e(failure) { "Sync failed" }
            writer.flush()

            // ----- Assert -----
            val lines = localDataSource.read().orEmpty().lines()

            lines[0] shouldBe "2026-12-03 08:24:17.123 I LibraryScreenModel › start"
            lines[1] shouldBe "2026-12-03 08:24:17.123 E Sync failed"
            lines[2] shouldBe "  java.lang.IllegalStateException: boom"
            lines[3] shouldStartWith "  at "
        }

        @Test
        fun `skips debug lines`() {
            // ----- Arrange -----
            val message = "noise"

            // ----- Act -----
            logger.d { message }
            writer.flush()

            // ----- Assert -----
            localDataSource.read().shouldBeNull()
        }

        @Test
        fun `redacts tokens and email addresses`() {
            // ----- Arrange -----
            val message = "sent Bearer abc.def for reader@example.com eyJhbGc.eyJzdWI.sig"

            // ----- Act -----
            logger.w { message }
            writer.flush()

            // ----- Assert -----
            localDataSource.read() shouldBe
                "2026-12-03 08:24:17.123 W sent Bearer [redacted] for [redacted email] [redacted token]\n"
        }

        @Test
        fun `redacts cookie and authorization headers to the end of the line`() {
            // ----- Arrange -----
            val cookie = "Cookie: theme=dark; session=XYZ"
            val setCookie = "Set-Cookie: sid=abc; Path=/; HttpOnly"
            val authorization = "Authorization: Basic dXNlcjpwYXNz extra"

            // ----- Act -----
            logger.w { cookie }
            logger.w { setCookie }
            logger.w { authorization }
            writer.flush()

            // ----- Assert -----
            localDataSource.read() shouldBe "2026-12-03 08:24:17.123 W Cookie: [redacted]\n" +
                "2026-12-03 08:24:17.123 W Set-Cookie: [redacted]\n" +
                "2026-12-03 08:24:17.123 W Authorization: [redacted]\n"
        }

        @Test
        fun `redacts credentials in a url`() {
            // ----- Arrange -----
            val message = "GET https://reader:hunter2@api.hardcover.app/v1/graphql"

            // ----- Act -----
            logger.w { message }
            writer.flush()

            // ----- Assert -----
            localDataSource.read() shouldBe
                "2026-12-03 08:24:17.123 W GET https://[redacted]@api.hardcover.app/v1/graphql\n"
        }

        @Test
        fun `skips every line while the log is off`() {
            // ----- Arrange -----
            localDataSource.setRecording(enabled = false)

            // ----- Act -----
            logger.e(IllegalStateException("boom")) { "Sync failed" }
            writer.flush()

            // ----- Assert -----
            writer.isLoggable(
                tag = "Test",
                severity = Severity.Error,
            ) shouldBe false

            localDataSource.read().shouldBeNull()
        }

        @Test
        fun `redacts Hardcover OAuth tokens and the authorization code of a redirect`() {
            // ----- Arrange -----
            val message = "stored hc_at_abc-123 and hc_rt_def.456 from softcover://oauth/callback?code=xyz789&state=s1 " +
                "code_verifier=v3r1f13r statusCode=401"

            // ----- Act -----
            logger.w { message }
            writer.flush()

            // ----- Assert -----
            localDataSource.read() shouldBe "2026-12-03 08:24:17.123 W stored [redacted token] and [redacted token] from " +
                "softcover://oauth/callback?code=[redacted]&state=s1 code_verifier=[redacted] statusCode=401\n"
        }

        @Test
        fun `redacts secret key-value pairs`() {
            // ----- Arrange -----
            val message = "access_token=abc123&api_key: \"k-9\" secret=s3 password=hunter2 Cookie: session=xyz"

            // ----- Act -----
            logger.w { message }
            writer.flush()

            // ----- Assert -----
            localDataSource.read() shouldBe "2026-12-03 08:24:17.123 W access_token=[redacted]&api_key: \"[redacted]\" " +
                "secret=[redacted] password=[redacted] Cookie: [redacted]\n"
        }
    }

    @Nested
    inner class Start {
        @Test
        fun `writes queued entries off the logging thread`() = runTest(dispatcher) {
            // ----- Arrange -----
            writer.start(scope = backgroundScope)

            // ----- Act -----
            logger.i { "LibraryScreenModel › start" }
            runCurrent()

            // ----- Assert -----
            localDataSource.read() shouldBe "2026-12-03 08:24:17.123 I LibraryScreenModel › start\n"
        }

        @Test
        fun `leaves the file untouched until the queue drains`() = runTest(dispatcher) {
            // ----- Arrange -----
            writer.start(scope = backgroundScope)

            // ----- Act -----
            logger.i { "LibraryScreenModel › start" }

            // ----- Assert -----
            localDataSource.read().shouldBeNull()
        }
    }
}

package nl.rhaydus.softcover.core.diagnostics.data.datasource

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DiagnosticLogLocalDataSourceImplTest {
    @TempDir
    lateinit var directory: File

    private fun recordingDataSource(capBytes: Long = 1024): DiagnosticLogLocalDataSourceImpl = DiagnosticLogLocalDataSourceImpl(
        fileSystem = FileSystem.SYSTEM,
        path = directory.toOkioPath() / "logs" / "diagnostic.log",
        capBytes = capBytes,
    ).apply { setRecording(enabled = true) }

    @Nested
    inner class Append {
        @Test
        fun `creates the file and adds each entry after the last`() {
            // ----- Arrange -----
            val dataSource = recordingDataSource()

            // ----- Act -----
            dataSource.append("2026-12-03 08:00:00.000 I first\n")
            dataSource.append("2026-12-03 08:00:01.000 I second\n")

            // ----- Assert -----
            dataSource.read() shouldBe "2026-12-03 08:00:00.000 I first\n2026-12-03 08:00:01.000 I second\n"
        }

        @Test
        fun `keeps the newer half from the first whole entry once past the cap`() {
            // ----- Arrange -----
            val dataSource = recordingDataSource(capBytes = 160)

            val entries = listOf("failure 0 with a longer message", "failure 1", "failure 2", "failure 3")
                .mapIndexed { second, message -> "2026-12-03 08:00:0$second.000 E $message\n  at Frame.call\n" }

            // ----- Act -----
            entries.forEach(dataSource::append)

            // ----- Assert -----
            dataSource.read() shouldBe entries[2] + entries[3]
        }

        @Test
        fun `writes nothing before recording is switched on`() {
            // ----- Arrange -----
            val dataSource = DiagnosticLogLocalDataSourceImpl(
                fileSystem = FileSystem.SYSTEM,
                path = directory.toOkioPath() / "diagnostic.log",
            )

            // ----- Act -----
            dataSource.append("2026-12-03 08:00:00.000 I unheard\n")

            // ----- Assert -----
            dataSource.read().shouldBeNull()
        }
    }

    @Nested
    inner class SetRecording {
        @Test
        fun `switching off deletes the log and stops further entries`() {
            // ----- Arrange -----
            val dataSource = recordingDataSource()

            dataSource.append("2026-12-03 08:00:00.000 I before\n")

            // ----- Act -----
            dataSource.setRecording(enabled = false)

            dataSource.append("2026-12-03 08:00:01.000 I after\n")

            // ----- Assert -----
            dataSource.read().shouldBeNull()
        }
    }
}

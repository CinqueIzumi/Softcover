package nl.rhaydus.softcover.core.diagnostics.data.repository

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.diagnostics.data.datasource.DiagnosticLogLocalDataSourceImpl
import nl.rhaydus.softcover.core.domain.app.AppVersionInfo
import nl.rhaydus.softcover.core.domain.app.AppVersionProvider
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DiagnosticLogRepositoryImplTest {
    @TempDir
    lateinit var directory: File

    private val dispatcher = StandardTestDispatcher()

    private val appVersionProvider: AppVersionProvider = mockk()

    private lateinit var localDataSource: DiagnosticLogLocalDataSourceImpl
    private lateinit var repository: DiagnosticLogRepositoryImpl

    @BeforeEach
    fun setUp() {
        every {
            appVersionProvider.versionInfo
        } returns AppVersionInfo(
            name = "3.3.0",
            code = 120,
        )

        localDataSource = DiagnosticLogLocalDataSourceImpl(
            fileSystem = FileSystem.SYSTEM,
            path = directory.toOkioPath() / "diagnostic.log",
        )

        repository = DiagnosticLogRepositoryImpl(
            localDataSource = localDataSource,
            deviceInfoDataSource = { listOf("Android 16 (SDK 36)") },
            appVersionProvider = appVersionProvider,
            dispatchers = AppDispatchers(
                main = dispatcher,
                io = dispatcher,
                default = dispatcher,
            ),
        )
    }

    @Nested
    inner class SetRecording {
        @Test
        fun `switching off deletes the log`() = runTest(dispatcher) {
            // ----- Arrange -----
            repository.setRecording(enabled = true)

            localDataSource.append("2026-12-03 08:24:17.123 I before\n")

            // ----- Act -----
            repository.setRecording(enabled = false)

            // ----- Assert -----
            localDataSource.read().shouldBeNull()
        }
    }

    @Nested
    inner class Report {
        @Test
        fun `puts the version and device header above the log`() = runTest(dispatcher) {
            // ----- Arrange -----
            repository.setRecording(enabled = true)

            localDataSource.append("2026-12-03 08:24:17.123 I LibraryScreenModel › start\n")

            // ----- Act -----
            val report = repository.report()

            // ----- Assert -----
            report shouldBe
                "Softcover 3.3.0 (120)\nAndroid 16 (SDK 36)\n\n2026-12-03 08:24:17.123 I LibraryScreenModel › start\n"
        }

        @Test
        fun `redacts the device header`() = runTest(dispatcher) {
            // ----- Arrange -----
            val reportingRepository = DiagnosticLogRepositoryImpl(
                localDataSource = localDataSource,
                deviceInfoDataSource = { listOf("Previous run ended: crash for reader@example.com") },
                appVersionProvider = appVersionProvider,
                dispatchers = AppDispatchers(
                    main = dispatcher,
                    io = dispatcher,
                    default = dispatcher,
                ),
            )

            // ----- Act -----
            val report = reportingRepository.report()

            // ----- Assert -----
            report shouldBe "Softcover 3.3.0 (120)\nPrevious run ended: crash for [redacted email]\n\n"
        }
    }
}

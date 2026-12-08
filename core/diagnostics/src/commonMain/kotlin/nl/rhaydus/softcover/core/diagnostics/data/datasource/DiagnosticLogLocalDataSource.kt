package nl.rhaydus.softcover.core.diagnostics.data.datasource

import okio.FileSystem
import okio.Path
import okio.buffer
import okio.use
import kotlin.concurrent.Volatile

internal interface DiagnosticLogLocalDataSource {
    val isRecording: Boolean

    fun append(text: String)

    fun read(): String?

    fun setRecording(enabled: Boolean)
}

internal class DiagnosticLogLocalDataSourceImpl(
    private val fileSystem: FileSystem,
    private val path: Path,
    private val capBytes: Long = CAP_BYTES,
) : DiagnosticLogLocalDataSource {
    @Volatile
    override var isRecording = false
        private set

    override fun append(text: String): Unit = withLogFileLock {
        if (isRecording.not()) return@withLogFileLock

        path.parent?.let(fileSystem::createDirectories)

        fileSystem.appendingSink(path).buffer().use { it.writeUtf8(text) }

        val size = fileSystem.metadata(path).size ?: return@withLogFileLock

        if (size > capBytes) keepNewerHalf()
    }

    override fun read(): String? = withLogFileLock {
        if (fileSystem.exists(path).not()) return@withLogFileLock null

        fileSystem.read(path) { readUtf8() }
    }

    override fun setRecording(enabled: Boolean): Unit = withLogFileLock {
        isRecording = enabled

        if (enabled.not()) fileSystem.delete(path)
    }

    private fun keepNewerHalf() {
        val text = fileSystem.read(path) { readUtf8() }
        val half = text.substring(text.length / 2)
        val firstEntry = ENTRY_START.find(half)?.range?.first ?: half.length

        val trimmed = path.parent?.div("${path.name}.trim") ?: return

        fileSystem.write(trimmed) { writeUtf8(half.substring(firstEntry)) }

        fileSystem.atomicMove(
            source = trimmed,
            target = path,
        )
    }

    private companion object {
        const val CAP_BYTES = 1024L * 1024
        val ENTRY_START = Regex("(?m)^\\d{4}-\\d{2}-\\d{2} ")
    }
}

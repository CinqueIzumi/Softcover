package nl.rhaydus.softcover.core.diagnostics.data.datasource

private val lock = Any()

internal actual fun <T> withLogFileLock(block: () -> T): T = synchronized(
    lock,
    block,
)

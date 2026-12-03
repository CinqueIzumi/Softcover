package nl.rhaydus.softcover.core.diagnostics.data.datasource

import platform.Foundation.NSLock

private val lock = NSLock()

internal actual fun <T> withLogFileLock(block: () -> T): T {
    lock.lock()

    return try {
        block()
    } finally {
        lock.unlock()
    }
}

package nl.rhaydus.softcover.core.diagnostics.data.datasource

internal expect fun <T> withLogFileLock(block: () -> T): T

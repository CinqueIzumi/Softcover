package nl.rhaydus.softcover.core.network.cache

internal actual fun platformMemoryLimitBytes(): Long = Runtime.getRuntime().maxMemory()

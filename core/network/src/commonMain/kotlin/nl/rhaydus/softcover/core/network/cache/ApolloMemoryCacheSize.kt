package nl.rhaydus.softcover.core.network.cache

private const val MAX_APOLLO_MEMORY_CACHE_BYTES = 10 * 1024 * 1024
private const val HEAP_SHARE_DIVISOR = 32

internal expect fun platformMemoryLimitBytes(): Long

internal fun apolloMemoryCacheBytes(memoryLimitBytes: Long): Int =
    (memoryLimitBytes / HEAP_SHARE_DIVISOR)
        .coerceAtMost(MAX_APOLLO_MEMORY_CACHE_BYTES.toLong())
        .toInt()

package nl.rhaydus.softcover.core.network.cache

import platform.Foundation.NSProcessInfo

internal actual fun platformMemoryLimitBytes(): Long = NSProcessInfo.processInfo.physicalMemory.toLong()

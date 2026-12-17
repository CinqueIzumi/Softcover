package nl.rhaydus.softcover.core.database.privaterecord

import platform.Foundation.NSFileManager

internal actual fun fileExists(path: String): Boolean = NSFileManager.defaultManager.fileExistsAtPath(path = path)

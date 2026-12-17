package nl.rhaydus.softcover.core.database.privaterecord

import java.io.File

internal actual fun fileExists(path: String): Boolean = File(path).exists()

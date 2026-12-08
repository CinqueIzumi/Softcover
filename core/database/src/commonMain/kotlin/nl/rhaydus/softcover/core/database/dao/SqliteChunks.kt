package nl.rhaydus.softcover.core.database.dao

private const val SQLITE_VARIABLE_CHUNK: Int = 500

internal fun Collection<Int>.chunkedForSqlite(): List<List<Int>> = distinct().chunked(SQLITE_VARIABLE_CHUNK)

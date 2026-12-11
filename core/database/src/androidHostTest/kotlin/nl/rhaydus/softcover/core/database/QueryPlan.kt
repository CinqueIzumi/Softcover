package nl.rhaydus.softcover.core.database

import androidx.room.useReaderConnection

internal suspend fun SoftcoverDatabase.queryPlan(sql: String): List<String> = useReaderConnection { connection ->
    connection.usePrepared("EXPLAIN QUERY PLAN $sql") { statement ->
        buildList { while (statement.step()) add(statement.getText(3)) }
    }
}

internal fun List<String>.fullScans(): List<String> = filter { it.startsWith("SCAN ") && " USING " !in it }

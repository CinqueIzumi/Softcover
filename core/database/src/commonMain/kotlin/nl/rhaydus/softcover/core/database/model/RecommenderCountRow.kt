package nl.rhaydus.softcover.core.database.model

data class RecommenderCountRow(
    val recommenderId: Long,
    val bookCount: Int,
)

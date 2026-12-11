package nl.rhaydus.softcover.core.database.model

data class ShelfSummaryRow(
    val maxRating: Double,
    val hasOwned: Boolean,
    val hasInProgress: Boolean,
    val hasFinished: Boolean,
    val hasDeadline: Boolean,
)

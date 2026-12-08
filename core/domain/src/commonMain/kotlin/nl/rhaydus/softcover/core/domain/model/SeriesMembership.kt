package nl.rhaydus.softcover.core.domain.model

data class SeriesMembership(
    val series: BookSeries,
    val positions: List<Double>,
) {
    val positionDisplay: String?
        get() = positions.toPositionDisplay()
}

internal fun List<Double>.toPositionDisplay(): String? {
    if (isEmpty()) return null

    val first = first().formatPosition()

    if (size == 1) return first

    return "$first-${last().formatPosition()}"
}

private fun Double.formatPosition(): String = if (this % 1.0 == 0.0) toInt().toString() else toString()

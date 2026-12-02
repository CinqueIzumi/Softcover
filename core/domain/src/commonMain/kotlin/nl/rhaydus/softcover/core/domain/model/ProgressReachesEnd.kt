package nl.rhaydus.softcover.core.domain.model

/** Whether moving to [newSeconds], or else [newPage], finishes the current edition. */
fun Book.progressReachesEnd(
    newPage: Int?,
    newSeconds: Int?,
): Boolean {
    val edition: BookEdition = currentEdition ?: return false

    return when {
        newSeconds != null -> edition.audioSeconds?.let { newSeconds >= it } == true
        newPage != null -> newPage == edition.pages
        else -> false
    }
}

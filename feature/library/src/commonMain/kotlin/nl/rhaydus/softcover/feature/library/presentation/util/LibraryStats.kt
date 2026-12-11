package nl.rhaydus.softcover.feature.library.presentation.util

internal fun formatBookCount(count: Int): String = when (count) {
    1 -> "1 title"
    else -> "$count titles"
}

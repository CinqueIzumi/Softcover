package nl.rhaydus.softcover.core.component.yourcopy

import androidx.compose.runtime.Immutable

@Immutable
sealed interface YourCopyTrailing {
    data class Text(val text: String) : YourCopyTrailing

    data object Chevron : YourCopyTrailing
}

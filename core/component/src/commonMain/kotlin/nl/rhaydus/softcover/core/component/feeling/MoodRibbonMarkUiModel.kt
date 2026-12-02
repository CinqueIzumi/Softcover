package nl.rhaydus.softcover.core.component.feeling

import androidx.compose.runtime.Immutable

/** A mood at [position], a fraction of the bar from 0 to 1. A null [strength] draws a lighter dot. */
@Immutable
data class MoodRibbonMarkUiModel(
    val word: String,
    val position: Float,
    val strength: Int?,
)

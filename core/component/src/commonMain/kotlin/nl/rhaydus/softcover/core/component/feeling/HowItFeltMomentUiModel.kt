package nl.rhaydus.softcover.core.component.feeling

import androidx.compose.runtime.Immutable

/** A mood the reader marked at one point in the book; [at] is the position, such as "62%". */
@Immutable
data class HowItFeltMomentUiModel(
    val id: String,
    val at: String,
    val label: String,
    val strength: Int?,
)

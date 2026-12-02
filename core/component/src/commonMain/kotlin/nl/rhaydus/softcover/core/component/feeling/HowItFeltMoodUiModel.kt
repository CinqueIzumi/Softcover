package nl.rhaydus.softcover.core.component.feeling

import androidx.compose.runtime.Immutable

/** A mood the reader gave the whole book. A null [strength] draws no number and no fill. */
@Immutable
data class HowItFeltMoodUiModel(
    val key: String,
    val label: String,
    val strength: Int?,
)

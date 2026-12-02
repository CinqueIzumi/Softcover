package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList

/**
 * The By kind of book block. [cells] holds the kinds with enough books, Character-driven first;
 * [emptyLine] is set only when it is empty, and [footnote] names the kinds left out, null when none are.
 */
@Immutable
internal data class RatingsKindBlockUiModel(
    val title: String,
    val caption: String,
    val cells: ImmutableList<VersusCellUiModel>,
    val emptyLine: String?,
    val footnote: String?,
)

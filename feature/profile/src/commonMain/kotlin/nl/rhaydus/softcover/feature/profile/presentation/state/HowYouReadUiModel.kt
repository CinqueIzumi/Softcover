package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable

/**
 * The How you read and Moods you reach for blocks of chapter 03. A null block has no answers in scope and is
 * hidden; [emptyLine] is set instead of all four when none has, and the loading stand-in has none.
 */
@Immutable
internal data class HowYouReadUiModel(
    val split: ChartBlockUiModel?,
    val pace: ChartBlockUiModel?,
    val writing: WritingBlockUiModel?,
    val moods: MoodsBlockUiModel?,
    val emptyLine: String?,
    val isLoading: Boolean,
)

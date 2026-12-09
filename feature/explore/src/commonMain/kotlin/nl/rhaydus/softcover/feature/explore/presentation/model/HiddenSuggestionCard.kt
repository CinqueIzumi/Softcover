package nl.rhaydus.softcover.feature.explore.presentation.model

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.component.bookcard.BookCardUiModel
import nl.rhaydus.softcover.feature.explore.presentation.action.HiddenSuggestionsAction

@Immutable
internal data class HiddenSuggestionCard(
    val model: BookCardUiModel,
    val restore: HiddenSuggestionsAction,
)

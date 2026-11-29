package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import nl.rhaydus.softcover.core.component.bookcard.BookCardUiModel
import nl.rhaydus.softcover.core.component.button.PillButtonUiModel

@Immutable
internal data class RecommenderGroupUiModel(
    val group: RecommenderGroup,
    val title: String,
    val cards: ImmutableList<BookCardUiModel>,
    val toggle: PillButtonUiModel?,
)

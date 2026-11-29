package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import nl.rhaydus.softcover.core.component.header.PageMastheadUiModel

@Immutable
internal data class RecommenderContentUiModel(
    val masthead: PageMastheadUiModel,
    val note: String?,
    val recordLine: String,
    val editDescription: String,
    val groups: ImmutableList<RecommenderGroupUiModel>,
)

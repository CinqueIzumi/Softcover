package nl.rhaydus.softcover.feature.reading.presentation.state

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import nl.rhaydus.softcover.core.component.cover.CoverUiModel
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel

@Immutable
internal data class OnHoldFoldUiModel(
    val header: SectionHeaderUiModel,
    val fanCovers: ImmutableList<CoverUiModel>,
    val folded: Boolean,
    val contentDescription: String,
    val stateDescription: String,
)

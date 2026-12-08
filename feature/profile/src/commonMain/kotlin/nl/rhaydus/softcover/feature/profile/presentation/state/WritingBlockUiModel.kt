package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.component.chip.ChipSet

@Immutable
internal data class WritingBlockUiModel(
    val title: String,
    val styles: ChipSet<Unit>,
    val flags: ChipSet<Unit>,
    val caption: String,
)

package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.component.chart.ScoreBarsUiModel

@Immutable
internal data class MoodsBlockUiModel(
    val title: String,
    val caption: String,
    val bars: ScoreBarsUiModel,
)

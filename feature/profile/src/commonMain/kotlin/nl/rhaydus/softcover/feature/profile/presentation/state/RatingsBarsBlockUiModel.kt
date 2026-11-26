package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.component.chart.ScoreBarsUiModel

/**
 * A By pace or By mood block. [emptyLine] is set only when [bars] has no rows; [footnote] names the
 * groups left out, null when none are.
 */
@Immutable
internal data class RatingsBarsBlockUiModel(
    val title: String,
    val caption: String,
    val bars: ScoreBarsUiModel,
    val emptyLine: String?,
    val footnote: String?,
)

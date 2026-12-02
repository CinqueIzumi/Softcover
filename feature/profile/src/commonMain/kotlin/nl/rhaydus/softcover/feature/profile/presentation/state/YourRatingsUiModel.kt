package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel

/** The Your ratings chapter below its histogram. */
@Immutable
internal data class YourRatingsUiModel(
    val header: SectionHeaderUiModel,
    val kind: RatingsKindBlockUiModel,
    val pace: RatingsBarsBlockUiModel,
    val mood: RatingsBarsBlockUiModel,
    val isLoading: Boolean,
)

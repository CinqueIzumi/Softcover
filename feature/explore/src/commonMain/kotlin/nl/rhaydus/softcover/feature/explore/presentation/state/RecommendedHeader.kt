package nl.rhaydus.softcover.feature.explore.presentation.state

import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.domain.model.SystemVibe

internal fun SystemVibe.toRecommendedHeader(
    isLoading: Boolean,
    isPreparing: Boolean = false,
): SectionHeaderUiModel = when (this) {
    SystemVibe.Recommendations -> SectionHeaderUiModel.Section(
        eyebrow = "Recommended for you",
        headline = "Based on what you've read",
        description = PREPARING_DESCRIPTION.takeIf { isPreparing },
        isLoading = isLoading,
    )

    SystemVibe.TopPicks -> SectionHeaderUiModel.Section(
        eyebrow = "Top picks",
        headline = "Popular with readers right now",
        description = PREPARING_DESCRIPTION.takeIf { isPreparing },
        isLoading = isLoading,
    )
}

private const val PREPARING_DESCRIPTION = "Hardcover is still preparing your recommendations. Check back later."

package nl.rhaydus.softcover.feature.library.presentation.state

import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.domain.model.SystemVibe

internal fun SystemVibe.toRecommendedHeader(
    isLoading: Boolean,
    isPreparing: Boolean = false,
): SectionHeaderUiModel = when (this) {
    SystemVibe.Recommendations -> SectionHeaderUiModel.Section(
        eyebrow = "Not on your shelf yet",
        headline = "Recommended for you",
        description = PREPARING_DESCRIPTION.takeIf { isPreparing },
        isLoading = isLoading,
    )

    SystemVibe.TopPicks -> SectionHeaderUiModel.Section(
        eyebrow = "Not on your shelf yet",
        headline = "Top picks",
        description = PREPARING_DESCRIPTION.takeIf { isPreparing },
        isLoading = isLoading,
    )
}

private const val PREPARING_DESCRIPTION = "Hardcover is still preparing your recommendations. Check back later."

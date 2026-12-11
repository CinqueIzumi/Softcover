package nl.rhaydus.softcover.core.uibinding.vibe

import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.domain.model.SystemVibe
import nl.rhaydus.softcover.core.domain.model.SystemVibeDetails

fun SystemVibeDetails?.toSectionHeader(
    vibe: SystemVibe,
    isPreparing: Boolean,
): SectionHeaderUiModel {
    val shown = this ?: vibe.standIn()

    return SectionHeaderUiModel.Section(
        eyebrow = shown.title,
        headline = shown.description,
        description = PREPARING_DESCRIPTION.takeIf { isPreparing },
        isLoading = this == null,
    )
}

private fun SystemVibe.standIn(): SystemVibeDetails = when (this) {
    SystemVibe.Recommendations -> SystemVibeDetails(
        title = "Recommendations",
        description = "Books picked for you based on your reading history.",
    )

    SystemVibe.TopPicks -> SystemVibeDetails(
        title = "Top Picks",
        description = "The most popular books we think you'll love.",
    )
}

private const val PREPARING_DESCRIPTION = "Hardcover is still preparing your recommendations. Check back later."

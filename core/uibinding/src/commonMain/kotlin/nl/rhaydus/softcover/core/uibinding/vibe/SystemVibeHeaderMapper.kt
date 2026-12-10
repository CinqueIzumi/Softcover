package nl.rhaydus.softcover.core.uibinding.vibe

import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.domain.model.SystemVibeDetails

fun SystemVibeDetails?.toSectionHeader(isPreparing: Boolean): SectionHeaderUiModel = SectionHeaderUiModel.Section(
    eyebrow = this?.title ?: STAND_IN_TITLE,
    headline = if (this == null) STAND_IN_DESCRIPTION else description,
    description = PREPARING_DESCRIPTION.takeIf { isPreparing },
    isLoading = this == null,
)

private const val STAND_IN_TITLE = "Recommendations"
private const val STAND_IN_DESCRIPTION = "Books picked for you based on your reading history."
private const val PREPARING_DESCRIPTION = "Hardcover is still preparing your recommendations. Check back later."

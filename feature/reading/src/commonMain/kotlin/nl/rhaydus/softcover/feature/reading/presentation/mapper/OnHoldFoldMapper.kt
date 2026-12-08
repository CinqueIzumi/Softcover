package nl.rhaydus.softcover.feature.reading.presentation.mapper

import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.softcover.core.component.cover.CoverVariant
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.uibinding.cover.toCoverUiModel
import nl.rhaydus.softcover.feature.reading.presentation.state.OnHoldFoldUiModel

private const val FAN_COVER_COUNT = 3

internal fun List<Book>.toOnHoldFold(folded: Boolean): OnHoldFoldUiModel {
    val count = when (size) {
        1 -> "1 book"
        else -> "$size books"
    }

    return OnHoldFoldUiModel(
        header = SectionHeaderUiModel.Section(
            eyebrow = "On hold · $count",
            headline = "Set aside for now",
        ),
        fanCovers = take(FAN_COVER_COUNT)
            .map { book -> book.toCoverUiModel(variant = CoverVariant.StackedJacket) }
            .toImmutableList(),
        folded = folded,
        contentDescription = "On hold, $count",
        stateDescription = if (folded) "Folded" else "Open",
    )
}

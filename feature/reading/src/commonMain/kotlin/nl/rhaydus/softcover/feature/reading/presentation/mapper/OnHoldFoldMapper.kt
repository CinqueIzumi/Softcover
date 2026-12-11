package nl.rhaydus.softcover.feature.reading.presentation.mapper

import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.softcover.core.component.cover.CoverVariant
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.uibinding.cover.toCoverUiModel
import nl.rhaydus.softcover.feature.reading.presentation.state.OnHoldFoldUiModel

internal const val FAN_COVER_COUNT = 3

internal fun onHoldFoldFor(
    bookCount: Int,
    fanBooks: List<Book>,
    folded: Boolean,
): OnHoldFoldUiModel {
    val count = when (bookCount) {
        1 -> "1 book"
        else -> "$bookCount books"
    }

    return OnHoldFoldUiModel(
        header = SectionHeaderUiModel.Section(
            eyebrow = "On hold · $count",
            headline = "Set aside for now",
        ),
        fanCovers = fanBooks
            .take(FAN_COVER_COUNT)
            .map { book -> book.toCoverUiModel(variant = CoverVariant.StackedJacket) }
            .toImmutableList(),
        folded = folded,
        contentDescription = "On hold, $count",
        stateDescription = if (folded) "Folded" else "Open",
    )
}

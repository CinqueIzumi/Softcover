package nl.rhaydus.softcover.feature.explore.presentation.mapper

import kotlinx.collections.immutable.persistentListOf
import nl.rhaydus.softcover.core.component.sheet.SheetActionRowUiModel
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.feature.explore.domain.model.SeriesSuggestion
import nl.rhaydus.softcover.feature.explore.presentation.model.ContinueSeriesDismissalKind
import nl.rhaydus.softcover.feature.explore.presentation.model.ContinueSeriesMenuSheetUiModel
import nl.rhaydus.softcover.feature.explore.presentation.state.continueSeriesMenuSheetScaffoldFor

/** The up-next menu for [suggestion]: hide just this title, or hide the whole series that suggested it. */
internal fun continueSeriesMenuSheetFor(suggestion: SeriesSuggestion): ContinueSeriesMenuSheetUiModel {
    return ContinueSeriesMenuSheetUiModel(
        bookId = suggestion.book.id,
        scaffold = continueSeriesMenuSheetScaffoldFor(suggestion = suggestion),
        options = persistentListOf(
            SheetActionRowUiModel(
                icon = SoftcoverIcon.VisibilityOff,
                label = "Hide this book",
                description = "Just this title stops showing up here",
                key = ContinueSeriesDismissalKind.THIS_BOOK,
            ),
            SheetActionRowUiModel(
                icon = SoftcoverIcon.LibraryBooks,
                label = "Hide everything from ${suggestion.membership.series.name}",
                description = "Hide every book in this series from Up next",
                key = ContinueSeriesDismissalKind.WHOLE_SERIES,
            ),
        ),
    )
}

package nl.rhaydus.softcover.feature.explore.presentation.state

import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetFooterButton
import nl.rhaydus.softcover.core.component.sheet.SheetFooterUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetHeaderUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldUiModel
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.feature.explore.domain.model.SeriesSuggestion

internal fun becauseYouReadGenreSheetScaffold(): SheetScaffoldUiModel = SheetScaffoldUiModel(
    header = SheetHeaderUiModel(
        section = SectionHeaderUiModel.Section(
            eyebrow = "Genre",
            headline = "Pick a genre",
        ),
    ),
)

internal fun recommendedMenuSheetScaffoldFor(
    book: Book,
    eyebrow: String,
): SheetScaffoldUiModel = SheetScaffoldUiModel(
    header = SheetHeaderUiModel(
        section = SectionHeaderUiModel.Section(
            eyebrow = eyebrow,
            headline = book.displayTitle,
        ),
    ),
    footer = SheetFooterUiModel.Stacked(
        primary = null,
        secondary = SheetFooterButton(
            label = "Cancel",
            dismissesSheet = true,
        ),
    ),
)

internal fun continueSeriesMenuSheetScaffoldFor(suggestion: SeriesSuggestion): SheetScaffoldUiModel = SheetScaffoldUiModel(
    header = SheetHeaderUiModel(
        section = SectionHeaderUiModel.Section(
            eyebrow = suggestion.membership.series.name,
            headline = suggestion.book.displayTitle,
        ),
    ),
    footer = SheetFooterUiModel.Stacked(
        primary = null,
        secondary = SheetFooterButton(
            label = "Cancel",
            dismissesSheet = true,
        ),
    ),
)

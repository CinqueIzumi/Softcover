package nl.rhaydus.softcover.core.component.progress

import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetFooterButton
import nl.rhaydus.softcover.core.component.sheet.SheetFooterEmphasis
import nl.rhaydus.softcover.core.component.sheet.SheetFooterUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetHeaderUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldUiModel
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon

/**
 * The question asked before a progress update marks a book read: the whole question is the header and the
 * footer, so it needs no body. The primary button marks the book read and closes the sheet; the secondary
 * cancels, keeping the sheet open on the entry.
 */
fun finishQuestionScaffold(
    bookTitle: String,
    isTimed: Boolean,
): SheetScaffoldUiModel = SheetScaffoldUiModel(
    header = SheetHeaderUiModel(
        section = SectionHeaderUiModel.Section(
            eyebrow = if (isTimed) "The final minute" else "The last page",
            headline = "Finished $bookTitle?",
            description = "Marking it read moves it from Reading to your Read shelf.",
        ),
    ),
    footer = SheetFooterUiModel.Stacked(
        primary = SheetFooterButton(
            label = "Mark as read",
            dismissesSheet = true,
            icon = SoftcoverIcon.Check,
        ),
        secondary = SheetFooterButton(
            label = "Cancel",
            dismissesSheet = false,
            emphasis = SheetFooterEmphasis.Outlined,
        ),
    ),
)

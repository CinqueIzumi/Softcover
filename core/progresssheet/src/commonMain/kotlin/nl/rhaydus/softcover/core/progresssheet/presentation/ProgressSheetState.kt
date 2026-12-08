package nl.rhaydus.softcover.core.progresssheet.presentation

import kotlinx.datetime.LocalDateTime
import nl.rhaydus.softcover.core.component.progress.ProgressSheetStage
import nl.rhaydus.softcover.core.component.progress.ProgressSheetTab
import nl.rhaydus.softcover.core.component.progress.ProgressSheetUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.uibinding.progress.ProgressTimeDraft

data class ProgressSheetState(
    val requested: Boolean = false,
    val tab: ProgressSheetTab = ProgressSheetTab.PAGE,

    /** The reader's uncommitted time entry; `null` seeds the sheet's fields from the book. */
    val timeDraft: ProgressTimeDraft? = null,

    /** The reader's uncommitted hero number on the showing Page or Percentage tab; `null` seeds it from the book. */
    val numberDraft: String? = null,

    /** The reader's backdate for the next logged action; `null` is "just now". */
    val readAt: LocalDateTime? = null,

    val confirmFinish: Boolean = false,

    val stage: ProgressSheetStage = ProgressSheetStage.ENTRY,

    val session: SheetSession<ProgressSheetUiModel, Nothing> = SheetSession.Closed,
) {
    fun opened(): ProgressSheetState = copy(
        requested = true,
        numberDraft = null,
        readAt = null,
        stage = ProgressSheetStage.ENTRY,
    )

    /** A number typed on one tab means nothing on another, so selecting a tab other than the one shown drops the draft. */
    fun withTab(
        tab: ProgressSheetTab,
        shownTab: ProgressSheetTab,
    ): ProgressSheetState = copy(
        tab = tab,
        numberDraft = numberDraft.takeIf { tab == shownTab },
    )
}

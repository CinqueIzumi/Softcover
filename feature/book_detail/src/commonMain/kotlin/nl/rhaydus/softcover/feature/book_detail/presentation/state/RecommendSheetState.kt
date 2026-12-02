package nl.rhaydus.softcover.feature.book_detail.presentation.state

import nl.rhaydus.softcover.core.component.sheet.SheetSession

/** Non-null [draft] exactly while the recommend sheet is requested. */
internal data class RecommendSheetState(
    val draft: RecommendDraft? = null,
    val sheet: SheetSession<RecommendSheetUiModel, Nothing> = SheetSession.Closed,
) {
    fun withDraft(transform: (RecommendDraft) -> RecommendDraft): RecommendSheetState =
        copy(draft = draft?.let(transform))
}

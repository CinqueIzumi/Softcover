package nl.rhaydus.softcover.feature.book_detail.presentation.state

import nl.rhaydus.softcover.core.domain.model.DidNotFinishReason

internal data class DidNotFinishReasonDraft(
    val reasons: Set<DidNotFinishReason>,
    val ownWords: String,
    val opened: DidNotFinishReasonDraft? = null,
) {
    val changed: Boolean
        get() = opened != null && copy(opened = null) != opened

    fun asOpened(): DidNotFinishReasonDraft = copy(opened = this)
}

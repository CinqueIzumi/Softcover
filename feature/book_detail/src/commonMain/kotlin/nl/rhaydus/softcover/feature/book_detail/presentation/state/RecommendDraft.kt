package nl.rhaydus.softcover.feature.book_detail.presentation.state

internal data class RecommendDraft(
    val selectedKeys: Set<String>,
    val notes: Map<String, String>,
    val addedPeople: List<RecommendAddedPerson>,
    val body: RecommendBody,
    val opened: RecommendDraft? = null,
) {
    val changed: Boolean
        get() = opened != null && copy(
            opened = null,
            body = opened.body,
        ) != opened

    fun asOpened(): RecommendDraft = copy(opened = this)
}

package nl.rhaydus.softcover.feature.book_detail.presentation.state

internal data class WhereYouGotItDraft(
    val source: WhereYouGotItSource,
    val amountText: String,
    val currencyCode: String,
    val amountError: String?,
    val body: WhereYouGotItBody,
    val opened: WhereYouGotItDraft? = null,
) {
    val changed: Boolean
        get() = opened != null && copy(
            opened = null,
            amountError = opened.amountError,
            body = opened.body,
        ) != opened

    fun asOpened(): WhereYouGotItDraft = copy(opened = this)
}

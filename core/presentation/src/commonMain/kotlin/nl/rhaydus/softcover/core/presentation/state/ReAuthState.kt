package nl.rhaydus.softcover.core.presentation.state

import nl.rhaydus.softcover.core.component.sheet.SheetModel

/** The re-authentication sheet shown when the stored token is rejected mid-session. */
data class ReAuthState(
    val isSubmitting: Boolean = false,
    val awaitingBrowser: Boolean = false,
    val errorMessage: String? = null,
    override val closeRequested: Boolean = false,
) : SheetModel<ReAuthState> {
    override fun requestingClose(): ReAuthState = copy(closeRequested = true)
}

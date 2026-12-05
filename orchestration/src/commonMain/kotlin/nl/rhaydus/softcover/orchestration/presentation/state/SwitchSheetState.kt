package nl.rhaydus.softcover.orchestration.presentation.state

import nl.rhaydus.softcover.core.component.sheet.SheetModel

internal data class SwitchSheetState(
    val offline: Boolean = false,
    val isSigningIn: Boolean = false,
    val awaitingBrowser: Boolean = false,
    val errorMessage: String? = null,
    override val closeRequested: Boolean = false,
) : SheetModel<SwitchSheetState> {
    override fun requestingClose(): SwitchSheetState = copy(closeRequested = true)
}

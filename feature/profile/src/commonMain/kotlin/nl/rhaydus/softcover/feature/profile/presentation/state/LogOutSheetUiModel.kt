package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.component.callout.CalloutUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetModel
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldUiModel

@Immutable
internal data class LogOutSheetUiModel(
    val scaffold: SheetScaffoldUiModel,
    val deviceOnlyCallout: CalloutUiModel,
    val unsyncedLine: String?,
) : SheetModel<LogOutSheetUiModel> {
    override val closeRequested: Boolean get() = scaffold.closeRequested

    override fun requestingClose(): LogOutSheetUiModel = copy(scaffold = scaffold.requestingClose())
}

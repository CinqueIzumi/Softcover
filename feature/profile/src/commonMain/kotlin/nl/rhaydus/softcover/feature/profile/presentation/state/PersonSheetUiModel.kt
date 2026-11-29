package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.component.sheet.SheetModel
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldUiModel

@Immutable
internal data class PersonSheetUiModel(
    val scaffold: SheetScaffoldUiModel,
    val body: PersonSheetBodyUiModel,
) : SheetModel<PersonSheetUiModel> {
    override val closeRequested: Boolean get() = scaffold.closeRequested

    override fun requestingClose(): PersonSheetUiModel = copy(scaffold = scaffold.requestingClose())
}

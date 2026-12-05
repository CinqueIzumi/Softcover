package nl.rhaydus.softcover.orchestration.presentation

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldUiModel

@Immutable
internal data class SwitchSheetUiModel(
    val scaffold: SheetScaffoldUiModel,
    val points: List<SwitchPointUiModel>,
    val offlineNote: String?,
    val errorMessage: String?,
)

package nl.rhaydus.softcover.feature.book_detail.presentation.state

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.component.sheet.SheetModel
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldUiModel

@Immutable
internal data class RecommendSheetUiModel(
    val scaffold: SheetScaffoldUiModel,
    val body: RecommendBodyUiModel,
) : SheetModel<RecommendSheetUiModel> {
    override val closeRequested: Boolean get() = scaffold.closeRequested

    override fun requestingClose(): RecommendSheetUiModel = copy(scaffold = scaffold.requestingClose())
}

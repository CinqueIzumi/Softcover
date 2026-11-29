package nl.rhaydus.softcover.feature.book_detail.presentation.screen.section

import androidx.compose.runtime.Composable
import nl.rhaydus.softcover.core.component.sheet.modelOrNull
import nl.rhaydus.softcover.feature.book_detail.presentation.action.BookDetailAction
import nl.rhaydus.softcover.feature.book_detail.presentation.component.RecommendSheet
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailUiState

@Composable
internal fun RecommendSheetHost(
    state: BookDetailUiState,
    runAction: (BookDetailAction) -> Unit,
) {
    state.recommendSheet.sheet.modelOrNull?.let { model ->
        RecommendSheet(
            model = model,
            runAction = runAction,
        )
    }
}

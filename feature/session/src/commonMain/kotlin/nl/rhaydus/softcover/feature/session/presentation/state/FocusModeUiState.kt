package nl.rhaydus.softcover.feature.session.presentation.state

import androidx.compose.ui.text.input.TextFieldValue
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.toad.UiState

internal data class FocusModeUiState(
    val pageDraft: TextFieldValue = TextFieldValue(),
    /**
     * True from a rejected page past the end until the field's shake finishes or the field loses
     * focus. Edits during the shake keep it set.
     */
    val pageDraftRejected: Boolean = false,
    /** Null until the first active session has been mapped. */
    val pageEditor: FocusPageEditorUiModel? = null,
    val confirmFinish: Boolean = false,
    /** The pending payload is the id of the book whose finish was confirmed. */
    val finishSheet: SheetSession<SheetScaffoldUiModel, Int> = SheetSession.Closed,
) : UiState

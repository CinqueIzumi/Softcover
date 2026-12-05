package nl.rhaydus.softcover.orchestration.presentation

import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetFooterButton
import nl.rhaydus.softcover.core.component.sheet.SheetFooterEmphasis
import nl.rhaydus.softcover.core.component.sheet.SheetFooterUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetHeaderUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.component.sheet.modelOrNull
import nl.rhaydus.softcover.core.presentation.state.ReAuthState

internal fun SheetSession<ReAuthState, *>.toSheetUiModel(): ReAuthSheetUiModel? = modelOrNull?.toSheetUiModel()

private fun ReAuthState.toSheetUiModel(): ReAuthSheetUiModel {
    val waitingOnBrowser = isSubmitting && awaitingBrowser

    return ReAuthSheetUiModel(
        scaffold = SheetScaffoldUiModel(
            header = SheetHeaderUiModel(
                section = SectionHeaderUiModel.Section(
                    eyebrow = "Account",
                    headline = "Session expired",
                    description = "Hardcover signed Softcover out. Sign in again to keep syncing. " +
                        "The books on this device stay as they are.",
                ),
            ),
            footer = SheetFooterUiModel.Inline(
                primary = SheetFooterButton(
                    label = if (waitingOnBrowser) "Waiting for your browser…" else "Sign in again",
                    enabled = waitingOnBrowser.not(),
                    running = isSubmitting && waitingOnBrowser.not(),
                ),
                secondary = SheetFooterButton(
                    label = if (waitingOnBrowser) "Cancel" else "Log out",
                    emphasis = SheetFooterEmphasis.Outlined,
                ),
            ),
            dismissible = false,
            closeRequested = closeRequested,
        ),
        errorMessage = errorMessage,
        signInCancellable = waitingOnBrowser,
    )
}

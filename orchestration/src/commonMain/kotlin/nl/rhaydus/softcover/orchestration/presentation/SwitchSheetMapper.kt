package nl.rhaydus.softcover.orchestration.presentation

import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetFooterButton
import nl.rhaydus.softcover.core.component.sheet.SheetFooterEmphasis
import nl.rhaydus.softcover.core.component.sheet.SheetFooterUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetHeaderUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.component.sheet.modelOrNull
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.orchestration.presentation.state.SwitchSheetState

internal fun SheetSession<SwitchSheetState, *>.toSheetUiModel(): SwitchSheetUiModel? = modelOrNull?.toSheetUiModel()

private fun SwitchSheetState.toSheetUiModel(): SwitchSheetUiModel {
    val offersOfflinePass = offline && isSigningIn.not()
    val waitingOnBrowser = isSigningIn && awaitingBrowser

    val footer = if (offersOfflinePass) {
        SheetFooterUiModel.Stacked(
            primary = null,
            secondary = SheetFooterButton(
                label = "Continue for now",
                dismissesSheet = true,
            ),
        )
    } else {
        SheetFooterUiModel.Stacked(
            primary = SheetFooterButton(
                label = when {
                    waitingOnBrowser -> "Waiting for your browser…"
                    isSigningIn -> "Signing in…"
                    else -> "Sign in with Hardcover"
                },
                enabled = waitingOnBrowser.not(),
                running = isSigningIn && waitingOnBrowser.not(),
            ),
            secondary = if (waitingOnBrowser) {
                SheetFooterButton(
                    label = "Cancel",
                    emphasis = SheetFooterEmphasis.Outlined,
                )
            } else {
                null
            },
        )
    }

    return SwitchSheetUiModel(
        scaffold = SheetScaffoldUiModel(
            header = SheetHeaderUiModel(
                section = SectionHeaderUiModel.Section(
                    eyebrow = "Account",
                    headline = "Sign in with Hardcover",
                    description = "Softcover signs in through Hardcover's own page, in place of the API key you " +
                        "pasted. It takes a minute, and the books on this device stay as they are.",
                ),
            ),
            footer = footer,
            dismissible = false,
            closeRequested = closeRequested,
        ),
        points = listOf(
            SwitchPointUiModel(
                icon = SoftcoverIcon.Sync,
                title = "Syncs with fewer pauses",
                body = "Older API keys get much lower limits from Hardcover. Signing in this way lifts " +
                    "them, so large syncs wait less often.",
            ),
            SwitchPointUiModel(
                icon = SoftcoverIcon.KeyOff,
                title = "No key to look after",
                body = "The sign-in renews itself. If it ever lapses, nothing on this device is deleted.",
            ),
        ),
        offlineNote = if (offersOfflinePass) {
            "You're offline. You can sign in the next time you open Softcover."
        } else {
            null
        },
        errorMessage = errorMessage.takeUnless { offersOfflinePass },
    )
}

package nl.rhaydus.softcover.orchestration.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import nl.rhaydus.softcover.core.component.sheet.SheetScaffold
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldEvent

@Composable
internal fun ReAuthSheet(
    model: ReAuthSheetUiModel,
    onEvent: (ReAuthSheetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    SheetScaffold(
        model = model.scaffold,
        modifier = modifier,
        onEvent = { event ->
            when (event) {
                SheetScaffoldEvent.PrimaryClicked -> onEvent(ReAuthSheetEvent.Submitted)

                SheetScaffoldEvent.SecondaryClicked -> {
                    val secondary = if (model.signInCancellable) {
                        ReAuthSheetEvent.SignInCancelled
                    } else {
                        ReAuthSheetEvent.LoggedOut
                    }

                    onEvent(secondary)
                }

                SheetScaffoldEvent.Dismissed -> onEvent(ReAuthSheetEvent.Dismissed)

                SheetScaffoldEvent.HeaderActionClicked -> Unit
            }
        },
    ) {
        SignInNotice(text = model.errorMessage)
    }
}

package nl.rhaydus.softcover.feature.profile.presentation.screen.section

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.callout.Callout
import nl.rhaydus.softcover.core.component.sheet.SheetScaffold
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldEvent
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.core.designsystem.presentation.icon.drawableIconResource
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography
import nl.rhaydus.softcover.feature.profile.presentation.action.OnLogOutClickAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnLogOutSheetDismissedAction
import nl.rhaydus.softcover.feature.profile.presentation.action.ProfileAction
import nl.rhaydus.softcover.feature.profile.presentation.state.LogOutSheetUiModel

@Composable
internal fun LogOutSheet(
    model: LogOutSheetUiModel,
    runAction: (ProfileAction) -> Unit,
) {
    SheetScaffold(
        model = model.scaffold,
        onEvent = { event ->
            when (event) {
                SheetScaffoldEvent.PrimaryClicked -> runAction(OnLogOutClickAction())

                SheetScaffoldEvent.Dismissed -> runAction(OnLogOutSheetDismissedAction())

                SheetScaffoldEvent.SecondaryClicked,
                SheetScaffoldEvent.HeaderActionClicked,
                -> Unit
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Callout(
                model = model.deviceOnlyCallout,
                modifier = Modifier.fillMaxWidth(),
            )

            if (model.unsyncedLine != null) {
                UnsyncedLine(text = model.unsyncedLine)
            }
        }
    }
}

@Composable
private fun UnsyncedLine(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        val iconResource = drawableIconResource(
            icon = SoftcoverIcon.Info,
            contentDescription = "",
        )

        Icon(
            painter = iconResource.getIconPainter(),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier
                .padding(top = Spacing.xxxs)
                .size(16.dp),
        )

        SoftcoverText(
            text = text,
            style = MaterialTheme.editorialTypography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

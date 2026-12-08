package nl.rhaydus.softcover.orchestration.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.sheet.SheetScaffold
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldEvent
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.icon.drawableIconResource
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography

@Composable
internal fun SwitchSheet(
    model: SwitchSheetUiModel,
    onEvent: (SwitchSheetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    SheetScaffold(
        model = model.scaffold,
        modifier = modifier,
        onEvent = { event ->
            when (event) {
                SheetScaffoldEvent.PrimaryClicked -> onEvent(SwitchSheetEvent.SignInClicked)

                SheetScaffoldEvent.SecondaryClicked -> onEvent(SwitchSheetEvent.SignInCancelled)

                SheetScaffoldEvent.Dismissed -> onEvent(SwitchSheetEvent.Dismissed)

                SheetScaffoldEvent.HeaderActionClicked -> Unit
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            model.points.forEach { point ->
                SwitchPoint(model = point)
            }

            SignInNotice(
                text = model.offlineNote,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SignInNotice(text = model.errorMessage)
        }
    }
}

@Composable
private fun SwitchPoint(model: SwitchPointUiModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        val iconResource = drawableIconResource(
            icon = model.icon,
            contentDescription = "",
        )

        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = iconResource.getIconPainter(),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            SoftcoverText(
                text = model.title,
                style = MaterialTheme.editorialTypography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            SoftcoverText(
                text = model.body,
                style = MaterialTheme.editorialTypography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

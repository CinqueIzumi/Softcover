package nl.rhaydus.softcover.feature.settings.presentation.screen.section

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.control.ToggleEvent
import nl.rhaydus.softcover.core.component.control.ToggleRow
import nl.rhaydus.softcover.core.component.header.SectionHeader
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.feature.settings.presentation.action.OnKeepDiagnosticLogToggledAction
import nl.rhaydus.softcover.feature.settings.presentation.action.OnShareDiagnosticLogClickAction
import nl.rhaydus.softcover.feature.settings.presentation.action.SettingsAction
import nl.rhaydus.softcover.feature.settings.presentation.state.SettingsScreenUiState

@Composable
internal fun DiagnosticLogSection(
    state: SettingsScreenUiState,
    runAction: (SettingsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SectionHeader(model = state.diagnosticLogHeader)

        Spacer(modifier = Modifier.height(Spacing.md))

        SettingsRowGroup {
            DividedRow {
                ToggleRow(
                    model = state.keepDiagnosticLogToggleRow,
                    onEvent = { event ->
                        when (event) {
                            is ToggleEvent.Toggled -> runAction(OnKeepDiagnosticLogToggledAction(newValue = event.checked))
                        }
                    },
                )
            }

            AnimatedVisibility(
                visible = state.keepDiagnosticLogToggleRow.checked,
                enter = expandVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                    fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = shrinkVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                    fadeOut(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
            ) {
                DividedRow {
                    SettingsMenuRow(
                        title = "Share log",
                        gloss = "Send it to the developer when something goes wrong",
                        icon = SoftcoverIcon.Share,
                        target = SettingsMenuRowTarget.SubPage(onClick = { runAction(OnShareDiagnosticLogClickAction()) }),
                    )
                }
            }
        }
    }
}

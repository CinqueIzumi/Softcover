package nl.rhaydus.softcover.feature.settings.presentation.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography
import nl.rhaydus.softcover.feature.settings.presentation.action.SettingsAction
import nl.rhaydus.softcover.feature.settings.presentation.screen.section.ConfirmFinishRow
import nl.rhaydus.softcover.feature.settings.presentation.screen.section.MoodPromptRow
import nl.rhaydus.softcover.feature.settings.presentation.screen.section.SettingsRowGroup
import nl.rhaydus.softcover.feature.settings.presentation.state.SettingsScreenUiState

@Composable
internal fun ReadingSettingsContent(
    state: SettingsScreenUiState,
    runAction: (SettingsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SoftcoverText(
            text = "What Softcover asks when you update your progress.",
            style = MaterialTheme.editorialTypography.body,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(Spacing.xxxl))

        SettingsRowGroup {
            DividedRow {
                ConfirmFinishRow(
                    state = state,
                    runAction = runAction,
                )
            }

            DividedRow {
                MoodPromptRow(
                    state = state,
                    runAction = runAction,
                )
            }
        }
    }
}

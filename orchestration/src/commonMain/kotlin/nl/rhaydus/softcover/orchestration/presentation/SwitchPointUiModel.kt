package nl.rhaydus.softcover.orchestration.presentation

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon

@Immutable
internal data class SwitchPointUiModel(
    val icon: SoftcoverIcon,
    val title: String,
    val body: String,
)

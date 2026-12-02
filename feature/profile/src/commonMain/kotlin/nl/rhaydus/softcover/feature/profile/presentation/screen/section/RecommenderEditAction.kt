package nl.rhaydus.softcover.feature.profile.presentation.screen.section

import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import nl.rhaydus.softcover.core.component.chrome.ChromeIconButton
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon

@Composable
internal fun RecommenderEditAction(
    description: String,
    onClick: () -> Unit,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
) {
    ChromeIconButton(
        icon = SoftcoverIcon.Edit,
        contentDescription = description,
        tooltip = description,
        onClick = onClick,
        colors = colors,
    )
}

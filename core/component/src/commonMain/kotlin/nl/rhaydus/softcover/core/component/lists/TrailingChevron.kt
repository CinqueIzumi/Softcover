package nl.rhaydus.softcover.core.component.lists

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.core.designsystem.presentation.icon.drawableIconResource

@Composable
internal fun TrailingChevron(modifier: Modifier = Modifier) {
    val chevron = drawableIconResource(
        icon = SoftcoverIcon.KeyboardArrowRight,
        contentDescription = "",
    )

    Icon(
        painter = chevron.getIconPainter(),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.size(20.dp),
    )
}

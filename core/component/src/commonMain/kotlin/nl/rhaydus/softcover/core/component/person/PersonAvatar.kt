package nl.rhaydus.softcover.core.component.person

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import nl.rhaydus.designsystem.modifier.skeletonMask
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.core.designsystem.presentation.icon.drawableIconResource

@Composable
internal fun PersonAvatar(
    initial: String,
    size: Dp,
    style: TextStyle,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
) {
    val color = MaterialTheme.colorScheme.onPrimaryContainer

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .skeletonMask(
                visible = isLoading,
                shape = CircleShape,
            )
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
    ) {
        if (initial.isEmpty()) {
            val icon = drawableIconResource(
                icon = SoftcoverIcon.Account,
                contentDescription = "",
            )

            Icon(
                painter = icon.getIconPainter(),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(size / 2),
            )
        } else {
            SoftcoverText(
                text = initial,
                style = style,
                color = color,
                maxLines = 1,
            )
        }
    }
}

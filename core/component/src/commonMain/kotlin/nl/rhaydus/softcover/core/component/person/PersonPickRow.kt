package nl.rhaydus.softcover.core.component.person

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.rhaydus.designsystem.modifier.pointerHandCursor
import nl.rhaydus.designsystem.modifier.pressScaleToggleable
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.core.designsystem.presentation.icon.drawableIconResource

@Composable
internal fun <K> PersonPickRow(
    model: PersonRowUiModel.Pick<K>,
    onEvent: (PersonRowEvent<K>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val motionScheme = MaterialTheme.motionScheme

    val nameColor by animateColorAsState(
        targetValue = if (model.selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = motionScheme.defaultEffectsSpec(),
    )

    val tickAlpha by animateFloatAsState(
        targetValue = if (model.selected) 1f else 0f,
        animationSpec = motionScheme.defaultEffectsSpec(),
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pointerHandCursor()
            .pressScaleToggleable(
                value = model.selected,
                onValueChange = { onEvent(PersonRowEvent.Clicked(key = model.key)) },
                role = Role.Checkbox,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        PersonAvatar(
            initial = model.initial,
            size = 32.dp,
            style = MaterialTheme.typography.labelLarge,
        )

        SoftcoverText(
            text = model.name,
            style = MaterialTheme.typography.bodyLarge,
            color = nameColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        val tick = drawableIconResource(
            icon = SoftcoverIcon.Check,
            contentDescription = "",
        )

        Icon(
            painter = tick.getIconPainter(),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(20.dp)
                .alpha(tickAlpha),
        )
    }
}

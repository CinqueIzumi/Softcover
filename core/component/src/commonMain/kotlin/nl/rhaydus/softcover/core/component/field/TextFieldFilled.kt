package nl.rhaydus.softcover.core.component.field

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import nl.rhaydus.designsystem.modifier.conditional
import nl.rhaydus.designsystem.theme.Corners
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.designsystem.presentation.icon.drawableIconResource

@Composable
internal fun FilledTextField(
    model: TextFieldUiModel,
    variant: TextFieldVariant.Filled,
    onEvent: (TextFieldEvent) -> Unit,
    focusRequester: FocusRequester,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val textStyle = MaterialTheme.typography.bodyLarge

    val container by animateColorAsState(
        targetValue = if (focused) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    )

    TextFieldInput(
        model = model,
        textStyle = textStyle,
        onEvent = onEvent,
        focusRequester = focusRequester,
        singleLine = variant.multiline.not(),
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .clip(Corners.lg)
            .background(container)
            .conditional(
                condition = model.error != null,
                ifTrue = {
                    Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.error,
                        shape = Corners.lg,
                    )
                },
            ),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (variant.multiline) 88.dp else 52.dp)
                    .padding(
                        horizontal = Spacing.md,
                        vertical = if (variant.multiline) Spacing.sm else 0.dp,
                    ),
                verticalAlignment = if (variant.multiline) Alignment.Top else Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                variant.leadingIcon?.let { icon ->
                    val leading = drawableIconResource(
                        icon = icon,
                        contentDescription = "",
                    )

                    Icon(
                        painter = leading.getIconPainter(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.forEnabled(model.enabled),
                        modifier = Modifier.size(24.dp),
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (model.text.isEmpty()) {
                        TextFieldPlaceholder(
                            text = model.placeholder,
                            enabled = model.enabled,
                            style = textStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    innerTextField()
                }
            }
        },
    )
}

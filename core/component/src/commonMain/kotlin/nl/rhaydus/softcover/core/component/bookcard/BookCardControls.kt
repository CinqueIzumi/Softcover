package nl.rhaydus.softcover.core.component.bookcard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import nl.rhaydus.designsystem.component.DesktopTooltip
import nl.rhaydus.designsystem.modifier.pointerHandCursor
import nl.rhaydus.designsystem.modifier.pressScaleClickable
import nl.rhaydus.designsystem.modifier.skeletonMask
import nl.rhaydus.designsystem.motion.playDecorativeMotion
import nl.rhaydus.designsystem.theme.Corners
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.DISABLED_ALPHA
import nl.rhaydus.softcover.core.component.badge.Badge
import nl.rhaydus.softcover.core.component.button.PillButton
import nl.rhaydus.softcover.core.component.control.Toggle
import nl.rhaydus.softcover.core.component.lists.TrailingChevron
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.core.designsystem.presentation.icon.drawableIconResource
import nl.rhaydus.softcover.core.designsystem.presentation.theme.MonogramCoverForeground
import nl.rhaydus.softcover.core.designsystem.presentation.theme.MonogramCoverInk

@Composable
internal fun BookCardTrailingControl(
    trailing: BookCardTrailing,
    key: BookCardKey,
    isLoading: Boolean,
    onEvent: (BookCardEvent) -> Unit,
) {
    Box(
        modifier = Modifier.skeletonMask(
            visible = isLoading,
            shape = Corners.xs,
        ),
    ) {
        when (trailing) {
            is BookCardTrailing.Badge -> Badge(model = trailing.model)

            is BookCardTrailing.Rating -> RatingLabel(
                label = trailing.label,
                contentDescription = trailing.contentDescription,
                transitionKey = null,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                isLoading = false,
                iconSize = 14.dp,
            )

            is BookCardTrailing.Restore -> IconLabel(
                icon = SoftcoverIcon.History,
                label = "Restore",
            )

            is BookCardTrailing.Chevron -> TrailingChevron()

            is BookCardTrailing.Bookmark -> Toggle(
                model = trailing.toggle,
                onEvent = { onEvent(BookCardEvent.TrailingClicked(key = key)) },
            )

            is BookCardTrailing.SetProgress -> PillButton(
                model = trailing.pill,
                onEvent = { onEvent(BookCardEvent.TrailingClicked(key = key)) },
            )
        }
    }
}

@Composable
internal fun StartSessionLink(
    visible: Boolean,
    onClick: () -> Unit,
) {
    val playMotion = playDecorativeMotion()

    AnimatedVisibility(
        visible = visible,
        enter = if (playMotion) expandVertically() + fadeIn() else EnterTransition.None,
        exit = if (playMotion) shrinkVertically() + fadeOut() else ExitTransition.None,
    ) {
        Box(
            modifier = Modifier
                .padding(top = Spacing.xxxs)
                .minimumInteractiveComponentSize()
                .pressScaleClickable(
                    onClick = onClick,
                    hoverShape = Corners.xs,
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            IconLabel(
                icon = SoftcoverIcon.Play,
                label = "Start session",
            )
        }
    }
}

/**
 * The circle sits in the touch target's [corner], not its centre, so it lands 6dp in from the cover's
 * matching corner.
 */
@Composable
internal fun BookCardCoverButton(
    icon: SoftcoverIcon,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    corner: Alignment = Alignment.TopEnd,
    enabled: Boolean = true,
    checked: Boolean? = null,
) {
    val resource = drawableIconResource(
        icon = icon,
        contentDescription = contentDescription,
    )

    val toggleSemantics = if (checked != null) {
        Modifier.semantics {
            role = Role.Switch
            toggleableState = ToggleableState(checked)
        }
    } else {
        Modifier
    }

    DesktopTooltip(text = contentDescription) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier
                .pointerHandCursor()
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .then(toggleSemantics),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(Spacing.xxs),
                contentAlignment = corner,
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .background(
                            color = MonogramCoverInk.copy(alpha = 0.42f),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = resource.getIconPainter(),
                        contentDescription = resource.contentDescription,
                        tint = MonogramCoverForeground,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun IconLabel(
    icon: SoftcoverIcon,
    label: String,
) {
    val painter = drawableIconResource(
        icon = icon,
        contentDescription = "",
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painter.getIconPainter(),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )

        SoftcoverText(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

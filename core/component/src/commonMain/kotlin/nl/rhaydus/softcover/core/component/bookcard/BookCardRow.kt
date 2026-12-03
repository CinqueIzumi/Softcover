package nl.rhaydus.softcover.core.component.bookcard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.rhaydus.designsystem.modifier.skeletonMask
import nl.rhaydus.designsystem.theme.Corners
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.deadline.DeadlineSummaryLine
import nl.rhaydus.softcover.core.component.divider.Divider
import nl.rhaydus.softcover.core.component.selection.SelectionMark
import nl.rhaydus.softcover.core.component.selection.SelectionMarkBackdrop
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography

@Composable
internal fun BookCardRowLayout(
    model: BookCardUiModel,
    variant: BookCardVariant.Row,
    onEvent: (BookCardEvent) -> Unit,
    modifier: Modifier,
    content: (@Composable () -> Unit)?,
) {
    val selection = model.decorations.selection
    val markSelected = selection?.markSelected
    val heldMark = rememberHeldMark(markSelected = markSelected)
    val isLoading = model.isLoading
    val lead = variant.lead
    val trailing = variant.trailing
    val deadline = variant.deadline
    val typography = MaterialTheme.editorialTypography
    val motionScheme = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }

    val leadWidth = when (variant.size) {
        BookCardVariant.Row.Size.Compact -> 40.dp
        BookCardVariant.Row.Size.Standard -> 56.dp
        BookCardVariant.Row.Size.Large -> 74.dp
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .bookCardInteraction(
                model = model,
                onEvent = onEvent,
                interactionSource = interactionSource,
                hoverWash = true,
            ),
    ) {
        Divider(
            modifier = Modifier.skeletonMask(
                visible = isLoading,
                shape = Corners.xs,
            ),
        )

        Column(
            modifier = Modifier.padding(
                horizontal = variant.contentHorizontalInset,
                vertical = variant.contentVerticalInset,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedVisibility(
                    visible = lead !is BookCardLead.Cover && markSelected != null,
                    enter = expandHorizontally(animationSpec = motionScheme.defaultSpatialSpec()) +
                        fadeIn(animationSpec = motionScheme.defaultEffectsSpec()),
                    exit = shrinkHorizontally(animationSpec = motionScheme.defaultSpatialSpec()) +
                        fadeOut(animationSpec = motionScheme.defaultEffectsSpec()),
                ) {
                    SelectionMark(
                        selected = heldMark,
                        backdrop = SelectionMarkBackdrop.Surface,
                        modifier = Modifier.padding(end = Spacing.sm),
                    )
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when (lead) {
                        is BookCardLead.Cover -> BookCardCoverLayout(
                            cover = lead.cover,
                            selection = selection,
                            modifier = Modifier.width(leadWidth),
                        )

                        is BookCardLead.SeriesStack -> BookCardSeriesStack(
                            front = lead.front,
                            width = leadWidth,
                            isLoading = isLoading,
                        )

                        null -> Unit
                    }

                    BookCardTextBlock(
                        content = variant.text,
                        titleStyle = if (variant.size == BookCardVariant.Row.Size.Large) {
                            typography.titleLarge
                        } else {
                            typography.titleMedium
                        },
                        note = variant.note,
                        titleMinLines = 1,
                        titleMaxLines = if (variant.size == BookCardVariant.Row.Size.Compact) 1 else 2,
                        progress = model.decorations.progress,
                        isLoading = isLoading,
                        startSession = variant.startSession,
                        onStartSession = { onEvent(BookCardEvent.StartSessionClicked(key = model.key)) },
                        modifier = Modifier.weight(1f),
                    )

                    if (trailing != null) {
                        BookCardTrailingControl(
                            trailing = trailing,
                            key = model.key,
                            isLoading = isLoading,
                            onEvent = onEvent,
                        )
                    }

                    if (content != null && isLoading.not()) {
                        content()
                    }
                }
            }

            if (deadline != null) {
                DeadlineSummaryLine(model = deadline)
            }
        }
    }
}

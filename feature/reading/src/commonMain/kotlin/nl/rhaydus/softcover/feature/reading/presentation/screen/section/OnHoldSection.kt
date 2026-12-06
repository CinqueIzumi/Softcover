package nl.rhaydus.softcover.feature.reading.presentation.screen.section

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.collections.immutable.ImmutableList
import nl.rhaydus.designsystem.haptics.LocalHaptics
import nl.rhaydus.designsystem.modifier.pressScaleClickable
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.bookcard.BookCard
import nl.rhaydus.softcover.core.component.bookcard.BookCardSet
import nl.rhaydus.softcover.core.component.cover.Cover
import nl.rhaydus.softcover.core.component.cover.CoverUiModel
import nl.rhaydus.softcover.core.component.header.SectionHeader
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.core.designsystem.presentation.icon.drawableIconResource
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.feature.reading.presentation.action.OnToggleOnHoldFoldAction
import nl.rhaydus.softcover.feature.reading.presentation.action.ReadingAction
import nl.rhaydus.softcover.feature.reading.presentation.state.OnHoldFoldUiModel

@Composable
internal fun OnHoldSection(
    fold: OnHoldFoldUiModel,
    onHold: BookCardSet<Book>,
    runAction: (ReadingAction) -> Unit,
    onBookClick: (Book) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onEvent = rememberOnHoldCardEventHandler(
        onHold = onHold,
        runAction = runAction,
        onBookClick = onBookClick,
    )

    Column(modifier = modifier) {
        Spacer(modifier = Modifier.height(Spacing.section))

        OnHoldFoldRow(
            model = fold,
            onClick = { runAction(OnToggleOnHoldFoldAction) },
        )

        AnimatedVisibility(
            visible = fold.folded.not(),
            enter = expandVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = shrinkVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                fadeOut(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
        ) {
            Column {
                Spacer(modifier = Modifier.height(Spacing.md))

                onHold.cards.forEach { card ->
                    BookCard(
                        model = card,
                        onEvent = onEvent,
                    )
                }
            }
        }
    }
}

@Composable
private fun OnHoldFoldRow(
    model: OnHoldFoldUiModel,
    onClick: () -> Unit,
) {
    val haptics = LocalHaptics.current

    val rotation by animateFloatAsState(
        targetValue = if (model.folded) 0f else 180f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "OnHoldChevronRotation",
    )

    val chevron = drawableIconResource(
        icon = SoftcoverIcon.KeyboardArrowDown,
        contentDescription = model.contentDescription,
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pressScaleClickable(
                onClick = {
                    haptics.select()
                    onClick()
                },
            )
            .padding(horizontal = Spacing.gutter)
            .clearAndSetSemantics {
                heading()
                contentDescription = model.contentDescription
                stateDescription = model.stateDescription
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(Spacing.sm),
    ) {
        SectionHeader(
            model = model.header,
            modifier = Modifier.weight(1f),
        )

        OnHoldFan(
            covers = model.fanCovers,
            visible = model.folded,
        )

        Box(
            modifier = Modifier.size(38.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = chevron.getIconPainter(),
                contentDescription = chevron.contentDescription,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer { rotationZ = rotation },
            )
        }
    }
}

@Composable
private fun OnHoldFan(
    covers: ImmutableList<CoverUiModel>,
    visible: Boolean,
) {
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "OnHoldFanAlpha",
    )

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.8f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "OnHoldFanScale",
    )

    Box(
        modifier = Modifier.graphicsLayer {
            this.alpha = alpha
            scaleX = scale
            scaleY = scale
        },
    ) {
        covers.forEachIndexed { index, cover ->
            Cover(
                model = cover,
                modifier = Modifier
                    .padding(start = Spacing.md * index)
                    .zIndex(zIndex = (covers.size - index).toFloat())
                    .width(36.dp),
            )
        }
    }
}

package nl.rhaydus.softcover.feature.profile.presentation.screen.section

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import nl.rhaydus.designsystem.haptics.LocalHaptics
import nl.rhaydus.designsystem.motion.playDecorativeMotion
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.bookcard.BookCard
import nl.rhaydus.softcover.core.component.bookcard.BookCardEvent
import nl.rhaydus.softcover.core.component.button.PillButton
import nl.rhaydus.softcover.feature.profile.presentation.action.OnRecommenderGroupToggledAction
import nl.rhaydus.softcover.feature.profile.presentation.action.RecommenderAction
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderGroupUiModel

@Composable
internal fun RecommenderGroupSection(
    model: RecommenderGroupUiModel,
    runAction: (RecommenderAction) -> Unit,
    onBookCardEvent: (BookCardEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHaptics.current

    Column(modifier = if (playDecorativeMotion()) modifier.animateContentSize() else modifier) {
        AtlasSubhead(
            title = model.title,
            caption = "",
            isLoading = false,
        )

        Spacer(modifier = Modifier.height(Spacing.xs))

        model.cards.forEach { card ->
            key(card.key) {
                BookCard(
                    model = card,
                    onEvent = onBookCardEvent,
                )
            }
        }

        if (model.toggle != null) {
            Spacer(modifier = Modifier.height(Spacing.md))

            PillButton(
                model = model.toggle,
                onEvent = {
                    haptics.tickle()

                    runAction(OnRecommenderGroupToggledAction(group = model.group))
                },
            )
        }
    }
}

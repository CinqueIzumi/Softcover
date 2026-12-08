package nl.rhaydus.softcover.feature.profile.presentation.screen.section

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommendersSectionUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.SpendingSectionUiModel

@Composable
internal fun RecommendersAndSpendingChapter(
    recommenders: RecommendersSectionUiModel,
    spending: SpendingSectionUiModel,
    onRecommenderTapped: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        RecommendersSection(
            model = recommenders,
            onRecommenderTapped = onRecommenderTapped,
        )

        Spacer(modifier = Modifier.height(Spacing.xl))

        SpendingSection(model = spending)
    }
}

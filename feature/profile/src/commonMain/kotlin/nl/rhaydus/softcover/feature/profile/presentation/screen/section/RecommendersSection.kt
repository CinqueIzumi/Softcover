package nl.rhaydus.softcover.feature.profile.presentation.screen.section

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.person.PersonRow
import nl.rhaydus.softcover.core.component.person.PersonRowEvent
import nl.rhaydus.softcover.core.component.text.FadeThroughText
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommendersSectionUiModel

@Composable
internal fun RecommendersSection(
    model: RecommendersSectionUiModel,
    onRecommenderTapped: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.animateScopeContentSize()) {
        ScopedSectionHeader(header = model.header)

        ScopeCrossfade(target = model) { shown ->
            Column {
                if (shown.rows.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(Spacing.md))

                    shown.rows.forEach { row ->
                        PersonRow(
                            model = row,
                            onEvent = { event ->
                                if (event is PersonRowEvent.Clicked) onRecommenderTapped(event.key)
                            },
                        )
                    }
                }

                if (shown.footnote != null) {
                    Spacer(modifier = Modifier.height(Spacing.md))

                    FadeThroughText(
                        text = shown.footnote,
                        style = MaterialTheme.editorialTypography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        isLoading = shown.header.isLoading,
                        standIn = shown.footnote,
                    )
                }
            }
        }
    }
}

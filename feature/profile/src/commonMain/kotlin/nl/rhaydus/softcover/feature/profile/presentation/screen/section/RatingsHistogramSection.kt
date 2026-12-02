package nl.rhaydus.softcover.feature.profile.presentation.screen.section

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.chart.ColumnChart
import nl.rhaydus.softcover.core.component.chart.ColumnChartUiModel
import nl.rhaydus.softcover.core.component.statistic.StatTile
import nl.rhaydus.softcover.core.component.statistic.StatTileUiModel
import nl.rhaydus.softcover.core.component.text.FadeThroughText
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography

@Composable
internal fun RatingsHistogramSection(
    chart: ColumnChartUiModel,
    averageTile: StatTileUiModel,
    totalRatings: Int,
    isLoading: Boolean,
    caption: String,
    emptyCaption: String,
    modifier: Modifier = Modifier,
) {
    ScopeEmptySwitch(
        isEmpty = totalRatings == 0 && isLoading.not(),
        modifier = modifier,
        empty = {
            FadeThroughText(
                text = emptyCaption,
                style = MaterialTheme.editorialTypography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        filled = {
            Column {
                StatTile(model = averageTile)

                Spacer(modifier = Modifier.height(Spacing.xl))

                ColumnChart(model = chart)

                Spacer(modifier = Modifier.height(Spacing.md))

                FadeThroughText(
                    text = caption,
                    style = MaterialTheme.editorialTypography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}

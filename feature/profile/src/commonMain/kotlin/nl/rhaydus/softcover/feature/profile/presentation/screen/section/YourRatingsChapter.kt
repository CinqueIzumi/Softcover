package nl.rhaydus.softcover.feature.profile.presentation.screen.section

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.chart.ColumnChartUiModel
import nl.rhaydus.softcover.core.component.chart.ScoreBars
import nl.rhaydus.softcover.core.component.header.SectionHeader
import nl.rhaydus.softcover.core.component.statistic.StatTileUiModel
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapter
import nl.rhaydus.softcover.feature.profile.presentation.state.RatingsBarsBlockUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.RatingsKindBlockUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.YourRatingsUiModel

@Composable
internal fun YourRatingsChapter(
    model: YourRatingsUiModel,
    chart: ColumnChartUiModel,
    averageTile: StatTileUiModel,
    totalRatings: Int,
    caption: String,
    emptyCaption: String,
    isLoading: Boolean,
    jumper: AtlasChapterJumper,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Spacer(modifier = Modifier.height(Spacing.section))

        Column(
            modifier = Modifier.atlasChapter(
                jumper,
                AtlasChapter.YOUR_RATINGS,
            ),
        ) {
            SectionHeader(model = model.header)

            Spacer(modifier = Modifier.height(Spacing.md))

            RatingsHistogramSection(
                chart = chart,
                averageTile = averageTile,
                totalRatings = totalRatings,
                isLoading = isLoading,
                caption = caption,
                emptyCaption = emptyCaption,
            )

            Spacer(modifier = Modifier.height(Spacing.xl))

            ScopeCrossfade(
                target = model,
                contentKey = { it.layoutKey() },
            ) { shown ->
                RatingsTraitsContent(
                    model = shown,
                    isLoading = isLoading,
                )
            }
        }
    }
}

private fun YourRatingsUiModel.layoutKey(): List<Any> = listOf(
    kind.cells.map { it.eyebrow },
    kind.emptyLine != null,
    kind.footnote != null,
    pace.bars.rows.map { it.label },
    pace.emptyLine != null,
    pace.footnote != null,
    mood.bars.rows.map { it.label },
    mood.emptyLine != null,
    mood.footnote != null,
)

@Composable
private fun RatingsTraitsContent(
    model: YourRatingsUiModel,
    isLoading: Boolean,
) {
    Column {
        KindBlock(
            block = model.kind,
            isLoading = isLoading,
        )

        Spacer(modifier = Modifier.height(Spacing.xl))

        BarsBlock(
            block = model.pace,
            isLoading = isLoading,
        )

        Spacer(modifier = Modifier.height(Spacing.xl))

        BarsBlock(
            block = model.mood,
            isLoading = isLoading,
        )
    }
}

@Composable
private fun KindBlock(
    block: RatingsKindBlockUiModel,
    isLoading: Boolean,
) {
    Column {
        AtlasSubhead(
            title = block.title,
            caption = block.caption,
            isLoading = isLoading,
        )

        Spacer(modifier = Modifier.height(Spacing.md))

        if (block.cells.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                block.cells.forEach { cell ->
                    VersusCell(
                        model = cell,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (block.cells.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }

        BlockNotes(
            emptyLine = block.emptyLine,
            footnote = block.footnote,
        )
    }
}

@Composable
private fun BarsBlock(
    block: RatingsBarsBlockUiModel,
    isLoading: Boolean,
) {
    Column {
        AtlasSubhead(
            title = block.title,
            caption = block.caption,
            isLoading = isLoading,
        )

        Spacer(modifier = Modifier.height(Spacing.md))

        if (block.bars.rows.isNotEmpty()) ScoreBars(model = block.bars)

        BlockNotes(
            emptyLine = block.emptyLine,
            footnote = block.footnote,
        )
    }
}

@Composable
private fun BlockNotes(
    emptyLine: String?,
    footnote: String?,
) {
    val notes = listOfNotNull(
        emptyLine,
        footnote,
    )

    if (notes.isNotEmpty()) {
        Column(
            modifier = Modifier.padding(top = if (emptyLine == null) Spacing.sm else 0.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            notes.forEach { NoteText(text = it) }
        }
    }
}

@Composable
private fun NoteText(text: String) {
    SoftcoverText(
        text = text,
        style = MaterialTheme.editorialTypography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

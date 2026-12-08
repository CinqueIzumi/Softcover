package nl.rhaydus.softcover.feature.profile.presentation.screen.section

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import nl.rhaydus.designsystem.theme.Corners
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.chart.ChartTone
import nl.rhaydus.softcover.core.component.chart.YearGridStep
import nl.rhaydus.softcover.core.component.chart.color
import nl.rhaydus.softcover.core.component.chart.tone
import nl.rhaydus.softcover.core.component.text.SoftcoverText
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.core.designsystem.presentation.icon.drawableIconResource
import nl.rhaydus.softcover.core.designsystem.presentation.theme.RatingGold
import nl.rhaydus.softcover.core.designsystem.presentation.theme.editorialTypography
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasContentsMark
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasMarkColumn

@Composable
internal fun AtlasMark(
    mark: AtlasContentsMark,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.CenterEnd,
    ) {
        when (mark) {
            is AtlasContentsMark.Days -> DaysMark(steps = mark.steps)
            is AtlasContentsMark.Columns -> ColumnsMark(columns = mark.columns)
            is AtlasContentsMark.Figure -> FigureMark(text = mark.text)
            is AtlasContentsMark.Rating -> RatingMark(average = mark.average)
            is AtlasContentsMark.TwoBars -> TwoBarsMark(
                first = mark.first,
                second = mark.second,
            )

            AtlasContentsMark.Quote -> SoftcoverText(
                text = "“",
                style = MaterialTheme.editorialTypography.quoteGlyph.copy(
                    fontSize = 32.sp,
                    lineHeight = 32.sp,
                ),
                color = MaterialTheme.colorScheme.primary,
            )

            AtlasContentsMark.None -> Unit
        }
    }
}

@Composable
private fun DaysMark(steps: ImmutableList<YearGridStep?>) {
    val colors = MaterialTheme.colorScheme

    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xxxs)) {
        for (step in steps) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        color = step?.tone()?.color(colors) ?: colors.surfaceContainerHigh,
                        shape = Corners.xxs,
                    ),
            )
        }
    }
}

@Composable
private fun ColumnsMark(columns: ImmutableList<AtlasMarkColumn>) {
    val colors = MaterialTheme.colorScheme

    Canvas(
        modifier = Modifier.size(
            width = 56.dp,
            height = 24.dp,
        ),
    ) {
        val barWidth = 5.dp.toPx()
        val gap = 3.dp.toPx()
        val radius = CornerRadius(1.dp.toPx())
        val start = size.width - columns.size * barWidth - (columns.size - 1) * gap

        columns.forEachIndexed { index, column ->
            val height = size.height * column.fraction

            drawRoundRect(
                color = column.tone.color(colors),
                topLeft = Offset(
                    x = start + index * (barWidth + gap),
                    y = size.height - height,
                ),
                size = Size(
                    width = barWidth,
                    height = height,
                ),
                cornerRadius = radius,
            )
        }
    }
}

@Composable
private fun FigureMark(text: String) {
    SoftcoverText(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun RatingMark(average: String) {
    val star = drawableIconResource(
        icon = SoftcoverIcon.StarFilled,
        contentDescription = "",
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = star.getIconPainter(),
            contentDescription = null,
            tint = RatingGold,
            modifier = Modifier.size(14.dp),
        )

        FigureMark(text = average)
    }
}

@Composable
private fun TwoBarsMark(
    first: Float,
    second: Float,
) {
    val colors = MaterialTheme.colorScheme

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        for ((fraction, tone) in listOf(first to ChartTone.Lead, second to ChartTone.Third)) {
            Box(
                modifier = Modifier
                    .width(56.dp * fraction)
                    .height(4.dp)
                    .background(
                        color = tone.color(colors),
                        shape = Corners.xxs,
                    ),
            )
        }
    }
}

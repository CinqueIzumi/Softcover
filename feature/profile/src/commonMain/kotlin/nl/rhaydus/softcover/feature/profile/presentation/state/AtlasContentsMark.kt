package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import nl.rhaydus.softcover.core.component.chart.YearGridStep

/** The glyph at the end of a contents row. A null [Days] step is a day without reading. */
@Immutable
internal sealed interface AtlasContentsMark {
    data class Days(val steps: ImmutableList<YearGridStep?>) : AtlasContentsMark

    data class Columns(val columns: ImmutableList<AtlasMarkColumn>) : AtlasContentsMark

    data class Figure(val text: String) : AtlasContentsMark

    data class Rating(val average: String) : AtlasContentsMark

    data class TwoBars(
        val first: Float,
        val second: Float,
    ) : AtlasContentsMark

    data object Quote : AtlasContentsMark

    data object None : AtlasContentsMark
}

package nl.rhaydus.softcover.core.component.gallery

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import nl.rhaydus.softcover.core.component.chart.ColumnChart
import nl.rhaydus.softcover.core.component.chart.ColumnChartUiModel
import nl.rhaydus.softcover.core.component.chart.ProportionChart
import nl.rhaydus.softcover.core.component.chart.ProportionChartUiModel
import nl.rhaydus.softcover.core.component.chart.RankedBars
import nl.rhaydus.softcover.core.component.chart.RankedBarsUiModel
import nl.rhaydus.softcover.core.component.chart.RecentDaysGrid
import nl.rhaydus.softcover.core.component.chart.RecentDaysGridUiModel
import nl.rhaydus.softcover.core.component.chart.ScoreBars
import nl.rhaydus.softcover.core.component.chart.ScoreBarsUiModel
import nl.rhaydus.softcover.core.component.chart.YearGrid
import nl.rhaydus.softcover.core.component.chart.YearGridUiModel
import nl.rhaydus.softcover.core.component.progress.ProgressBar
import nl.rhaydus.softcover.core.component.statistic.CountRows
import nl.rhaydus.softcover.core.component.statistic.CountRowsUiModel
import nl.rhaydus.softcover.core.component.statistic.StatNumber
import nl.rhaydus.softcover.core.component.statistic.StatNumberUiModel
import nl.rhaydus.softcover.core.component.statistic.StatTile
import nl.rhaydus.softcover.core.component.statistic.StatTileUiModel

internal val statisticEntries: ImmutableList<GalleryEntry> = persistentListOf(
    galleryEntry(
        name = "CountRows",
        family = GalleryFamily.STATISTIC,
        blurb = "Plain label-and-count rows, the label at the start and a tabular count at the end, with no bar.",
        previews = CountRowsUiModel,
        content = { model, modifier ->
            CountRows(
                model = model,
                modifier = modifier,
            )
        },
    ),
    galleryEntry(
        name = "RankedBars",
        family = GalleryFamily.CHART,
        blurb = "Numbered bars filled relative to the lead row, with a value at the end, tappable on request; while " +
            "loading the rows keep their layout and mask.",
        previews = RankedBarsUiModel,
        content = { model, modifier ->
            RankedBars(
                model = model,
                modifier = modifier,
            )
        },
    ),
    galleryEntry(
        name = "ScoreBars",
        family = GalleryFamily.CHART,
        blurb = "Italic-labelled scores out of five as hairline bars with a tabular value at the end; a missing " +
            "score shows an empty track and a dash, and while loading the rows keep their layout and mask.",
        previews = ScoreBarsUiModel,
        content = { model, modifier ->
            ScoreBars(
                model = model,
                modifier = modifier,
            )
        },
    ),
    galleryEntry(
        name = "ColumnChart",
        family = GalleryFamily.CHART,
        blurb = "Vertical columns scaled against the tallest, each with an optional label and value; " +
            "while loading the columns keep their layout and mask.",
        previews = ColumnChartUiModel,
        content = { model, modifier ->
            ColumnChart(
                model = model,
                modifier = modifier,
            )
        },
    ),
    galleryEntry(
        name = "ProportionChart",
        family = GalleryFamily.CHART,
        blurb = "A stacked bar of parts of a whole with its legend beneath, as rows or as inline keys; " +
            "an Unknown segment renders muted and a zero segment draws nothing.",
        previews = ProportionChartUiModel,
        content = { model, modifier ->
            ProportionChart(
                model = model,
                modifier = modifier,
            )
        },
    ),
    galleryEntry(
        name = "YearGrid",
        family = GalleryFamily.CHART,
        blurb = "A year of day squares in a row per month, tinted by pages read on four steps; " +
            "tapping a read day emits an event, and while loading the grid keeps its layout and masks.",
        previews = YearGridUiModel,
        content = { model, modifier ->
            YearGrid(
                model = model,
                onEvent = {},
                modifier = modifier,
            )
        },
    ),
    galleryEntry(
        name = "RecentDaysGrid",
        family = GalleryFamily.CHART,
        blurb = "The last twelve weeks as 84 day squares filled column by column, tinted like the year grid; " +
            "not interactive, and while loading the grid keeps its layout and masks.",
        previews = RecentDaysGridUiModel,
        content = { model, modifier ->
            RecentDaysGrid(
                model = model,
                modifier = modifier,
            )
        },
    ),
    GalleryEntry(
        name = "ProgressBar",
        family = GalleryFamily.PROGRESS,
        blurb = "A determinate wavy bar for reading progress; it animates to each new fraction " +
            "and masks while loading. With an expected point it colours the stretch the reader is " +
            "behind or ahead of it.",
        fixtures = persistentListOf(
            GalleryFixture(
                label = "Partial",
                render = { modifier ->
                    ProgressBar(
                        fraction = 0.42f,
                        modifier = modifier,
                    )
                },
            ),
            GalleryFixture(
                label = "Behind",
                render = { modifier ->
                    ProgressBar(
                        fraction = 0.3f,
                        modifier = modifier,
                        expectedFraction = 0.5f,
                    )
                },
            ),
            GalleryFixture(
                label = "Ahead",
                render = { modifier ->
                    ProgressBar(
                        fraction = 0.6f,
                        modifier = modifier,
                        expectedFraction = 0.4f,
                    )
                },
            ),
            GalleryFixture(
                label = "Empty",
                render = { modifier ->
                    ProgressBar(
                        fraction = 0f,
                        modifier = modifier,
                    )
                },
            ),
            GalleryFixture(
                label = "Full",
                render = { modifier ->
                    ProgressBar(
                        fraction = 1f,
                        modifier = modifier,
                    )
                },
            ),
            GalleryFixture(
                label = "Loading",
                render = { modifier ->
                    ProgressBar(
                        fraction = 0f,
                        modifier = modifier,
                        isLoading = true,
                    )
                },
            ),
        ),
    ),
    galleryEntry(
        name = "StatNumber",
        family = GalleryFamily.STATISTIC,
        blurb = "A number bound to live state: it springs or rolls between values, and holds tabular figures " +
            "so digits don't jitter.",
        previews = StatNumberUiModel,
        content = { model, modifier ->
            StatNumber(
                model = model,
                modifier = modifier,
            )
        },
    ),
    galleryEntry(
        name = "StatTile",
        family = GalleryFamily.STATISTIC,
        blurb = "A labelled statistic on a tile, in a hero, standard or compact surface; while " +
            "loading only the number masks and the tile around it stays real.",
        previews = StatTileUiModel,
        content = { model, modifier ->
            StatTile(
                model = model,
                modifier = modifier,
            )
        },
    ),
)

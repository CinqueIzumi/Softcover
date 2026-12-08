package nl.rhaydus.softcover.feature.profile.presentation.collector

import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.domain.model.StatsScope
import nl.rhaydus.softcover.core.domain.model.resolve
import nl.rhaydus.softcover.core.profile.domain.model.DidNotFinishStats
import nl.rhaydus.softcover.core.profile.domain.model.DiversityStats
import nl.rhaydus.softcover.core.profile.domain.model.HourlyPages
import nl.rhaydus.softcover.core.profile.domain.model.MonthlyPages
import nl.rhaydus.softcover.core.profile.domain.model.PagesRead
import nl.rhaydus.softcover.core.profile.domain.model.ReadingListStats
import nl.rhaydus.softcover.core.profile.domain.model.ReadingStats
import nl.rhaydus.softcover.core.profile.domain.model.TimeToFinish
import nl.rhaydus.softcover.core.profile.domain.model.WrittenStats
import nl.rhaydus.softcover.feature.profile.presentation.event.StatsAtlasEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.atlasOpeningUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.atlasScopeLine
import nl.rhaydus.softcover.feature.profile.presentation.mapper.diversityChapterUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.diversityFinding
import nl.rhaydus.softcover.feature.profile.presentation.mapper.diversityMark
import nl.rhaydus.softcover.feature.profile.presentation.mapper.formatSplitCaption
import nl.rhaydus.softcover.feature.profile.presentation.mapper.formatSplitChart
import nl.rhaydus.softcover.feature.profile.presentation.mapper.genreEmptyCaption
import nl.rhaydus.softcover.feature.profile.presentation.mapper.hasFormatSplit
import nl.rhaydus.softcover.feature.profile.presentation.mapper.hasMonthlyPages
import nl.rhaydus.softcover.feature.profile.presentation.mapper.hasTimeOfDayPages
import nl.rhaydus.softcover.feature.profile.presentation.mapper.hasTopAuthors
import nl.rhaydus.softcover.feature.profile.presentation.mapper.inYourWordsUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.monthlyPagesChartUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.monthlyPagesHeader
import nl.rhaydus.softcover.feature.profile.presentation.mapper.monthlyPagesMark
import nl.rhaydus.softcover.feature.profile.presentation.mapper.monthlyPagesMonthSetKey
import nl.rhaydus.softcover.feature.profile.presentation.mapper.ratingsAverageTileUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.ratingsChartUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.ratingsEmptyCaption
import nl.rhaydus.softcover.feature.profile.presentation.mapper.ratingsFinding
import nl.rhaydus.softcover.feature.profile.presentation.mapper.ratingsHistogramCaption
import nl.rhaydus.softcover.feature.profile.presentation.mapper.ratingsMark
import nl.rhaydus.softcover.feature.profile.presentation.mapper.readingListFinding
import nl.rhaydus.softcover.feature.profile.presentation.mapper.readingListMark
import nl.rhaydus.softcover.feature.profile.presentation.mapper.readingRecordsUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.timeOfDayCaption
import nl.rhaydus.softcover.feature.profile.presentation.mapper.timeOfDayChartUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.timeToFinishUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.topAuthorRows
import nl.rhaydus.softcover.feature.profile.presentation.mapper.topAuthorsCaption
import nl.rhaydus.softcover.feature.profile.presentation.mapper.withFinding
import nl.rhaydus.softcover.feature.profile.presentation.mapper.wordsFinding
import nl.rhaydus.softcover.feature.profile.presentation.mapper.wordsMark
import nl.rhaydus.softcover.feature.profile.presentation.mapper.yourReadingListUiModel
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.StatsAtlasDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapter
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasContentsRowUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasUiState
import nl.rhaydus.toad.ActionScope

/**
 * The only writer of every section that answers for the selected scope: the opening tiles, who you
 * read, how you score, the format split, pages by month, pages by time of day, the time to finish, the
 * reading records, the books you put down and what you wrote, with their framing copy, the scope line
 * and the contents list. For genres it writes only whether any exist and the empty sentence;
 * `GenreRankingCollector` maps the rest off the stats written here.
 *
 * It stays idle until the history has landed, because the history decides the default scope and
 * observing the placeholder one first would flash the wrong numbers. Switching scope re-observes the
 * stats for the new range; the previous values stay on screen until they arrive, so the components
 * animate from one to the other. Today comes from the midnight-aware date stream, so a rolling window
 * re-resolves when the day turns.
 */
internal class AtlasScopedSectionsCollector : StatsAtlasCollector {
    override suspend fun onLaunch(
        scope: ActionScope<StatsAtlasUiState, StatsAtlasEvent, StatsAtlasLocalVariables>,
        dependencies: StatsAtlasDependencies,
    ) {
        val editionLanguagesPending = scope.state
            .map { it.editionLanguagesPending }
            .distinctUntilChanged()

        scope.state
            .map { state ->
                ScopeSnapshot(
                    scope = state.selectedScope,
                    isHistoryLoaded = state.readingHistory != null,
                )
            }
            .distinctUntilChanged()
            .flatMapLatest { snapshot ->
                if (snapshot.isHistoryLoaded) {
                    dependencies.observeSections(
                        scope = snapshot.scope,
                        editionLanguagesPending = editionLanguagesPending,
                    )
                } else {
                    emptyFlow()
                }
            }
            .collect { sections -> scope.setState { it.withSections(sections) } }
    }

    private fun StatsAtlasDependencies.observeSections(
        scope: StatsScope,
        editionLanguagesPending: Flow<Boolean>,
    ): Flow<ScopedSections> {
        return observeCurrentDateUseCase().flatMapLatest { today ->
            val range = scope.resolve(today)

            val libraryFetched = observeUnfetchedUserBookCountUseCase.isLibraryFetched()

            val fetchedAndSynced = combine(
                libraryFetched,
                observeQuotesSyncedUseCase(),
            ) { fetched, quotesSynced -> fetched && quotesSynced }

            val readingList = combine(
                observePagesReadUseCase(range).untilLibraryFetched(libraryFetched),
                observeDidNotFinishStatsUseCase(range).untilLibraryFetched(libraryFetched),
                observeReadingListStatsUseCase(range).untilLibraryFetched(libraryFetched),
            ) { pagesRead, didNotFinish, readingListStats ->
                Triple(
                    pagesRead,
                    didNotFinish,
                    readingListStats,
                )
            }

            combine(
                combine(
                    observeReadingStatsUseCase(range)
                        .untilLibraryFetched(libraryFetched),
                    observeMonthlyPagesReadUseCase(range),
                    observeHourlyPagesReadUseCase(range),
                    getHideBooksWithoutDetailAsFlowUseCase(),
                    observeTimeToFinishUseCase(range)
                        .untilLibraryFetched(libraryFetched),
                ) { stats, monthlyPages, hourlyPages, hideBooksWithoutDetail, timeToFinish ->
                    ScopedSections(
                        scope = scope,
                        today = today,
                        stats = stats,
                        diversity = null,
                        monthlyPages = monthlyPages,
                        hourlyPages = hourlyPages,
                        hideBooksWithoutDetail = hideBooksWithoutDetail,
                        timeToFinish = timeToFinish,
                        written = null,
                        pagesRead = null,
                        didNotFinish = null,
                        readingListStats = null,
                        editionLanguagesPending = true,
                    )
                },
                observeWrittenStatsUseCase(range).untilLibraryFetched(fetchedAndSynced),
                observeDiversityStatsUseCase(range)
                    .untilLibraryFetched(libraryFetched),
                readingList,
                editionLanguagesPending,
            ) { sections, written, diversity, (pagesRead, didNotFinish, readingListStats), languagesPending ->
                sections.copy(
                    diversity = diversity,
                    editionLanguagesPending = languagesPending,
                    written = written,
                    pagesRead = pagesRead,
                    didNotFinish = didNotFinish,
                    readingListStats = readingListStats,
                )
            }
        }
    }

    private fun StatsAtlasUiState.withSections(sections: ScopedSections): StatsAtlasUiState {
        val scope = sections.scope
        val hideBooksWithoutDetail = sections.hideBooksWithoutDetail
        val stats = sections.stats
        val monthlyPages = sections.monthlyPages
        val hourlyPages = sections.hourlyPages
        val ratings = stats?.ratings
        val booksRead = stats?.booksRead ?: 0

        val inYourWords = inYourWordsUiModel(
            written = sections.written,
            ownTags = stats?.ownTags,
            scope = scope,
        )

        val yourReadingList = yourReadingListUiModel(
            stats = sections.readingListStats,
            booksRead = stats?.booksRead,
            didNotFinish = sections.didNotFinish,
            scope = scope,
        )

        val monthlyHeader = monthlyPagesHeader(
            monthlyPages = monthlyPages,
            scope = scope,
            today = sections.today,
        )

        val diversityChapter = diversityChapterUiModel(
            stats = sections.diversity,
            hideBooksWithoutDetail = hideBooksWithoutDetail,
            scope = scope,
            editionLanguagesPending = sections.editionLanguagesPending,
        )

        return copy(
            readingStats = stats,
            scopeLine = atlasScopeLine(
                scope = scope,
                today = sections.today,
            ),
            opening = atlasOpeningUiModel(
                stats = stats,
                pagesRead = sections.pagesRead,
                scope = scope,
                today = sections.today,
            ),
            genreEmptyCaption = genreEmptyCaption(
                booksRead = booksRead,
                scope = scope,
            ),
            ratingsChart = ratingsChartUiModel(ratings),
            ratingsAverageTile = ratingsAverageTileUiModel(ratings),
            ratingsHistogramCaption = ratings?.let {
                ratingsHistogramCaption(
                    ratings = it,
                    scope = scope,
                )
            } ?: ratingsHistogramCaption,
            ratingsEmptyCaption = ratingsEmptyCaption(
                booksRead = booksRead,
                scope = scope,
            ),
            timeOfDayCaption = timeOfDayCaption(
                hourly = hourlyPages,
                scope = scope,
            ),
            timeOfDayChart = timeOfDayChartUiModel(hourlyPages),
            hasTimeOfDayPages = hasTimeOfDayPages(hourlyPages),
            monthlyPagesHeader = monthlyHeader,
            monthlyPagesChart = monthlyPagesChartUiModel(
                monthlyPages = monthlyPages,
                scope = scope,
                today = sections.today,
            ),
            hasMonthlyPages = hasMonthlyPages(monthlyPages),
            monthlyPagesMonthSetKey = monthlyPagesMonthSetKey(monthlyPages),
            topAuthorsCaption = topAuthorsCaption(
                topAuthors = stats?.topAuthors,
                booksRead = booksRead,
                scope = scope,
            ),
            topAuthorRows = topAuthorRows(stats?.topAuthors),
            hasTopAuthors = hasTopAuthors(stats?.topAuthors),
            formatSplitCaption = formatSplitCaption(
                split = stats?.formatSplit,
                booksRead = booksRead,
                scope = scope,
            ),
            formatSplitChart = formatSplitChart(stats?.formatSplit),
            hasFormatSplit = hasFormatSplit(stats?.formatSplit),
            timeToFinish = timeToFinishUiModel(
                timeToFinish = sections.timeToFinish,
                scope = scope,
            ),
            readingRecords = readingRecordsUiModel(
                stats = stats,
                timeToFinish = sections.timeToFinish,
                scope = scope,
            ),
            yourReadingList = yourReadingList,
            inYourWords = inYourWords,
            diversityChapter = diversityChapter,
            contentsRows = contentsRows.withScopedFindings(
                sections = sections,
                seasonsFinding = monthlyHeader.headlineText.orEmpty(),
            ),
        )
    }

    private fun ImmutableList<AtlasContentsRowUiModel>.withScopedFindings(
        sections: ScopedSections,
        seasonsFinding: String,
    ): ImmutableList<AtlasContentsRowUiModel> {
        var rows = withFinding(
            chapter = AtlasChapter.SEASONS_AND_RECORDS,
            finding = seasonsFinding,
            mark = monthlyPagesMark(
                monthlyPages = sections.monthlyPages,
                scope = sections.scope,
                today = sections.today,
            ),
        )

        sections.stats?.let { stats ->
            rows = rows.withFinding(
                chapter = AtlasChapter.YOUR_RATINGS,
                finding = ratingsFinding(stats.ratings),
                mark = ratingsMark(stats.ratings),
            )
        }

        sections.readingListStats?.let { readingList ->
            val read = sections.stats?.booksRead ?: return@let

            rows = rows.withFinding(
                chapter = AtlasChapter.YOUR_READING_LIST,
                finding = readingListFinding(
                    read = read,
                    added = readingList.addedCount,
                ),
                mark = readingListMark(
                    read = read,
                    added = readingList.addedCount,
                ),
            )
        }

        sections.written?.let { written ->
            rows = rows.withFinding(
                chapter = AtlasChapter.IN_YOUR_WORDS,
                finding = wordsFinding(written),
                mark = wordsMark(written),
            )
        }

        sections.diversity?.let { diversity ->
            rows = rows.withFinding(
                chapter = AtlasChapter.DIVERSITY_AND_PUBLICATION,
                finding = diversityFinding(diversity),
                mark = diversityMark(diversity),
            )
        }

        return rows
    }

    private data class ScopeSnapshot(
        val scope: StatsScope,
        val isHistoryLoaded: Boolean,
    )

    private data class ScopedSections(
        val scope: StatsScope,
        val today: LocalDate,
        val stats: ReadingStats?,
        val diversity: DiversityStats?,
        val monthlyPages: MonthlyPages,
        val hourlyPages: HourlyPages,
        val hideBooksWithoutDetail: Boolean,
        val timeToFinish: TimeToFinish?,
        val written: WrittenStats?,
        val pagesRead: PagesRead?,
        val didNotFinish: DidNotFinishStats?,
        val readingListStats: ReadingListStats?,
        val editionLanguagesPending: Boolean,
    )
}

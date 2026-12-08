package nl.rhaydus.softcover.feature.profile.presentation.screen.section

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.bookcard.BookCardEvent
import nl.rhaydus.softcover.core.component.header.PageMasthead
import nl.rhaydus.softcover.feature.profile.presentation.action.OnChapterOpenedAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnGenreRankingShowLessAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnGenreRankingShowMoreAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnHideBooksWithoutDetailToggledAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnMostQuotedBookTappedAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnOwnTagTappedAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnReadingDayTappedAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnRecommenderTappedAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnScopeSelectedAction
import nl.rhaydus.softcover.feature.profile.presentation.action.StatsAtlasAction
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapter
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasUiState

/** The overview page when [chapter] is null, else that chapter's page; shared by the mobile and desktop layouts. */
@Composable
internal fun ColumnScope.StatsAtlasBody(
    state: StatsAtlasUiState,
    chapter: AtlasChapter?,
    runAction: (StatsAtlasAction) -> Unit,
    onRecordEvent: (BookCardEvent) -> Unit,
    onWaitingEvent: (BookCardEvent) -> Unit,
) {
    if (chapter == null) {
        AtlasOverview(
            state = state,
            runAction = runAction,
        )
    } else {
        AtlasChapterPage(
            state = state,
            chapter = chapter,
            runAction = runAction,
            onRecordEvent = onRecordEvent,
            onWaitingEvent = onWaitingEvent,
        )
    }
}

@Composable
private fun ColumnScope.AtlasOverview(
    state: StatsAtlasUiState,
    runAction: (StatsAtlasAction) -> Unit,
) {
    PageMasthead(model = state.masthead)

    Spacer(modifier = Modifier.height(Spacing.xl))

    LibraryUpdateCallout(
        model = state.libraryUpdate,
        spacingBelow = Spacing.xl,
    )

    AtlasScopeSection(
        scopeChips = state.scopeChips,
        isHistoryLoaded = state.readingHistory != null,
        scopeLine = state.scopeLine,
        onScopeSelected = { runAction(OnScopeSelectedAction(statsScope = it)) },
        modifier = Modifier.fillMaxWidth(),
    )

    Spacer(modifier = Modifier.height(Spacing.xxxl))

    AtlasOpeningSection(
        opening = state.opening,
        modifier = Modifier.fillMaxWidth(),
    )

    Spacer(modifier = Modifier.height(Spacing.section))

    AtlasContentsSection(
        header = state.contentsHeader,
        rows = state.contentsRows,
        onRowClick = { runAction(OnChapterOpenedAction(chapter = it)) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ColumnScope.AtlasChapterPage(
    state: StatsAtlasUiState,
    chapter: AtlasChapter,
    runAction: (StatsAtlasAction) -> Unit,
    onRecordEvent: (BookCardEvent) -> Unit,
    onWaitingEvent: (BookCardEvent) -> Unit,
) {
    AtlasScopeSection(
        scopeChips = state.scopeChips,
        isHistoryLoaded = state.readingHistory != null,
        scopeLine = null,
        onScopeSelected = { runAction(OnScopeSelectedAction(statsScope = it)) },
        modifier = Modifier.fillMaxWidth(),
    )

    Spacer(modifier = Modifier.height(Spacing.xl))

    when (chapter) {
        AtlasChapter.YEAR_AT_A_GLANCE -> YearAtAGlanceChapter(
            header = state.yearAtAGlanceHeader,
            title = state.timeOfDayTitle,
            caption = state.timeOfDayCaption,
            chart = state.timeOfDayChart,
            yearGrid = state.yearGrid,
            currentStreakTile = state.currentStreakTile,
            longestStreakTile = state.longestStreakTile,
            onDayTapped = { date ->
                runAction(OnReadingDayTappedAction(date = date))
            },
            footnote = state.timeOfDayFootnote,
            hasTimeOfDayPages = state.hasTimeOfDayPages,
        )

        AtlasChapter.SEASONS_AND_RECORDS -> SeasonsAndRecordsChapter(
            header = state.monthlyPagesHeader,
            chart = state.monthlyPagesChart,
            monthSetKey = state.monthlyPagesMonthSetKey,
            hasMonthlyPages = state.hasMonthlyPages,
            topAuthorsTitle = state.topAuthorsTitle,
            topAuthorsCaption = state.topAuthorsCaption,
            topAuthorRows = state.topAuthorRows,
            hasTopAuthors = state.hasTopAuthors,
            formatSplitTitle = state.formatSplitTitle,
            formatSplitCaption = state.formatSplitCaption,
            formatSplitChart = state.formatSplitChart,
            hasFormatSplit = state.hasFormatSplit,
            readingRecords = state.readingRecords,
            onRecordEvent = onRecordEvent,
            timeToFinish = state.timeToFinish,
        )

        AtlasChapter.GENRES_AND_HOW_YOU_READ -> Column {
            GenresChapter(
                header = state.genreHeader,
                ranking = state.genreRanking,
                showMore = state.genreRankingShowMore,
                showLess = state.genreRankingShowLess,
                onShowMore = {
                    runAction(OnGenreRankingShowMoreAction())
                },
                onShowLess = {
                    runAction(OnGenreRankingShowLessAction())
                },
            )

            Spacer(modifier = Modifier.height(Spacing.xl))

            HowYouReadSection(
                model = state.howYouRead,
                isLoading = state.isReadingLifeLoading || state.howYouRead.isLoading,
            )
        }

        AtlasChapter.YOUR_RATINGS -> YourRatingsChapter(
            model = state.yourRatings,
            chart = state.ratingsChart,
            averageTile = state.ratingsAverageTile,
            totalRatings = state.ratingsTotal,
            caption = state.ratingsHistogramCaption,
            emptyCaption = state.ratingsEmptyCaption,
            isLoading = state.isReadingLifeLoading || state.yourRatings.isLoading,
        )

        AtlasChapter.YOUR_READING_LIST -> YourReadingListChapter(
            model = state.yourReadingList,
            waiting = state.waitingLongest,
            onWaitingEvent = onWaitingEvent,
        )

        AtlasChapter.IN_YOUR_WORDS -> InYourWordsChapter(
            model = state.inYourWords,
            onMostQuotedTapped = {
                runAction(OnMostQuotedBookTappedAction())
            },
            onOwnTagTapped = {
                runAction(OnOwnTagTappedAction(tagName = it))
            },
        )

        AtlasChapter.RECOMMENDERS_AND_SPENDING -> RecommendersAndSpendingChapter(
            recommenders = state.recommendersSection,
            spending = state.spendingSection,
            onRecommenderTapped = {
                runAction(OnRecommenderTappedAction(recommenderId = it))
            },
        )

        AtlasChapter.DIVERSITY_AND_PUBLICATION -> DiversityChapter(
            model = state.diversityChapter,
            hideBooksWithoutDetailToggle = state.hideBooksWithoutDetailToggle,
            isLoading = state.isReadingLifeLoading || state.diversityChapter.isLoading,
            onHideBooksWithoutDetailChange = {
                runAction(OnHideBooksWithoutDetailToggledAction(newValue = it))
            },
        )
    }

    Spacer(modifier = Modifier.height(Spacing.section))

    AtlasChapterLinks(
        links = state.chapterLinks.getValue(chapter),
        onOpen = { runAction(OnChapterOpenedAction(chapter = it)) },
    )
}

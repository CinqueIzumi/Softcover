package nl.rhaydus.softcover.feature.profile.presentation.screen

import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.domain.model.StatsScope
import nl.rhaydus.softcover.core.profile.domain.model.ReadingStreak
import nl.rhaydus.softcover.core.profile.domain.model.UserProfileData
import nl.rhaydus.softcover.feature.profile.presentation.mapper.ALL_TIME_SCOPE_KEY
import nl.rhaydus.softcover.feature.profile.presentation.mapper.COLLAPSED_GENRE_COUNT
import nl.rhaydus.softcover.feature.profile.presentation.mapper.atlasContentsRows
import nl.rhaydus.softcover.feature.profile.presentation.mapper.atlasOpeningUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.atlasScopeChips
import nl.rhaydus.softcover.feature.profile.presentation.mapper.currentStreakTile
import nl.rhaydus.softcover.feature.profile.presentation.mapper.diversityChapterUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.diversityFinding
import nl.rhaydus.softcover.feature.profile.presentation.mapper.diversityMark
import nl.rhaydus.softcover.feature.profile.presentation.mapper.formatSplitCaption
import nl.rhaydus.softcover.feature.profile.presentation.mapper.formatSplitChart
import nl.rhaydus.softcover.feature.profile.presentation.mapper.genreEmptyCaption
import nl.rhaydus.softcover.feature.profile.presentation.mapper.genreHeader
import nl.rhaydus.softcover.feature.profile.presentation.mapper.genreMark
import nl.rhaydus.softcover.feature.profile.presentation.mapper.genreRankingShowLess
import nl.rhaydus.softcover.feature.profile.presentation.mapper.genreRankingShowMore
import nl.rhaydus.softcover.feature.profile.presentation.mapper.genreRankingUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.hasFormatSplit
import nl.rhaydus.softcover.feature.profile.presentation.mapper.hasTimeOfDayPages
import nl.rhaydus.softcover.feature.profile.presentation.mapper.hasTopAuthors
import nl.rhaydus.softcover.feature.profile.presentation.mapper.howYouReadUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.inYourWordsUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.longestStreakTile
import nl.rhaydus.softcover.feature.profile.presentation.mapper.monthlyPagesChartUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.monthlyPagesHeader
import nl.rhaydus.softcover.feature.profile.presentation.mapper.monthlyPagesMark
import nl.rhaydus.softcover.feature.profile.presentation.mapper.monthlyPagesMonthSetKey
import nl.rhaydus.softcover.feature.profile.presentation.mapper.ratingsAverageTileUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.ratingsChartUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.ratingsFinding
import nl.rhaydus.softcover.feature.profile.presentation.mapper.ratingsMark
import nl.rhaydus.softcover.feature.profile.presentation.mapper.readingListFinding
import nl.rhaydus.softcover.feature.profile.presentation.mapper.readingListMark
import nl.rhaydus.softcover.feature.profile.presentation.mapper.readingRecordsUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.timeOfDayCaption
import nl.rhaydus.softcover.feature.profile.presentation.mapper.timeOfDayChartUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.timeToFinishUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.toRatingsHistogramCaption
import nl.rhaydus.softcover.feature.profile.presentation.mapper.topAuthorRows
import nl.rhaydus.softcover.feature.profile.presentation.mapper.topAuthorsCaption
import nl.rhaydus.softcover.feature.profile.presentation.mapper.waitingLongestUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.withFinding
import nl.rhaydus.softcover.feature.profile.presentation.mapper.wordsFinding
import nl.rhaydus.softcover.feature.profile.presentation.mapper.wordsMark
import nl.rhaydus.softcover.feature.profile.presentation.mapper.yearAtAGlanceHeader
import nl.rhaydus.softcover.feature.profile.presentation.mapper.yearFinding
import nl.rhaydus.softcover.feature.profile.presentation.mapper.yearGrid
import nl.rhaydus.softcover.feature.profile.presentation.mapper.yearMark
import nl.rhaydus.softcover.feature.profile.presentation.mapper.yourRatingsUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.yourReadingListUiModel
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.profileDidNotFinishPreview
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.profileDiversityStatsPreview
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.profileHourlyPagesPreview
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.profileHowYouReadStatsPreview
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.profileLongestWaitingPreview
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.profileMonthlyPagesPreview
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.profileOwnTagsPreview
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.profilePagesReadPreview
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.profileRatingsAgainstTraitsPreview
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.profileReadingActivityPreview
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.profileReadingHistoryPreview
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.profileReadingListStatsPreview
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.profileReadingStatsPreview
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.profileTimeToFinishPreview
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.profileWrittenStatsPreview
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapter
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasContentsMark
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasUiState

private val PreviewReadingStats = profileReadingStatsPreview()
private val PreviewReadingHistory = profileReadingHistoryPreview()
private val PreviewMonthlyPages = profileMonthlyPagesPreview()
private val PreviewHourlyPages = profileHourlyPagesPreview()

private val PreviewToday = LocalDate(
    year = 2026,
    month = 3,
    day = 14,
)

private val PreviewCurrentStreak = ReadingStreak(
    start = LocalDate(
        2026,
        3,
        10,
    ),
    end = LocalDate(
        2026,
        3,
        13,
    ),
)

private val PreviewLongestStreak = ReadingStreak(
    start = LocalDate(
        2025,
        3,
        10,
    ),
    end = LocalDate(
        2025,
        4,
        25,
    ),
)

private val PreviewProfileData = UserProfileData(
    profileImageUrl = "",
    name = "Elena Marchetti",
    username = "elenam",
    bio = "Mostly literary fiction, the occasional doorstop fantasy.",
)

internal val StatsAtlasPreviewState = StatsAtlasUiState(
    isLoading = false,
    userProfileData = PreviewProfileData,
    opening = atlasOpeningUiModel(
        stats = PreviewReadingStats,
        pagesRead = profilePagesReadPreview(),
    ),
    readingStats = PreviewReadingStats,
    readingHistory = PreviewReadingHistory,
    scopeChips = atlasScopeChips(
        yearsRead = PreviewReadingHistory.yearsRead,
        selectedKey = ALL_TIME_SCOPE_KEY,
    ),
    yearAtAGlanceHeader = yearAtAGlanceHeader(year = PreviewToday.year),
    yearGrid = yearGrid(
        activity = profileReadingActivityPreview(),
        year = 2025,
    ),
    currentStreakTile = currentStreakTile(
        streak = PreviewCurrentStreak,
        today = PreviewToday,
    ),
    longestStreakTile = longestStreakTile(
        streak = PreviewLongestStreak,
        year = 2025,
    ),
    timeOfDayCaption = timeOfDayCaption(
        hourly = PreviewHourlyPages,
        scope = StatsScope.AllTime,
    ),
    timeOfDayChart = timeOfDayChartUiModel(PreviewHourlyPages),
    hasTimeOfDayPages = hasTimeOfDayPages(PreviewHourlyPages),
    monthlyPagesHeader = monthlyPagesHeader(
        monthlyPages = PreviewMonthlyPages,
        scope = StatsScope.AllTime,
        today = PreviewToday,
    ),
    monthlyPagesChart = monthlyPagesChartUiModel(
        monthlyPages = PreviewMonthlyPages,
        scope = StatsScope.AllTime,
        today = PreviewToday,
    ),
    hasMonthlyPages = true,
    monthlyPagesMonthSetKey = monthlyPagesMonthSetKey(PreviewMonthlyPages),
    topAuthorsCaption = topAuthorsCaption(
        topAuthors = PreviewReadingStats.topAuthors,
        booksRead = PreviewReadingStats.booksRead,
        scope = StatsScope.AllTime,
    ),
    topAuthorRows = topAuthorRows(PreviewReadingStats.topAuthors),
    hasTopAuthors = hasTopAuthors(PreviewReadingStats.topAuthors),
    formatSplitCaption = formatSplitCaption(
        split = PreviewReadingStats.formatSplit,
        booksRead = PreviewReadingStats.booksRead,
        scope = StatsScope.AllTime,
    ),
    formatSplitChart = formatSplitChart(PreviewReadingStats.formatSplit),
    hasFormatSplit = hasFormatSplit(PreviewReadingStats.formatSplit),
    timeToFinish = timeToFinishUiModel(
        timeToFinish = profileTimeToFinishPreview(),
        scope = StatsScope.AllTime,
    ),
    readingRecords = readingRecordsUiModel(
        stats = PreviewReadingStats,
        timeToFinish = profileTimeToFinishPreview(),
        scope = StatsScope.AllTime,
    ),
    yourReadingList = yourReadingListUiModel(
        stats = profileReadingListStatsPreview(),
        booksRead = PreviewReadingStats.booksRead,
        didNotFinish = profileDidNotFinishPreview(),
        scope = StatsScope.AllTime,
    ),
    waitingLongest = waitingLongestUiModel(profileLongestWaitingPreview()),
    inYourWords = inYourWordsUiModel(
        written = profileWrittenStatsPreview(),
        ownTags = profileOwnTagsPreview(),
        scope = StatsScope.AllTime,
    ),
    genreHeader = genreHeader(
        slices = PreviewReadingStats.genres.slices,
        emptyCaption = genreEmptyCaption(booksRead = PreviewReadingStats.booksRead),
    ),
    genreRanking = genreRankingUiModel(
        slices = PreviewReadingStats.genres.slices,
        shownCount = COLLAPSED_GENRE_COUNT,
    ),
    genreRankingShowMore = genreRankingShowMore(
        slices = PreviewReadingStats.genres.slices,
        shownCount = COLLAPSED_GENRE_COUNT,
    ),
    genreRankingShowLess = genreRankingShowLess(
        slices = PreviewReadingStats.genres.slices,
        shownCount = COLLAPSED_GENRE_COUNT,
    ),
    diversityChapter = diversityChapterUiModel(
        stats = profileDiversityStatsPreview(),
        hideBooksWithoutDetail = false,
    ),
    howYouRead = howYouReadUiModel(
        stats = profileHowYouReadStatsPreview(),
        scope = StatsScope.AllTime,
    ),
    yourRatings = yourRatingsUiModel(profileRatingsAgainstTraitsPreview()),
    ratingsChart = ratingsChartUiModel(PreviewReadingStats.ratings),
    ratingsAverageTile = ratingsAverageTileUiModel(PreviewReadingStats.ratings),
    ratingsHistogramCaption = PreviewReadingStats.ratings.band.toRatingsHistogramCaption(),
    contentsRows = previewContentsRows(),
)

private fun previewContentsRows() = atlasContentsRows()
    .withFinding(
        chapter = AtlasChapter.YEAR_AT_A_GLANCE,
        finding = yearFinding(
            current = PreviewCurrentStreak,
            longest = PreviewLongestStreak,
        ),
        mark = yearMark(
            activity = profileReadingActivityPreview(),
            current = PreviewCurrentStreak,
            longest = PreviewLongestStreak,
            today = PreviewToday,
        ),
    )
    .withFinding(
        chapter = AtlasChapter.SEASONS_AND_RECORDS,
        finding = monthlyPagesHeader(
            monthlyPages = PreviewMonthlyPages,
            scope = StatsScope.AllTime,
            today = PreviewToday,
        ).headlineText.orEmpty(),
        mark = monthlyPagesMark(
            monthlyPages = PreviewMonthlyPages,
            scope = StatsScope.AllTime,
            today = PreviewToday,
        ),
    )
    .withFinding(
        chapter = AtlasChapter.GENRES_AND_HOW_YOU_READ,
        finding = genreHeader(
            slices = PreviewReadingStats.genres.slices,
            emptyCaption = genreEmptyCaption(booksRead = PreviewReadingStats.booksRead),
        ).headlineText.orEmpty(),
        mark = genreMark(PreviewReadingStats.genres.slices),
    )
    .withFinding(
        chapter = AtlasChapter.YOUR_RATINGS,
        finding = ratingsFinding(PreviewReadingStats.ratings),
        mark = ratingsMark(PreviewReadingStats.ratings),
    )
    .withFinding(
        chapter = AtlasChapter.YOUR_READING_LIST,
        finding = readingListFinding(
            read = PreviewReadingStats.booksRead,
            added = profileReadingListStatsPreview().addedCount,
        ),
        mark = readingListMark(
            read = PreviewReadingStats.booksRead,
            added = profileReadingListStatsPreview().addedCount,
        ),
    )
    .withFinding(
        chapter = AtlasChapter.IN_YOUR_WORDS,
        finding = wordsFinding(profileWrittenStatsPreview()),
        mark = wordsMark(profileWrittenStatsPreview()),
    )
    .withFinding(
        chapter = AtlasChapter.RECOMMENDERS_AND_SPENDING,
        finding = "Maya's picks land most often",
        mark = AtlasContentsMark.Figure("€412"),
    )
    .withFinding(
        chapter = AtlasChapter.DIVERSITY_AND_PUBLICATION,
        finding = diversityFinding(profileDiversityStatsPreview()),
        mark = diversityMark(profileDiversityStatsPreview()),
    )

internal val StatsAtlasChapterPreviewState = StatsAtlasPreviewState.copy(openChapter = AtlasChapter.YOUR_READING_LIST)

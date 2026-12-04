package nl.rhaydus.softcover.feature.profile.di

import nl.rhaydus.softcover.core.book.di.bookModule
import nl.rhaydus.softcover.core.corpus.di.corpusModule
import nl.rhaydus.softcover.core.domain.di.dispatcherModule
import nl.rhaydus.softcover.core.preferences.di.preferencesModule
import nl.rhaydus.softcover.core.presentation.di.presentationModule
import nl.rhaydus.softcover.core.profile.di.profileModule
import nl.rhaydus.softcover.feature.profile.presentation.collector.AddPersonSheetCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.AtlasLibraryUpdateCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.AtlasProfileDataCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.AtlasScopeChipsCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.AtlasScopedSectionsCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.DayDetailCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.EditionLanguagesCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.GenreRankingCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.HideBooksWithoutDetailCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.HowYouReadCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.PeopleCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.PeopleContentCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.PeopleNamesCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.PersonSheetCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.ProfileCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.ProfileLibraryUpdateCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.ReadingLifeCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.ReadingLifeShareCardCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.ReadingSummaryCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.RecentlyLovedCardsCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.RecommenderCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.RecommenderContentCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.RecommenderPageCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.RecommenderPeopleCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.RecommendersSectionCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.SpendingSectionCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.StatsAtlasCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.UserInformationCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.WaitingLongestCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.YearGridCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.YearHistoryCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.YearMetricToggleCollector
import nl.rhaydus.softcover.feature.profile.presentation.collector.YourRatingsCollector
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.PeopleScreenModel
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.ProfileScreenScreenModel
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderScreenModel
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.StatsAtlasScreenModel
import org.koin.dsl.bind
import org.koin.dsl.module

val profileScreenModule = module {
    includes(
        bookModule,
        corpusModule,
        dispatcherModule,
        profileModule,
        preferencesModule,
        presentationModule,
    )

    factory {
        ProfileScreenScreenModel(
            dispatchers = get(),
            initializers = getAll(),
            resetUserDataUseCase = get(),
            observeUserProfileDataUseCase = get(),
            observeReadingStatsUseCase = get(),
            observePagesReadUseCase = get(),
            observeReadingHistoryUseCase = get(),
            observeReadingActivityUseCase = get(),
            observeCurrentDateUseCase = get(),
            observeUnfetchedUserBookCountUseCase = get(),
            fillUnfetchedUserBooksUseCase = get(),
            refreshUserProfileStatsUseCase = get(),
        )
    }

    factory { UserInformationCollector() } bind ProfileCollector::class
    factory { ReadingLifeCollector() } bind ProfileCollector::class
    factory { ReadingLifeShareCardCollector() } bind ProfileCollector::class
    factory { ReadingSummaryCollector() } bind ProfileCollector::class
    factory { ProfileLibraryUpdateCollector() } bind ProfileCollector::class

    factory {
        StatsAtlasScreenModel(
            dispatchers = get(),
            initializers = getAll(),
            observeUserProfileDataUseCase = get(),
            observeReadingStatsUseCase = get(),
            observeDiversityStatsUseCase = get(),
            observeSpendStatsUseCase = get(),
            observeRecommendersInRangeUseCase = get(),
            observeHowYouReadStatsUseCase = get(),
            observeRatingsAgainstTraitsUseCase = get(),
            getCurrenciesUseCase = get(),
            getUsualCurrencyAsFlowUseCase = get(),
            observePagesReadUseCase = get(),
            observeDidNotFinishStatsUseCase = get(),
            observeMonthlyPagesReadUseCase = get(),
            observeHourlyPagesReadUseCase = get(),
            observeReadingActivityUseCase = get(),
            observeReadingDayUseCase = get(),
            observeReadingHistoryUseCase = get(),
            observeUnfetchedUserBookCountUseCase = get(),
            fillUnfetchedUserBooksUseCase = get(),
            refreshLibraryUseCase = get(),
            observeTimeToFinishUseCase = get(),
            observeReadingListStatsUseCase = get(),
            observeLongestWaitingUseCase = get(),
            observeWrittenStatsUseCase = get(),
            observeQuotesSyncedUseCase = get(),
            getHideBooksWithoutDetailAsFlowUseCase = get(),
            setHideBooksWithoutDetailUseCase = get(),
            observeBooksByIdsUseCase = get(),
            observeCurrentDateUseCase = get(),
            fillReaderEditionLanguagesUseCase = get(),
        )
    }

    factory { AtlasProfileDataCollector() } bind StatsAtlasCollector::class
    factory { AtlasScopeChipsCollector() } bind StatsAtlasCollector::class
    factory { RecentlyLovedCardsCollector() } bind StatsAtlasCollector::class
    factory { WaitingLongestCollector() } bind StatsAtlasCollector::class
    factory { AtlasScopedSectionsCollector() } bind StatsAtlasCollector::class
    factory { SpendingSectionCollector() } bind StatsAtlasCollector::class
    factory { RecommendersSectionCollector() } bind StatsAtlasCollector::class
    factory { HowYouReadCollector() } bind StatsAtlasCollector::class
    factory { YourRatingsCollector() } bind StatsAtlasCollector::class
    factory { HideBooksWithoutDetailCollector() } bind StatsAtlasCollector::class
    factory { EditionLanguagesCollector() } bind StatsAtlasCollector::class
    factory { AtlasLibraryUpdateCollector() } bind StatsAtlasCollector::class
    factory { YearMetricToggleCollector() } bind StatsAtlasCollector::class
    factory { YearHistoryCollector() } bind StatsAtlasCollector::class
    factory { GenreRankingCollector() } bind StatsAtlasCollector::class
    factory { YearGridCollector() } bind StatsAtlasCollector::class
    factory { DayDetailCollector() } bind StatsAtlasCollector::class

    factory { params ->
        RecommenderScreenModel(
            recommenderId = params.get(),
            observeRecommenderPageUseCase = get(),
            observeRecommendersUseCase = get(),
            updateRecommenderUseCase = get(),
            deleteRecommenderUseCase = get(),
            dispatchers = get(),
            initializers = getAll(),
        )
    }

    factory { RecommenderPageCollector() } bind RecommenderCollector::class
    factory { RecommenderContentCollector() } bind RecommenderCollector::class
    factory { RecommenderPeopleCollector() } bind RecommenderCollector::class
    factory { PersonSheetCollector() } bind RecommenderCollector::class

    factory {
        PeopleScreenModel(
            observeRecommenderStandingsUseCase = get(),
            observeRecommendersUseCase = get(),
            createRecommenderUseCase = get(),
            dispatchers = get(),
            initializers = getAll(),
        )
    }

    factory { PeopleContentCollector() } bind PeopleCollector::class
    factory { PeopleNamesCollector() } bind PeopleCollector::class
    factory { AddPersonSheetCollector() } bind PeopleCollector::class
}

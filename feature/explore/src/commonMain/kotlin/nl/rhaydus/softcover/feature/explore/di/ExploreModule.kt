package nl.rhaydus.softcover.feature.explore.di

import nl.rhaydus.softcover.core.book.di.bookModule
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.database.di.databaseModule
import nl.rhaydus.softcover.core.domain.di.dispatcherModule
import nl.rhaydus.softcover.core.identity.di.identityModule
import nl.rhaydus.softcover.core.lists.di.listsModule
import nl.rhaydus.softcover.core.network.di.apolloModule
import nl.rhaydus.softcover.core.preferences.di.preferencesModule
import nl.rhaydus.softcover.core.presentation.di.presentationModule
import nl.rhaydus.softcover.feature.explore.data.datasource.DismissedContinueSeriesLocalDataSource
import nl.rhaydus.softcover.feature.explore.data.datasource.DismissedContinueSeriesLocalDataSourceImpl
import nl.rhaydus.softcover.feature.explore.data.datasource.SearchLocalDataSource
import nl.rhaydus.softcover.feature.explore.data.datasource.SearchLocalDataSourceImpl
import nl.rhaydus.softcover.feature.explore.data.datasource.SearchRemoteDataSource
import nl.rhaydus.softcover.feature.explore.data.datasource.SearchRemoteDataSourceImpl
import nl.rhaydus.softcover.feature.explore.data.repository.ExploreRepositoryImpl
import nl.rhaydus.softcover.feature.explore.domain.repository.ExploreRepository
import nl.rhaydus.softcover.feature.explore.domain.usecase.ClearSearchResultsUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.DismissContinueSeriesBookUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.DismissContinueSeriesUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.EnrichDismissedContinueSeriesMetadataUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetBecauseYouReadBooksUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetContinueSeriesBooksUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetDismissedContinueSeriesBooksCountUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetDismissedContinueSeriesBooksUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetDismissedContinueSeriesCountUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetDismissedContinueSeriesUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetFeaturedUpcomingReleaseUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetMoodTagsUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetPreviousSearchQueriesUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetQueriedBooksHasMoreUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetQueriedBooksUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.ObserveLibraryCopiesUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.RemoveAllSearchQueriesUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.RemoveSearchQueryUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.SearchByMoodUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.SearchForNameUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.UndoContinueSeriesBookDismissalUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.UndoContinueSeriesDismissalUseCase
import nl.rhaydus.softcover.feature.explore.presentation.collector.BecauseYouReadCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.BecauseYouReadGenreSheetCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.BookCardModelsCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.ContinueSeriesBooksCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.ContinueSeriesMenuCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.CoverModelsCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.DismissedSuggestionsCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.EnrichDismissedMetadataCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.EnrichMetadataCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.ExploreCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.FeaturedCardCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.FeaturedUpcomingReleaseCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.HiddenSuggestionsCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.MastheadCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.MoodChipsCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.MoodTagsCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.MoodTilesCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.OfflineStateCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.PreviousQueriesCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.QueriedBooksCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.QueriedBooksHasMoreCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.RecentSearchChipsCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.RecommendedBooksCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.RecommendedMenuCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.SearchTopBarCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.SortPillCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.TrendingBooksCollector
import nl.rhaydus.softcover.feature.explore.presentation.collector.UnreleasedCoverOverlaysCollector
import nl.rhaydus.softcover.feature.explore.presentation.screenmodel.ExploreScreenScreenModel
import nl.rhaydus.softcover.feature.explore.presentation.screenmodel.HiddenSuggestionsScreenModel
import org.koin.dsl.bind
import org.koin.dsl.module

val exploreModule = module {
    includes(
        platformExploreModule,
        dispatcherModule,
        bookModule,
        identityModule,
        databaseModule,
        apolloModule,
        presentationModule,
        preferencesModule,
        listsModule,
    )

    factory {
        ExploreScreenScreenModel(
            getPreviousSearchQueriesUseCase = get(),
            getQueriedBooksUseCase = get(),
            getQueriedBooksHasMoreUseCase = get(),
            searchForNameUseCase = get(),
            clearSearchResultsUseCase = get(),
            observeLibraryCopiesUseCase = get(),
            removeSearchQueryUseCase = get(),
            removeAllSearchQueriesUseCase = get(),
            markBookAsWantToReadUseCase = get(),
            undoableBookRemover = get(),
            observeTrendingBooksUseCase = get(),
            refreshTrendingBooksUseCase = get(),
            observeTrendingFetchedAtUseCase = get(),
            observeRecommendedRailsUseCase = get(),
            refreshRecommendedFeedUseCase = get(),
            getContinueSeriesBooksUseCase = get(),
            dismissContinueSeriesBookUseCase = get(),
            dismissContinueSeriesUseCase = get(),
            undoContinueSeriesBookDismissalUseCase = get(),
            undoContinueSeriesDismissalUseCase = get(),
            hideRecommendedBookUseCase = get(),
            restoreRecommendedBookUseCase = get(),
            enrichDismissedContinueSeriesMetadataUseCase = get(),
            getFeaturedUpcomingReleaseUseCase = get(),
            getBecauseYouReadBooksUseCase = get(),
            getMoodTagsUseCase = get(),
            searchByMoodUseCase = get(),
            setBecauseYouReadGenreUseCase = get(),
            flows = getAll(),
            offlineCopy = get(),
            appDispatchers = get(),
        )
    }

    factory { PreviousQueriesCollector() } bind ExploreCollector::class

    factory { SearchTopBarCollector() } bind ExploreCollector::class
    factory { SortPillCollector() } bind ExploreCollector::class

    factory { QueriedBooksCollector() } bind ExploreCollector::class

    factory { QueriedBooksHasMoreCollector() } bind ExploreCollector::class

    factory { MastheadCollector() } bind ExploreCollector::class

    factory { OfflineStateCollector() } bind ExploreCollector::class

    factory { TrendingBooksCollector() } bind ExploreCollector::class

    factory { RecommendedBooksCollector() } bind ExploreCollector::class

    factory { ContinueSeriesBooksCollector() } bind ExploreCollector::class
    factory { ContinueSeriesMenuCollector() } bind ExploreCollector::class
    factory { RecommendedMenuCollector() } bind ExploreCollector::class

    factory { EnrichDismissedMetadataCollector() } bind ExploreCollector::class

    factory { FeaturedUpcomingReleaseCollector() } bind ExploreCollector::class

    factory { BecauseYouReadCollector() } bind ExploreCollector::class

    factory { BecauseYouReadGenreSheetCollector() } bind ExploreCollector::class

    factory { MoodTagsCollector() } bind ExploreCollector::class

    factory { RecentSearchChipsCollector() } bind ExploreCollector::class

    factory { MoodChipsCollector() } bind ExploreCollector::class

    factory { CoverModelsCollector() } bind ExploreCollector::class

    factory { UnreleasedCoverOverlaysCollector() } bind ExploreCollector::class

    factory { BookCardModelsCollector() } bind ExploreCollector::class

    factory { MoodTilesCollector() } bind ExploreCollector::class

    factory { FeaturedCardCollector() } bind ExploreCollector::class

    factory {
        HiddenSuggestionsScreenModel(
            getDismissedContinueSeriesBooksUseCase = get(),
            getDismissedContinueSeriesUseCase = get(),
            undoContinueSeriesBookDismissalUseCase = get(),
            undoContinueSeriesDismissalUseCase = get(),
            dismissContinueSeriesBookUseCase = get(),
            dismissContinueSeriesUseCase = get(),
            observeHiddenRecommendationsUseCase = get(),
            getDismissedContinueSeriesBooksCountUseCase = get(),
            getDismissedContinueSeriesCountUseCase = get(),
            observeHiddenRecommendationsCountUseCase = get(),
            hideRecommendedBookUseCase = get(),
            restoreRecommendedBookUseCase = get(),
            enrichDismissedContinueSeriesMetadataUseCase = get(),
            appDispatchers = get(),
            flows = getAll(),
        )
    }

    factory { DismissedSuggestionsCollector() } bind HiddenSuggestionsCollector::class

    factory { EnrichMetadataCollector() } bind HiddenSuggestionsCollector::class

    single<SearchLocalDataSource> {
        SearchLocalDataSourceImpl(dataStore = get())
    }

    single<SearchRemoteDataSource> {
        SearchRemoteDataSourceImpl(apolloClient = get())
    }

    single<DismissedContinueSeriesLocalDataSource> {
        DismissedContinueSeriesLocalDataSourceImpl(
            dao = get<SoftcoverDatabase>().dismissedContinueSeriesDao(),
        )
    }

    single<ExploreRepository> {
        ExploreRepositoryImpl(
            searchRemoteDataSource = get(),
            searchLocalDataSource = get(),
            dismissedContinueSeriesLocalDataSource = get(),
        )
    }

    factory {
        GetPreviousSearchQueriesUseCase(searchRepository = get())
    }

    factory {
        GetQueriedBooksUseCase(searchRepository = get())
    }

    factory {
        GetQueriedBooksHasMoreUseCase(searchRepository = get())
    }

    factory {
        RemoveAllSearchQueriesUseCase(searchRepository = get())
    }

    factory {
        RemoveSearchQueryUseCase(searchRepository = get())
    }

    factory {
        SearchForNameUseCase(
            searchRepository = get(),
            getUserIdUseCase = get(),
        )
    }

    factory {
        ClearSearchResultsUseCase(searchRepository = get())
    }

    factory {
        GetContinueSeriesBooksUseCase(
            booksRepository = get(),
            exploreRepository = get(),
        )
    }

    factory {
        DismissContinueSeriesBookUseCase(exploreRepository = get())
    }

    factory {
        ObserveLibraryCopiesUseCase(
            observeOwnedBookIds = get(),
            observeBooksByIds = get(),
        )
    }

    factory {
        DismissContinueSeriesUseCase(exploreRepository = get())
    }

    factory {
        UndoContinueSeriesBookDismissalUseCase(exploreRepository = get())
    }

    factory {
        UndoContinueSeriesDismissalUseCase(exploreRepository = get())
    }

    factory {
        GetDismissedContinueSeriesBooksUseCase(exploreRepository = get())
    }

    factory {
        GetDismissedContinueSeriesUseCase(exploreRepository = get())
    }

    factory {
        GetDismissedContinueSeriesBooksCountUseCase(exploreRepository = get())
    }

    factory {
        GetDismissedContinueSeriesCountUseCase(exploreRepository = get())
    }

    factory {
        EnrichDismissedContinueSeriesMetadataUseCase(
            exploreRepository = get(),
            booksRepository = get(),
        )
    }

    factory {
        GetFeaturedUpcomingReleaseUseCase(exploreRepository = get())
    }

    factory {
        GetBecauseYouReadBooksUseCase(
            booksRepository = get(),
            observeOwnedBookIds = get(),
            exploreRepository = get(),
            getBecauseYouReadGenreUseCase = get(),
        )
    }

    factory {
        GetMoodTagsUseCase(exploreRepository = get())
    }

    factory {
        SearchByMoodUseCase(exploreRepository = get())
    }
}

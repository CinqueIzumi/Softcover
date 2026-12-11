package nl.rhaydus.softcover.core.lists.di

import nl.rhaydus.softcover.core.book.di.bookModule
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.database.di.databaseModule
import nl.rhaydus.softcover.core.domain.di.dispatcherModule
import nl.rhaydus.softcover.core.lists.data.datasource.HiddenRecommendationsLocalDataSource
import nl.rhaydus.softcover.core.lists.data.datasource.HiddenRecommendationsLocalDataSourceImpl
import nl.rhaydus.softcover.core.lists.data.datasource.ListsLocalDataSource
import nl.rhaydus.softcover.core.lists.data.datasource.ListsLocalDataSourceImpl
import nl.rhaydus.softcover.core.lists.data.datasource.ListsRemoteDataSource
import nl.rhaydus.softcover.core.lists.data.datasource.ListsRemoteDataSourceImpl
import nl.rhaydus.softcover.core.lists.data.repository.HiddenRecommendationsRepositoryImpl
import nl.rhaydus.softcover.core.lists.data.repository.ListsRepositoryImpl
import nl.rhaydus.softcover.core.lists.domain.repository.HiddenRecommendationsRepository
import nl.rhaydus.softcover.core.lists.domain.repository.ListsRepository
import nl.rhaydus.softcover.core.lists.domain.usecase.AddBookToListUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.DrainPendingListWritesUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.GetRecommendedBooksUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.HideRecommendedBookUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveHiddenRecommendationsCountUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveHiddenRecommendationsUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveListEntriesForBooksUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveListFacetsUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveListPageUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveListStatsUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveListSummariesUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveOwnedBookIdsUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveRecommendedFeedUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveRecommendedRailsUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveSystemVibeFeedUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.RefreshRecommendedFeedUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.RemoveBookFromListUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ReorderListBooksUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.RestoreRecommendedBookUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.SetEditionAsOwnedUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.SetListRankedUseCase
import nl.rhaydus.softcover.core.network.di.apolloModule
import org.koin.dsl.module

val listsModule = module {
    includes(
        dispatcherModule,
        databaseModule,
        apolloModule,
        bookModule,
    )

    single<ListsRemoteDataSource> {
        ListsRemoteDataSourceImpl(
            apolloClient = get(),
            appDispatchers = get(),
        )
    }

    single<ListsLocalDataSource> {
        ListsLocalDataSourceImpl(dao = get())
    }

    single<HiddenRecommendationsLocalDataSource> {
        HiddenRecommendationsLocalDataSourceImpl(
            dao = get<SoftcoverDatabase>().hiddenRecommendationDao(),
        )
    }

    single<HiddenRecommendationsRepository> {
        HiddenRecommendationsRepositoryImpl(localDataSource = get())
    }

    single<ListsRepository> {
        ListsRepositoryImpl(
            listsRemoteDataSource = get(),
            listsLocalDataSource = get(),
            booksRepository = get(),
            applicationScope = get(),
            listWriteQueue = get(),
            listWriteDrainer = get(),
        )
    }

    factory {
        ObserveListSummariesUseCase(listsRepository = get())
    }

    factory {
        ObserveListPageUseCase(listsRepository = get())
    }

    factory {
        ObserveListStatsUseCase(listsRepository = get())
    }

    factory {
        ObserveListFacetsUseCase(listsRepository = get())
    }

    factory {
        ObserveListEntriesForBooksUseCase(listsRepository = get())
    }

    factory {
        SetEditionAsOwnedUseCase(listsRepository = get())
    }

    factory {
        AddBookToListUseCase(listsRepository = get())
    }

    factory {
        RemoveBookFromListUseCase(listsRepository = get())
    }

    factory {
        ReorderListBooksUseCase(listsRepository = get())
    }

    factory {
        SetListRankedUseCase(listsRepository = get())
    }

    factory {
        DrainPendingListWritesUseCase(listsRepository = get())
    }

    factory {
        ObserveOwnedBookIdsUseCase(booksRepository = get())
    }

    factory {
        GetRecommendedBooksUseCase(
            observeSystemVibeBooks = get(),
            observeOwnedBookIds = get(),
            hiddenRecommendationsRepository = get(),
        )
    }

    factory {
        HideRecommendedBookUseCase(hiddenRecommendationsRepository = get())
    }

    factory {
        RestoreRecommendedBookUseCase(hiddenRecommendationsRepository = get())
    }

    factory {
        ObserveHiddenRecommendationsUseCase(hiddenRecommendationsRepository = get())
    }

    factory {
        ObserveHiddenRecommendationsCountUseCase(hiddenRecommendationsRepository = get())
    }

    factory {
        ObserveSystemVibeFeedUseCase(
            getRecommendedBooks = get(),
            observeSystemVibeFetchedAt = get(),
            observeSystemVibeAwaitingGeneration = get(),
            observeSystemVibeDetails = get(),
            refreshSystemVibeBooks = get(),
        )
    }

    factory {
        ObserveRecommendedFeedUseCase(observeSystemVibeFeed = get())
    }

    factory {
        ObserveRecommendedRailsUseCase(observeSystemVibeFeed = get())
    }

    factory {
        RefreshRecommendedFeedUseCase(refreshSystemVibeBooks = get())
    }
}

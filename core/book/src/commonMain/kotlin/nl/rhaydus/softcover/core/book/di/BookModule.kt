package nl.rhaydus.softcover.core.book.di

import nl.rhaydus.softcover.core.book.data.datasource.BooksLocalDataSource
import nl.rhaydus.softcover.core.book.data.datasource.BooksLocalDataSourceImpl
import nl.rhaydus.softcover.core.book.data.datasource.BooksRemoteDataSource
import nl.rhaydus.softcover.core.book.data.datasource.BooksRemoteDataSourceImpl
import nl.rhaydus.softcover.core.book.data.datasource.ProgressHistoryLocalDataSource
import nl.rhaydus.softcover.core.book.data.datasource.ProgressHistoryLocalDataSourceImpl
import nl.rhaydus.softcover.core.book.data.datasource.UserTagsLocalDataSource
import nl.rhaydus.softcover.core.book.data.datasource.UserTagsLocalDataSourceImpl
import nl.rhaydus.softcover.core.book.data.datasource.UserTagsRemoteDataSource
import nl.rhaydus.softcover.core.book.data.datasource.UserTagsRemoteDataSourceImpl
import nl.rhaydus.softcover.core.book.data.repository.BooksRepositoryImpl
import nl.rhaydus.softcover.core.book.data.repository.ProgressHistoryRepositoryImpl
import nl.rhaydus.softcover.core.book.data.repository.SimilarBooksRepositoryImpl
import nl.rhaydus.softcover.core.book.data.repository.UserTagsRepositoryImpl
import nl.rhaydus.softcover.core.book.data.sync.OfflineUserBookSyncImpl
import nl.rhaydus.softcover.core.book.data.sync.UserBookCacheGate
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.book.domain.repository.ProgressHistoryRepository
import nl.rhaydus.softcover.core.book.domain.repository.SimilarBooksRepository
import nl.rhaydus.softcover.core.book.domain.repository.UserTagsRepository
import nl.rhaydus.softcover.core.book.domain.sync.OfflineUserBookSync
import nl.rhaydus.softcover.core.book.domain.usecase.AddBookByIsbnUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.CommitBookRemovalUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.DidNotFinishBookUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.FetchBookByIdUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.FillEditionLanguagesUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.FillUnfetchedUserBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.GetCurrentlyReadingBookIdAtUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.GetEditionsByBookIdUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.GetWantToReadUserBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.HasSyncedStatusesThisSessionUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.LoadSimilarBooksPageUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.MarkBookAsReadUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.MarkBookAsReadingUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.MarkBookAsWantToReadUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveBooksByIdsUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveCurrentlyReadingSpotUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveInProgressBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveInProgressPageUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveInProgressSummaryUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveLibraryStatusCountsUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveProgressUpdatesUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveRecentBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveRecentFetchedAtUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveShelfFacetsUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveShelfPageUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveShelfStatsUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveShelvedBookIdsUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveSystemVibeAwaitingGenerationUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveSystemVibeBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveSystemVibeDetailsUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveSystemVibeFetchedAtUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveTrendingBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveTrendingFetchedAtUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveUnfetchedUserBookCountUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveUpcomingBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveUpcomingFetchedAtUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveUserBookUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveUserTagsByBookUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveUserTagsForBookUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.PauseBookUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.PersistEditionImageUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.RecordBookProgressUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.RefreshRecentBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.RefreshSystemVibeBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.RefreshTrendingBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.RefreshUpcomingBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.RefreshUserTagsForBookUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ReorderShelfBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ResolveBookByIsbnUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ResumeIfPausedUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.SaveBookVerdictUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.SaveUserTagsUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.StageBookRemovalUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.UndoBookRemovalUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.UpdateBookEditionUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.UpdateBookProgressUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.UpdateBookRatingUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.UpdateBookReviewUseCase
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.database.dao.BookDao
import nl.rhaydus.softcover.core.database.dao.BookUserTagDao
import nl.rhaydus.softcover.core.database.di.databaseModule
import nl.rhaydus.softcover.core.deadlines.di.deadlinesModule
import nl.rhaydus.softcover.core.domain.di.dispatcherModule
import nl.rhaydus.softcover.core.identity.di.identityModule
import nl.rhaydus.softcover.core.network.di.apolloModule
import org.koin.dsl.module

val bookModule = module {
    includes(
        platformBookModule,
        dispatcherModule,
        databaseModule,
        deadlinesModule,
        apolloModule,
        identityModule,
    )

    single<BooksRemoteDataSource> {
        BooksRemoteDataSourceImpl(
            apolloClient = get(),
            appDispatchers = get(),
            userIdentityRepository = get(),
        )
    }

    single {
        UserBookCacheGate(
            booksLocalDataSource = get(),
            userTagsLocalDataSource = get(),
        )
    }

    single<BookUserTagDao> {
        get<SoftcoverDatabase>().bookUserTagDao()
    }

    single<UserTagsRemoteDataSource> {
        UserTagsRemoteDataSourceImpl(apolloClient = get())
    }

    single<UserTagsLocalDataSource> {
        UserTagsLocalDataSourceImpl(dao = get())
    }

    single<UserTagsRepository> {
        UserTagsRepositoryImpl(
            userTagsRemoteDataSource = get(),
            userTagsLocalDataSource = get(),
            userBookCacheGate = get(),
        )
    }

    factory {
        ObserveUserTagsByBookUseCase(userTagsRepository = get())
    }

    factory {
        ObserveUserTagsForBookUseCase(userTagsRepository = get())
    }

    factory {
        RefreshUserTagsForBookUseCase(
            userTagsRepository = get(),
            getUserIdUseCase = get(),
        )
    }

    factory {
        SaveUserTagsUseCase(userTagsRepository = get())
    }

    single<OfflineUserBookSync> {
        OfflineUserBookSyncImpl(
            userBookWriteQueue = get(),
            userBookWriteDrainer = get(),
            booksLocalDataSource = get(),
            userBookCacheGate = get(),
            userBookWriteLock = get(),
            networkAvailability = get(),
            applicationScope = get(),
        )
    }

    single<SimilarBooksRepository> {
        SimilarBooksRepositoryImpl(
            booksRemoteDataSource = get(),
            booksLocalDataSource = get(),
        )
    }

    factory {
        LoadSimilarBooksPageUseCase(similarBooksRepository = get())
    }

    factory {
        ObserveShelvedBookIdsUseCase(similarBooksRepository = get())
    }

    single<BooksRepository> {
        BooksRepositoryImpl(
            booksRemoteDataSource = get(),
            booksLocalDataSource = get(),
            userBookCacheGate = get(),
            networkAvailability = get(),
            offlineSync = get(),
            applicationScope = get(),
            appDispatchers = get(),
            progressHistoryLocalDataSource = get(),
            bookDeadlineRepository = get(),
        )
    }

    single<ProgressHistoryRepository> {
        ProgressHistoryRepositoryImpl(progressHistoryLocalDataSource = get())
    }

    factory {
        ObserveProgressUpdatesUseCase(progressHistoryRepository = get())
    }

    single<ProgressHistoryLocalDataSource> {
        ProgressHistoryLocalDataSourceImpl(dao = get<SoftcoverDatabase>().progressHistoryDao())
    }

    single<BooksLocalDataSource> {
        BooksLocalDataSourceImpl(
            dao = get(),
            editionImageStorage = get(),
            appDispatchers = get(),
        )
    }

    single<BookDao> {
        get<SoftcoverDatabase>().bookDao()
    }

    factory {
        ObserveUserBookUseCase(booksRepository = get())
    }

    factory {
        ObserveTrendingBooksUseCase(booksRepository = get())
    }

    factory {
        ObserveTrendingFetchedAtUseCase(booksRepository = get())
    }

    factory {
        RefreshTrendingBooksUseCase(booksRepository = get())
    }

    factory {
        ObserveRecentBooksUseCase(booksRepository = get())
    }

    factory {
        ObserveRecentFetchedAtUseCase(booksRepository = get())
    }

    factory {
        RefreshRecentBooksUseCase(booksRepository = get())
    }

    factory {
        ObserveSystemVibeBooksUseCase(booksRepository = get())
    }

    factory {
        ObserveSystemVibeFetchedAtUseCase(booksRepository = get())
    }

    factory {
        ObserveSystemVibeAwaitingGenerationUseCase(booksRepository = get())
    }

    factory {
        ObserveSystemVibeDetailsUseCase(booksRepository = get())
    }

    factory {
        RefreshSystemVibeBooksUseCase(booksRepository = get())
    }

    factory {
        ObserveUpcomingBooksUseCase(booksRepository = get())
    }

    factory {
        ObserveUpcomingFetchedAtUseCase(booksRepository = get())
    }

    factory {
        RefreshUpcomingBooksUseCase(booksRepository = get())
    }

    factory {
        ObserveBooksByIdsUseCase(booksRepository = get())
    }

    factory {
        ObserveShelfPageUseCase(booksRepository = get())
    }

    factory {
        ObserveShelfStatsUseCase(booksRepository = get())
    }

    factory {
        ObserveShelfFacetsUseCase(booksRepository = get())
    }

    factory {
        ObserveInProgressPageUseCase(booksRepository = get())
    }

    factory {
        ObserveInProgressBooksUseCase(booksRepository = get())
    }

    factory {
        ObserveInProgressSummaryUseCase(booksRepository = get())
    }

    factory {
        ObserveCurrentlyReadingSpotUseCase(booksRepository = get())
    }

    factory {
        GetCurrentlyReadingBookIdAtUseCase(booksRepository = get())
    }

    factory {
        HasSyncedStatusesThisSessionUseCase(booksRepository = get())
    }

    factory {
        GetWantToReadUserBooksUseCase(booksRepository = get())
    }

    factory {
        FetchBookByIdUseCase(
            booksRepository = get(),
        )
    }

    factory {
        FillEditionLanguagesUseCase(booksRepository = get())
    }

    factory {
        FillUnfetchedUserBooksUseCase(
            booksRepository = get(),
            getUserIdUseCase = get(),
        )
    }

    factory {
        ObserveUnfetchedUserBookCountUseCase(booksRepository = get())
    }

    factory {
        ObserveLibraryStatusCountsUseCase(booksRepository = get())
    }

    factory {
        ResolveBookByIsbnUseCase(
            booksRepository = get(),
            fetchBookByIdUseCase = get(),
        )
    }

    factory {
        AddBookByIsbnUseCase(
            booksRepository = get(),
            fetchBookByIdUseCase = get(),
        )
    }

    factory {
        GetEditionsByBookIdUseCase(booksRepository = get())
    }

    factory {
        MarkBookAsReadingUseCase(booksRepository = get())
    }

    factory {
        PauseBookUseCase(booksRepository = get())
    }

    factory {
        DidNotFinishBookUseCase(booksRepository = get())
    }

    factory {
        ResumeIfPausedUseCase(booksRepository = get())
    }

    factory {
        UpdateBookRatingUseCase(booksRepository = get())
    }

    factory {
        UpdateBookReviewUseCase(booksRepository = get())
    }

    factory {
        SaveBookVerdictUseCase(
            updateBookRatingUseCase = get(),
            updateBookReviewUseCase = get(),
        )
    }

    factory {
        MarkBookAsWantToReadUseCase(booksRepository = get())
    }

    factory {
        StageBookRemovalUseCase(booksRepository = get())
    }

    factory {
        UndoBookRemovalUseCase(booksRepository = get())
    }

    factory {
        CommitBookRemovalUseCase(booksRepository = get())
    }

    factory {
        MarkBookAsReadUseCase(repository = get())
    }

    factory {
        UpdateBookEditionUseCase(repository = get())
    }

    factory {
        UpdateBookProgressUseCase(repository = get())
    }

    factory {
        RecordBookProgressUseCase(
            markBookAsReadUseCase = get(),
            resumeIfPausedUseCase = get(),
            updateBookProgressUseCase = get(),
        )
    }

    factory {
        PersistEditionImageUseCase(booksRepository = get())
    }

    factory {
        ReorderShelfBooksUseCase(booksRepository = get())
    }
}

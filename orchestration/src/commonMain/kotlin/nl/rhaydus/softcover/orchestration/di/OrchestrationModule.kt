package nl.rhaydus.softcover.orchestration.di

import nl.rhaydus.softcover.core.auth.di.authModule
import nl.rhaydus.softcover.core.book.di.bookModule
import nl.rhaydus.softcover.core.connectivity.di.connectivityModule
import nl.rhaydus.softcover.core.corpus.di.corpusModule
import nl.rhaydus.softcover.core.database.PrivateRecordDatabase
import nl.rhaydus.softcover.core.database.di.databaseModule
import nl.rhaydus.softcover.core.deadlines.di.deadlinesModule
import nl.rhaydus.softcover.core.diagnostics.di.diagnosticsModule
import nl.rhaydus.softcover.core.domain.account.InitializeUserIdAndBooksUseCase
import nl.rhaydus.softcover.core.domain.account.LogOutAndDeleteUseCase
import nl.rhaydus.softcover.core.domain.account.ReAuthenticateUseCase
import nl.rhaydus.softcover.core.domain.account.RefreshLibraryUseCase
import nl.rhaydus.softcover.core.domain.account.ResetUserDataUseCase
import nl.rhaydus.softcover.core.domain.di.dispatcherModule
import nl.rhaydus.softcover.core.identity.di.identityModule
import nl.rhaydus.softcover.core.lists.di.listsModule
import nl.rhaydus.softcover.core.network.di.apolloModule
import nl.rhaydus.softcover.core.notification.di.notificationModule
import nl.rhaydus.softcover.core.personal.di.personalModule
import nl.rhaydus.softcover.core.preferences.di.preferencesModule
import nl.rhaydus.softcover.core.presentation.di.presentationModule
import nl.rhaydus.softcover.core.presentation.navigation.AppNavigator
import nl.rhaydus.softcover.core.presentation.navigation.ExternalNavigationRequests
import nl.rhaydus.softcover.core.presentation.session.ActiveSessionController
import nl.rhaydus.softcover.core.presentation.session.SessionAuthenticator
import nl.rhaydus.softcover.core.profile.di.profileModule
import nl.rhaydus.softcover.feature.app_update.di.appUpdateModule
import nl.rhaydus.softcover.feature.book_detail.di.bookDetailModule
import nl.rhaydus.softcover.feature.explore.di.exploreModule
import nl.rhaydus.softcover.feature.library.di.libraryModule
import nl.rhaydus.softcover.feature.lists.di.listsScreenModule
import nl.rhaydus.softcover.feature.onboarding.di.onboardingModule
import nl.rhaydus.softcover.feature.profile.di.profileScreenModule
import nl.rhaydus.softcover.feature.reading.di.readingModule
import nl.rhaydus.softcover.feature.scan.di.scanModule
import nl.rhaydus.softcover.feature.session.di.sessionModule
import nl.rhaydus.softcover.feature.settings.di.settingsModule
import nl.rhaydus.softcover.orchestration.data.datasource.PrivateRecordOwnershipLocalDataSource
import nl.rhaydus.softcover.orchestration.data.datasource.PrivateRecordOwnershipLocalDataSourceImpl
import nl.rhaydus.softcover.orchestration.data.repository.PrivateRecordOwnershipRepositoryImpl
import nl.rhaydus.softcover.orchestration.domain.repository.PrivateRecordOwnershipRepository
import nl.rhaydus.softcover.orchestration.navigation.AppNavigatorImpl
import nl.rhaydus.softcover.orchestration.navigation.ExternalNavigationRequestsImpl
import nl.rhaydus.softcover.orchestration.presentation.collector.OfflineBannerCollector
import nl.rhaydus.softcover.orchestration.presentation.collector.RootCollector
import nl.rhaydus.softcover.orchestration.presentation.screenmodel.BottomBarScreenModel
import nl.rhaydus.softcover.orchestration.presentation.screenmodel.RootScreenModel
import nl.rhaydus.softcover.orchestration.presentation.viewmodel.MainActivityViewModel
import nl.rhaydus.softcover.orchestration.session.ActiveSessionControllerImpl
import nl.rhaydus.softcover.orchestration.usecase.ClaimLegacyPrivateRecordsUseCase
import nl.rhaydus.softcover.orchestration.usecase.InitializeUserIdAndBooksUseCaseImpl
import nl.rhaydus.softcover.orchestration.usecase.LogOutAndDeleteUseCaseImpl
import nl.rhaydus.softcover.orchestration.usecase.ReAuthenticateUseCaseImpl
import nl.rhaydus.softcover.orchestration.usecase.RefreshLibraryOnStartUseCase
import nl.rhaydus.softcover.orchestration.usecase.RefreshLibraryUseCaseImpl
import nl.rhaydus.softcover.orchestration.usecase.ResetUserDataUseCaseImpl
import org.koin.dsl.bind
import org.koin.dsl.module

internal val orchestrationModule = module {
    includes(
        platformOrchestrationModule,
        presentationModule,
        dispatcherModule,
        databaseModule,
        apolloModule,
        notificationModule,
        preferencesModule,
        authModule,
        diagnosticsModule,
        identityModule,
        bookModule,
        listsModule,
        corpusModule,
        deadlinesModule,
        personalModule,
        profileModule,
        connectivityModule,
        bookDetailModule,
        exploreModule,
        libraryModule,
        listsScreenModule,
        onboardingModule,
        profileScreenModule,
        readingModule,
        scanModule,
        sessionModule,
        settingsModule,
        appUpdateModule,
    )

    factory { BottomBarScreenModel(appDispatchers = get()) }

    factory { OfflineBannerCollector() } bind RootCollector::class

    factory {
        RootScreenModel(
            networkAvailabilityProvider = get(),
            offlineCopy = get(),
            flows = getAll(),
            appDispatchers = get(),
        )
    }

    single<AppNavigator> { AppNavigatorImpl() }

    single<ExternalNavigationRequests> { ExternalNavigationRequestsImpl() }

    single<ActiveSessionController> {
        ActiveSessionControllerImpl(
            observeActiveSessionUseCase = get(),
            observeUserBookUseCase = get(),
            startReadingSessionUseCase = get(),
            stopReadingSessionUseCase = get(),
            pauseReadingSessionUseCase = get(),
            resumeReadingSessionUseCase = get(),
            recordBookProgressUseCase = get(),
            markBookAsReadUseCase = get(),
            applicationScope = get(),
            appDispatchers = get(),
            readingSessionLauncher = get(),
        )
    }

    single { get<PrivateRecordDatabase>().ownershipDao() }

    single<PrivateRecordOwnershipLocalDataSource> {
        PrivateRecordOwnershipLocalDataSourceImpl(
            dao = get(),
            bookDao = get(),
        )
    }

    single<PrivateRecordOwnershipRepository> {
        PrivateRecordOwnershipRepositoryImpl(localDataSource = get())
    }

    factory { ClaimLegacyPrivateRecordsUseCase(repository = get()) }

    single<MainActivityViewModel> {
        MainActivityViewModel(
            getUserIdUseCase = get(),
            claimLegacyPrivateRecordsUseCase = get(),
            refreshLibraryOnStartUseCase = get(),
            getThemeConfigurationUseCase = get(),
            drainPendingListWritesUseCase = get(),
            reAuthenticateUseCase = get(),
            resetUserDataUseCase = get(),
            isSignedInWithLegacyKeyUseCase = get(),
            observePendingAuthorizationUrlUseCase = get(),
            observeInterruptedSignInUseCase = get(),
            networkAvailabilityProvider = get(),
            externalNavigationRequests = get(),
            libraryFilterRequests = get(),
            applicationScope = get(),
        )
    }

    single<SessionAuthenticator> { get<MainActivityViewModel>() }

    factory<InitializeUserIdAndBooksUseCase> {
        InitializeUserIdAndBooksUseCaseImpl(
            settingsRepository = get(),
            claimLegacyPrivateRecordsUseCase = get(),
            refreshLibraryUseCase = get(),
        )
    }

    factory<ResetUserDataUseCase> {
        ResetUserDataUseCaseImpl(
            settingsRepository = get(),
            credentialRepository = get(),
            booksRepository = get(),
            profileRepository = get(),
            readingSessionRepository = get(),
            networkCacheCleaner = get(),
            networkAvailabilityProvider = get(),
        )
    }

    factory<LogOutAndDeleteUseCase> {
        LogOutAndDeleteUseCaseImpl(
            userIdentityRepository = get(),
            privateRecordOwnershipRepository = get(),
            resetUserDataUseCase = get(),
        )
    }

    single<ReAuthenticateUseCase> {
        ReAuthenticateUseCaseImpl(
            settingsRepository = get(),
            credentialRepository = get(),
            profileRepository = get(),
            authorizeWithHardcoverUseCase = get(),
            refreshLibraryUseCase = get(),
            refreshUserProfileStatsUseCase = get(),
        )
    }

    factory {
        RefreshLibraryOnStartUseCase(
            refreshLibraryUseCase = get(),
            fillUnfetchedUserBooksUseCase = get(),
        )
    }

    factory<RefreshLibraryUseCase> {
        RefreshLibraryUseCaseImpl(
            getUserIdUseCase = get(),
            booksRepository = get(),
            listsRepository = get(),
            settingsRepository = get(),
            syncReadingJournalUseCase = get(),
            applicationScope = get(),
            dispatchers = get(),
        )
    }
}

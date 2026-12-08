package nl.rhaydus.softcover.core.preferences.di

import nl.rhaydus.softcover.core.domain.auth.AuthTokenProvider
import nl.rhaydus.softcover.core.domain.di.dispatcherModule
import nl.rhaydus.softcover.core.network.di.apolloModule
import nl.rhaydus.softcover.core.preferences.data.datasource.ApiKeyLocalDataSource
import nl.rhaydus.softcover.core.preferences.data.datasource.ApiKeyLocalDataSourceImpl
import nl.rhaydus.softcover.core.preferences.data.datasource.SettingsLocalDataSource
import nl.rhaydus.softcover.core.preferences.data.datasource.SettingsLocalDataSourceImpl
import nl.rhaydus.softcover.core.preferences.data.datasource.SettingsRemoteDataSource
import nl.rhaydus.softcover.core.preferences.data.datasource.SettingsRemoteDataSourceImpl
import nl.rhaydus.softcover.core.preferences.data.repository.SettingsRepositoryImpl
import nl.rhaydus.softcover.core.preferences.domain.repository.SettingsRepository
import nl.rhaydus.softcover.core.preferences.domain.usecase.DismissPlanTodayUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetAskForMoodAfterProgressAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetBecauseYouReadGenreAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetConfirmFinishedBooksAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetCurrenciesUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetDateStyleAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetDesktopWindowStateAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetEnabledListIdsAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetEnabledStatusCodesAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetHideBooksWithoutDetailAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetKeepDiagnosticLogAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetLastUsedProgressUnitAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetLibraryGridLayoutAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetLibrarySortSettingsAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetLibraryTabOrderAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetReadingStreakEnabledAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetShelfSwipeEnabledAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetThemeConfigurationUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetUiScaleAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetUsualCurrencyAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.ObservePlanTodayDismissalsUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.ObserveQuotesSyncedUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.ObserveReadDatesBackfilledUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.ObserveReadingStatsBackfilledUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetBecauseYouReadGenreUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetDesktopWindowStateUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetHideBooksWithoutDetailUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetLastUsedProgressUnitUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetLibraryGridLayoutUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetLibrarySortUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetReadingStreakEnabledUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetShelfSwipeEnabledUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetUiScaleUseCase
import org.koin.dsl.module

val preferencesModule = module {
    includes(
        platformPreferencesModule,
        dispatcherModule,
        apolloModule,
    )

    single<ApiKeyLocalDataSource> {
        ApiKeyLocalDataSourceImpl(
            secureStorage = get(),
            appSettingsDataStore = get(),
            dispatchers = get(),
            legacySecureStorage = getOrNull(),
        )
    }

    single<AuthTokenProvider> { get<ApiKeyLocalDataSource>() }

    single<SettingsLocalDataSource> {
        SettingsLocalDataSourceImpl(
            appSettingsDataStore = get(),
            apiKeyLocalDataSource = get(),
        )
    }

    single<SettingsRemoteDataSource> {
        SettingsRemoteDataSourceImpl(apolloClient = get())
    }

    single<SettingsRepository> {
        SettingsRepositoryImpl(
            settingsLocalDataSource = get(),
            settingsRemoteDataSource = get(),
        )
    }

    factory { GetDateStyleAsFlowUseCase(settingsRepository = get()) }

    factory { GetLibraryGridLayoutAsFlowUseCase(settingsRepository = get()) }

    factory { GetLibrarySortSettingsAsFlowUseCase(settingsRepository = get()) }

    factory { GetEnabledStatusCodesAsFlowUseCase(settingsRepository = get()) }

    factory { GetEnabledListIdsAsFlowUseCase(settingsRepository = get()) }

    factory { GetLibraryTabOrderAsFlowUseCase(settingsRepository = get()) }

    factory { ObservePlanTodayDismissalsUseCase(settingsRepository = get()) }

    factory { ObserveReadingStatsBackfilledUseCase(settingsRepository = get()) }

    factory { ObserveReadDatesBackfilledUseCase(settingsRepository = get()) }

    factory { ObserveQuotesSyncedUseCase(settingsRepository = get()) }

    factory { SetLibraryGridLayoutUseCase(settingsRepository = get()) }

    factory { SetLibrarySortUseCase(settingsRepository = get()) }

    factory { DismissPlanTodayUseCase(settingsRepository = get()) }

    factory { GetDesktopWindowStateAsFlowUseCase(settingsRepository = get()) }

    factory { SetDesktopWindowStateUseCase(settingsRepository = get()) }

    factory { GetReadingStreakEnabledAsFlowUseCase(settingsRepository = get()) }

    factory { GetAskForMoodAfterProgressAsFlowUseCase(settingsRepository = get()) }

    factory { GetConfirmFinishedBooksAsFlowUseCase(settingsRepository = get()) }

    factory { GetKeepDiagnosticLogAsFlowUseCase(settingsRepository = get()) }

    factory { SetReadingStreakEnabledUseCase(settingsRepository = get()) }

    factory { GetShelfSwipeEnabledAsFlowUseCase(settingsRepository = get()) }

    factory { SetShelfSwipeEnabledUseCase(settingsRepository = get()) }

    factory { GetHideBooksWithoutDetailAsFlowUseCase(settingsRepository = get()) }

    factory { SetHideBooksWithoutDetailUseCase(settingsRepository = get()) }

    factory { GetUiScaleAsFlowUseCase(settingsRepository = get()) }

    factory { SetUiScaleUseCase(settingsRepository = get()) }

    factory { GetLastUsedProgressUnitAsFlowUseCase(settingsRepository = get()) }

    factory { SetLastUsedProgressUnitUseCase(settingsRepository = get()) }

    factory { GetBecauseYouReadGenreAsFlowUseCase(settingsRepository = get()) }

    factory { SetBecauseYouReadGenreUseCase(settingsRepository = get()) }

    factory { GetCurrenciesUseCase(currencyCatalog = get()) }

    factory {
        GetUsualCurrencyAsFlowUseCase(
            settingsRepository = get(),
            currencyCatalog = get(),
        )
    }

    single<GetThemeConfigurationUseCase> {
        GetThemeConfigurationUseCase(settingsRepository = get())
    }
}

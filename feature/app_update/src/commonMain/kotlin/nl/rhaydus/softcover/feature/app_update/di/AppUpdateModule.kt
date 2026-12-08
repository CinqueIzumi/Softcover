package nl.rhaydus.softcover.feature.app_update.di

import nl.rhaydus.softcover.core.domain.appupdate.ObserveAppUpdateStateUseCase
import nl.rhaydus.softcover.core.domain.di.dispatcherModule
import nl.rhaydus.softcover.feature.app_update.data.repository.AppUpdateRepositoryImpl
import nl.rhaydus.softcover.feature.app_update.domain.repository.AppUpdateRepository
import nl.rhaydus.softcover.feature.app_update.domain.usecase.CheckForAppUpdateUseCase
import nl.rhaydus.softcover.feature.app_update.domain.usecase.CompleteAppUpdateUseCase
import nl.rhaydus.softcover.feature.app_update.domain.usecase.ObserveAppUpdateStateUseCaseImpl
import nl.rhaydus.softcover.feature.app_update.domain.usecase.StartAppUpdateFlowUseCase
import org.koin.dsl.module

val appUpdateModule = module {
    includes(
        platformAppUpdateModule,
        dispatcherModule,
    )

    single<AppUpdateRepository> {
        AppUpdateRepositoryImpl(appUpdateDataSource = get())
    }

    factory<ObserveAppUpdateStateUseCase> {
        ObserveAppUpdateStateUseCaseImpl(appUpdateRepository = get())
    }

    factory {
        CheckForAppUpdateUseCase(appUpdateRepository = get())
    }

    factory {
        StartAppUpdateFlowUseCase(appUpdateRepository = get())
    }

    factory {
        CompleteAppUpdateUseCase(appUpdateRepository = get())
    }
}

package nl.rhaydus.softcover.feature.reading.di

import nl.rhaydus.softcover.core.book.di.bookModule
import nl.rhaydus.softcover.core.deadlines.di.deadlinesModule
import nl.rhaydus.softcover.core.domain.di.currentDateModule
import nl.rhaydus.softcover.core.domain.di.dispatcherModule
import nl.rhaydus.softcover.core.notification.di.notificationModule
import nl.rhaydus.softcover.core.personal.di.personalModule
import nl.rhaydus.softcover.core.preferences.di.preferencesModule
import nl.rhaydus.softcover.core.presentation.di.presentationModule
import nl.rhaydus.softcover.core.profile.di.profileModule
import nl.rhaydus.softcover.core.progresssheet.di.progressSheetModule
import nl.rhaydus.softcover.feature.reading.presentation.collector.BookCardModelsCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.BookDeadlinesCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.CoverModelsCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.CurrentlyReadingBooksCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.DateStyleCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.DeadlineModelsCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.FeaturedBookCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.MastheadCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.MoodMomentSheetCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.OnHoldBooksCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.PlanTodayDismissalsCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.ProgressSheetCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.ReadingActivityCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.ReadingCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.ReadingPaceForecastCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.ReadingReadinessCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.SessionStartAvailabilityCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.TrendingBooksLoader
import nl.rhaydus.softcover.feature.reading.presentation.collector.VerdictSheetCollector
import nl.rhaydus.softcover.feature.reading.presentation.collector.WantToReadCollector
import nl.rhaydus.softcover.feature.reading.presentation.screenmodel.ReadingScreenScreenModel
import org.koin.dsl.bind
import org.koin.dsl.module

val readingModule = module {
    includes(
        currentDateModule,
        dispatcherModule,
        bookModule,
        deadlinesModule,
        personalModule,
        preferencesModule,
        profileModule,
        progressSheetModule,
        notificationModule,
        presentationModule,
    )

    factory {
        ReadingScreenScreenModel(
            getCurrentlyReadingBooksUseCase = get(),
            updateBookProgressUseCase = get(),
            markBookAsReadUseCase = get(),
            saveBookVerdictUseCase = get(),
            refreshLibraryUseCase = get(),
            recordBookProgressUseCase = get(),
            observeAllBookDeadlinesUseCase = get(),
            observeCurrentDateUseCase = get(),
            getDateStyleAsFlowUseCase = get(),
            observePlanTodayDismissalsUseCase = get(),
            dismissPlanTodayUseCase = get(),
            getWantToReadUserBooksUseCase = get(),
            getPausedUserBooksUseCase = get(),
            observeOnHoldFoldedUseCase = get(),
            setOnHoldFoldedUseCase = get(),
            observeTrendingBooksUseCase = get(),
            refreshTrendingBooksUseCase = get(),
            observeReadingActivityUseCase = get(),
            getReadingStreakEnabledAsFlowUseCase = get(),
            progressSheetSlice = get(),
            moodMomentSheetSlice = get(),
            observeReadingJournalHistoryUseCase = get(),
            syncReadingJournalUseCase = get(),
            activeSessionController = get(),
            appDispatchers = get(),
            flows = getAll(),
        )
    }

    factory { CurrentlyReadingBooksCollector() } bind ReadingCollector::class
    factory { ProgressSheetCollector() } bind ReadingCollector::class
    factory { MoodMomentSheetCollector() } bind ReadingCollector::class
    factory { VerdictSheetCollector() } bind ReadingCollector::class
    factory { CoverModelsCollector() } bind ReadingCollector::class
    factory { FeaturedBookCollector() } bind ReadingCollector::class
    factory { DeadlineModelsCollector() } bind ReadingCollector::class
    factory { BookCardModelsCollector() } bind ReadingCollector::class
    factory { BookDeadlinesCollector() } bind ReadingCollector::class
    factory { DateStyleCollector() } bind ReadingCollector::class
    factory { PlanTodayDismissalsCollector() } bind ReadingCollector::class
    factory { WantToReadCollector() } bind ReadingCollector::class
    factory { OnHoldBooksCollector() } bind ReadingCollector::class
    factory { TrendingBooksLoader() } bind ReadingCollector::class
    factory { ReadingActivityCollector() } bind ReadingCollector::class
    factory { ReadingPaceForecastCollector() } bind ReadingCollector::class
    factory { MastheadCollector() } bind ReadingCollector::class
    factory { ReadingReadinessCollector() } bind ReadingCollector::class
    factory { SessionStartAvailabilityCollector() } bind ReadingCollector::class
}

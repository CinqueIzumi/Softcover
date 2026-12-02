package nl.rhaydus.softcover.feature.profile.presentation.screenmodel

import cafe.adriel.voyager.core.model.screenModelScope
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveBooksByIdsUseCase
import nl.rhaydus.softcover.core.domain.account.RefreshLibraryUseCase
import nl.rhaydus.softcover.core.domain.util.ObserveCurrentDateUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetCurrenciesUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetHideBooksWithoutDetailAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetUsualCurrencyAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.ObserveQuotesSyncedUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.ObserveReadDatesBackfilledUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.ObserveReadingStatsBackfilledUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetHideBooksWithoutDetailUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.FillReaderEditionLanguagesUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveDidNotFinishStatsUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveDiversityStatsUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveHourlyPagesReadUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveHowYouReadStatsUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveLongestWaitingUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveMonthlyPagesReadUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObservePagesReadUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveRatingsAgainstTraitsUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveReadingActivityUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveReadingDayUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveReadingHistoryUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveReadingListStatsUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveReadingStatsUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveRecommendersInRangeUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveSpendStatsUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveTimeToFinishUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveUserProfileDataUseCase
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveWrittenStatsUseCase
import nl.rhaydus.softcover.feature.profile.presentation.action.StatsAtlasAction
import nl.rhaydus.softcover.feature.profile.presentation.collector.StatsAtlasCollector
import nl.rhaydus.softcover.feature.profile.presentation.event.StatsAtlasEvent
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasUiState
import nl.rhaydus.toad.ToadScreenModel

internal class StatsAtlasScreenModel(
    observeUserProfileDataUseCase: ObserveUserProfileDataUseCase,
    observeReadingStatsUseCase: ObserveReadingStatsUseCase,
    observeDiversityStatsUseCase: ObserveDiversityStatsUseCase,
    observeSpendStatsUseCase: ObserveSpendStatsUseCase,
    observeRecommendersInRangeUseCase: ObserveRecommendersInRangeUseCase,
    observeHowYouReadStatsUseCase: ObserveHowYouReadStatsUseCase,
    observeRatingsAgainstTraitsUseCase: ObserveRatingsAgainstTraitsUseCase,
    getCurrenciesUseCase: GetCurrenciesUseCase,
    getUsualCurrencyAsFlowUseCase: GetUsualCurrencyAsFlowUseCase,
    observePagesReadUseCase: ObservePagesReadUseCase,
    observeDidNotFinishStatsUseCase: ObserveDidNotFinishStatsUseCase,
    observeMonthlyPagesReadUseCase: ObserveMonthlyPagesReadUseCase,
    observeHourlyPagesReadUseCase: ObserveHourlyPagesReadUseCase,
    observeReadingActivityUseCase: ObserveReadingActivityUseCase,
    observeReadingDayUseCase: ObserveReadingDayUseCase,
    observeReadingHistoryUseCase: ObserveReadingHistoryUseCase,
    observeReadingStatsBackfilledUseCase: ObserveReadingStatsBackfilledUseCase,
    observeReadDatesBackfilledUseCase: ObserveReadDatesBackfilledUseCase,
    refreshLibraryUseCase: RefreshLibraryUseCase,
    observeTimeToFinishUseCase: ObserveTimeToFinishUseCase,
    observeReadingListStatsUseCase: ObserveReadingListStatsUseCase,
    observeLongestWaitingUseCase: ObserveLongestWaitingUseCase,
    observeWrittenStatsUseCase: ObserveWrittenStatsUseCase,
    observeQuotesSyncedUseCase: ObserveQuotesSyncedUseCase,
    getHideBooksWithoutDetailAsFlowUseCase: GetHideBooksWithoutDetailAsFlowUseCase,
    setHideBooksWithoutDetailUseCase: SetHideBooksWithoutDetailUseCase,
    observeBooksByIdsUseCase: ObserveBooksByIdsUseCase,
    observeCurrentDateUseCase: ObserveCurrentDateUseCase,
    fillReaderEditionLanguagesUseCase: FillReaderEditionLanguagesUseCase,
    dispatchers: AppDispatchers,
    initializers: List<StatsAtlasCollector>,
) : ToadScreenModel<
        StatsAtlasUiState,
        StatsAtlasEvent,
        StatsAtlasDependencies,
        StatsAtlasCollector,
        StatsAtlasLocalVariables,
    >(
        initializers = initializers,
        initialState = StatsAtlasUiState(),
        initialLocalVariables = StatsAtlasLocalVariables(),
    ) {
    override val dependencies: StatsAtlasDependencies = StatsAtlasDependencies(
        observeUserProfileDataUseCase = observeUserProfileDataUseCase,
        observeReadingStatsUseCase = observeReadingStatsUseCase,
        observeDiversityStatsUseCase = observeDiversityStatsUseCase,
        observeSpendStatsUseCase = observeSpendStatsUseCase,
        observeRecommendersInRangeUseCase = observeRecommendersInRangeUseCase,
        observeHowYouReadStatsUseCase = observeHowYouReadStatsUseCase,
        observeRatingsAgainstTraitsUseCase = observeRatingsAgainstTraitsUseCase,
        getCurrenciesUseCase = getCurrenciesUseCase,
        getUsualCurrencyAsFlowUseCase = getUsualCurrencyAsFlowUseCase,
        observePagesReadUseCase = observePagesReadUseCase,
        observeDidNotFinishStatsUseCase = observeDidNotFinishStatsUseCase,
        observeMonthlyPagesReadUseCase = observeMonthlyPagesReadUseCase,
        observeHourlyPagesReadUseCase = observeHourlyPagesReadUseCase,
        observeReadingActivityUseCase = observeReadingActivityUseCase,
        observeReadingDayUseCase = observeReadingDayUseCase,
        observeReadingHistoryUseCase = observeReadingHistoryUseCase,
        observeReadingStatsBackfilledUseCase = observeReadingStatsBackfilledUseCase,
        observeReadDatesBackfilledUseCase = observeReadDatesBackfilledUseCase,
        refreshLibraryUseCase = refreshLibraryUseCase,
        observeTimeToFinishUseCase = observeTimeToFinishUseCase,
        observeReadingListStatsUseCase = observeReadingListStatsUseCase,
        observeLongestWaitingUseCase = observeLongestWaitingUseCase,
        observeWrittenStatsUseCase = observeWrittenStatsUseCase,
        observeQuotesSyncedUseCase = observeQuotesSyncedUseCase,
        getHideBooksWithoutDetailAsFlowUseCase = getHideBooksWithoutDetailAsFlowUseCase,
        setHideBooksWithoutDetailUseCase = setHideBooksWithoutDetailUseCase,
        observeBooksByIdsUseCase = observeBooksByIdsUseCase,
        observeCurrentDateUseCase = observeCurrentDateUseCase,
        fillReaderEditionLanguagesUseCase = fillReaderEditionLanguagesUseCase,
        mainDispatcher = dispatchers.main,
        coroutineScope = screenModelScope,
    )

    init {
        startInitializers()
    }

    fun runAction(action: StatsAtlasAction) = dispatch(action)
}

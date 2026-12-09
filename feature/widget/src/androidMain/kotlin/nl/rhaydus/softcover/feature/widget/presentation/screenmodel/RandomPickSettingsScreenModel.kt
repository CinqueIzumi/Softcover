package nl.rhaydus.softcover.feature.widget.presentation.screenmodel

import cafe.adriel.voyager.core.model.screenModelScope
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveListSummariesUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetThemeConfigurationUseCase
import nl.rhaydus.softcover.feature.widget.domain.usecase.GetRandomPickSettingsUseCase
import nl.rhaydus.softcover.feature.widget.domain.usecase.SaveRandomPickSettingsUseCase
import nl.rhaydus.softcover.feature.widget.presentation.action.RandomPickSettingsAction
import nl.rhaydus.softcover.feature.widget.presentation.collector.RandomPickSettingsCollector
import nl.rhaydus.softcover.feature.widget.presentation.event.RandomPickSettingsEvent
import nl.rhaydus.softcover.feature.widget.presentation.glance.WidgetRepainter
import nl.rhaydus.softcover.feature.widget.presentation.state.RandomPickSettingsLocalVariables
import nl.rhaydus.softcover.feature.widget.presentation.state.RandomPickSettingsUiState
import nl.rhaydus.toad.ToadScreenModel

internal class RandomPickSettingsScreenModel(
    getRandomPickSettings: GetRandomPickSettingsUseCase,
    saveRandomPickSettings: SaveRandomPickSettingsUseCase,
    repainter: WidgetRepainter,
    getThemeConfiguration: GetThemeConfigurationUseCase,
    observeListSummaries: ObserveListSummariesUseCase,
    appDispatchers: AppDispatchers,
    flows: List<RandomPickSettingsCollector>,
) : ToadScreenModel<
        RandomPickSettingsUiState,
        RandomPickSettingsEvent,
        RandomPickSettingsDependencies,
        RandomPickSettingsCollector,
        RandomPickSettingsLocalVariables,
    >(
        initialState = RandomPickSettingsUiState(),
        initialLocalVariables = RandomPickSettingsLocalVariables(),
        initializers = flows,
    ) {
    override val dependencies = RandomPickSettingsDependencies(
        getRandomPickSettings = getRandomPickSettings,
        saveRandomPickSettings = saveRandomPickSettings,
        repainter = repainter,
        getThemeConfiguration = getThemeConfiguration,
        observeListSummaries = observeListSummaries,
        mainDispatcher = appDispatchers.main,
        coroutineScope = screenModelScope,
    )

    init {
        startInitializers()
    }

    fun runAction(action: RandomPickSettingsAction) = dispatch(action = action)
}

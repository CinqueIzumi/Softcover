package nl.rhaydus.softcover.feature.settings.presentation.screenmodel

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import nl.rhaydus.softcover.core.diagnostics.domain.usecase.GetDiagnosticLogReportUseCase
import nl.rhaydus.softcover.core.diagnostics.domain.usecase.SetKeepDiagnosticLogUseCase
import nl.rhaydus.softcover.core.domain.appupdate.ObserveAppUpdateStateUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetAskForMoodAfterProgressAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetConfirmFinishedBooksAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetDateStyleAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetKeepDiagnosticLogAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetReadingStreakEnabledAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetShelfSwipeEnabledAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetThemeConfigurationUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetUiScaleAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetUsualCurrencyAsFlowUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetReadingStreakEnabledUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetShelfSwipeEnabledUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.SetUiScaleUseCase
import nl.rhaydus.softcover.feature.settings.domain.usecase.SetAskForMoodAfterProgressUseCase
import nl.rhaydus.softcover.feature.settings.domain.usecase.SetBottomBarStyleUseCase
import nl.rhaydus.softcover.feature.settings.domain.usecase.SetColorPaletteUseCase
import nl.rhaydus.softcover.feature.settings.domain.usecase.SetConfirmFinishedBooksUseCase
import nl.rhaydus.softcover.feature.settings.domain.usecase.SetDateStyleUseCase
import nl.rhaydus.softcover.feature.settings.domain.usecase.SetDynamicColorUseCase
import nl.rhaydus.softcover.feature.settings.domain.usecase.SetThemeModeUseCase
import nl.rhaydus.toad.ActionDependencies

internal data class SettingsScreenDependencies(
    val getThemeConfigurationUseCase: GetThemeConfigurationUseCase,
    val setBottomBarStyleUseCase: SetBottomBarStyleUseCase,
    val setThemeModeUseCase: SetThemeModeUseCase,
    val setColorPaletteUseCase: SetColorPaletteUseCase,
    val setDynamicColorUseCase: SetDynamicColorUseCase,
    val setDateStyleUseCase: SetDateStyleUseCase,
    val getDateStyleAsFlowUseCase: GetDateStyleAsFlowUseCase,
    val getReadingStreakEnabledAsFlowUseCase: GetReadingStreakEnabledAsFlowUseCase,
    val setReadingStreakEnabledUseCase: SetReadingStreakEnabledUseCase,
    val getShelfSwipeEnabledAsFlowUseCase: GetShelfSwipeEnabledAsFlowUseCase,
    val setShelfSwipeEnabledUseCase: SetShelfSwipeEnabledUseCase,
    val getUiScaleAsFlowUseCase: GetUiScaleAsFlowUseCase,
    val setUiScaleUseCase: SetUiScaleUseCase,
    val getUsualCurrencyAsFlowUseCase: GetUsualCurrencyAsFlowUseCase,
    val getAskForMoodAfterProgressAsFlowUseCase: GetAskForMoodAfterProgressAsFlowUseCase,
    val setAskForMoodAfterProgressUseCase: SetAskForMoodAfterProgressUseCase,
    val getConfirmFinishedBooksAsFlowUseCase: GetConfirmFinishedBooksAsFlowUseCase,
    val setConfirmFinishedBooksUseCase: SetConfirmFinishedBooksUseCase,
    val getKeepDiagnosticLogAsFlowUseCase: GetKeepDiagnosticLogAsFlowUseCase,
    val setKeepDiagnosticLogUseCase: SetKeepDiagnosticLogUseCase,
    val getDiagnosticLogReportUseCase: GetDiagnosticLogReportUseCase,
    val observeAppUpdateStateUseCase: ObserveAppUpdateStateUseCase,
    override val coroutineScope: CoroutineScope,
    override val mainDispatcher: CoroutineDispatcher,
) : ActionDependencies()

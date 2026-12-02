package nl.rhaydus.softcover.core.preferences.data.repository

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.domain.model.BottomBarStyle
import nl.rhaydus.softcover.core.domain.model.ColorPalette
import nl.rhaydus.softcover.core.domain.model.DateStyle
import nl.rhaydus.softcover.core.domain.model.DesktopWindowState
import nl.rhaydus.softcover.core.domain.model.LibraryGridLayout
import nl.rhaydus.softcover.core.domain.model.LibrarySortMode
import nl.rhaydus.softcover.core.domain.model.LibrarySortSettings
import nl.rhaydus.softcover.core.domain.model.ProgressUnit
import nl.rhaydus.softcover.core.domain.model.SortDirection
import nl.rhaydus.softcover.core.domain.model.ThemeConfiguration
import nl.rhaydus.softcover.core.domain.model.ThemeMode
import nl.rhaydus.softcover.core.domain.model.UiScale
import nl.rhaydus.softcover.core.preferences.data.datasource.SettingsLocalDataSource
import nl.rhaydus.softcover.core.preferences.data.datasource.SettingsRemoteDataSource
import nl.rhaydus.softcover.core.preferences.domain.repository.SettingsRepository

internal class SettingsRepositoryImpl(
    private val settingsLocalDataSource: SettingsLocalDataSource,
    private val settingsRemoteDataSource: SettingsRemoteDataSource,
) : SettingsRepository {
    override val dateStyle: Flow<DateStyle> = settingsLocalDataSource.dateStyle

    override val libraryGridLayout: Flow<LibraryGridLayout> = settingsLocalDataSource.libraryGridLayout

    override suspend fun setDateStyle(style: DateStyle) {
        settingsLocalDataSource.setDateStyle(style = style)
    }

    override suspend fun setLibraryGridLayout(layout: LibraryGridLayout) {
        settingsLocalDataSource.setLibraryGridLayout(layout = layout)
    }

    override val librarySortSettingsByTab: Flow<Map<String, LibrarySortSettings>> =
        settingsLocalDataSource.librarySortSettingsByTab

    override suspend fun setLibrarySortForTab(
        tabId: String,
        mode: LibrarySortMode,
        direction: SortDirection,
    ) {
        settingsLocalDataSource.setLibrarySortForTab(
            tabId = tabId,
            mode = mode,
            direction = direction,
        )
    }

    override val dismissedPlanTodayByBook: Flow<Map<Int, String>> =
        settingsLocalDataSource.dismissedPlanTodayByBook

    override suspend fun setPlanTodayDismissed(
        bookId: Int,
        isoDate: String,
    ) {
        settingsLocalDataSource.setPlanTodayDismissed(
            bookId = bookId,
            isoDate = isoDate,
        )
    }

    override suspend fun updateApiKey(key: String) {
        settingsLocalDataSource.updateApiKey(key = key)
    }

    override fun getUserId(): Flow<Int> {
        return settingsLocalDataSource.getUserId()
    }

    override fun getThemeConfig(): Flow<ThemeConfiguration> {
        return settingsLocalDataSource.getThemeConfig()
    }

    override suspend fun updateUserId(id: Int) {
        settingsLocalDataSource.updateUserId(id = id)
    }

    override suspend fun setBottomBarStyle(style: BottomBarStyle) {
        settingsLocalDataSource.setBottomBarStyle(style = style)
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        settingsLocalDataSource.setThemeMode(mode = mode)
    }

    override suspend fun setColorPalette(palette: ColorPalette) {
        settingsLocalDataSource.setColorPalette(palette = palette)
    }

    override suspend fun setDynamicColorEnabled(enabled: Boolean) {
        settingsLocalDataSource.setDynamicColorEnabled(enabled = enabled)
    }

    override suspend fun getUserIdFromBackend(): Int {
        return settingsRemoteDataSource.getUserIdFromBackend()
    }

    override val enabledStatusCodes: Flow<Set<Int>> = settingsLocalDataSource.enabledStatusCodes

    override val enabledListIds: Flow<Set<Int>> = settingsLocalDataSource.enabledListIds

    override val listDefaultsSeeded: Flow<Boolean> = settingsLocalDataSource.listDefaultsSeeded

    override val readThroughsBackfilled: Flow<Boolean> = settingsLocalDataSource.readThroughsBackfilled

    override suspend fun markReadThroughsBackfilled() {
        settingsLocalDataSource.markReadThroughsBackfilled()
    }

    override val authorDemographicsBackfilled: Flow<Boolean> = settingsLocalDataSource.authorDemographicsBackfilled

    override suspend fun markAuthorDemographicsBackfilled() {
        settingsLocalDataSource.markAuthorDemographicsBackfilled()
    }

    override val authorRolesBackfilled: Flow<Boolean> = settingsLocalDataSource.authorRolesBackfilled

    override suspend fun markAuthorRolesBackfilled() {
        settingsLocalDataSource.markAuthorRolesBackfilled()
    }

    override val readDatesBackfilled: Flow<Boolean> = settingsLocalDataSource.readDatesBackfilled

    override suspend fun markReadDatesBackfilled() {
        settingsLocalDataSource.markReadDatesBackfilled()
    }

    override val quotesSynced: Flow<Boolean> = settingsLocalDataSource.quotesSynced

    override suspend fun markQuotesSynced() {
        settingsLocalDataSource.markQuotesSynced()
    }

    override suspend fun seedEnabledListIds(ids: Set<Int>) {
        settingsLocalDataSource.seedEnabledListIds(ids = ids)
    }

    override suspend fun resetLibraryVisibilityPreferences() {
        settingsLocalDataSource.resetLibraryVisibilityPreferences()
    }

    override suspend fun resetAllSettings() {
        settingsLocalDataSource.resetAllSettings()
    }

    override suspend fun setEnabledStatusCodes(codes: Set<Int>) {
        settingsLocalDataSource.setEnabledStatusCodes(codes = codes)
    }

    override suspend fun setEnabledListIds(ids: Set<Int>) {
        settingsLocalDataSource.setEnabledListIds(ids = ids)
    }

    override val libraryTabOrder: Flow<List<String>> = settingsLocalDataSource.libraryTabOrder

    override suspend fun setLibraryTabOrder(order: List<String>) {
        settingsLocalDataSource.setLibraryTabOrder(order = order)
    }

    override val desktopWindowState: Flow<DesktopWindowState> =
        settingsLocalDataSource.desktopWindowState

    override suspend fun setDesktopWindowState(state: DesktopWindowState) {
        settingsLocalDataSource.setDesktopWindowState(state = state)
    }

    override val readingStreakEnabled: Flow<Boolean> = settingsLocalDataSource.readingStreakEnabled

    override suspend fun setReadingStreakEnabled(enabled: Boolean) {
        settingsLocalDataSource.setReadingStreakEnabled(enabled = enabled)
    }

    override val shelfSwipeEnabled: Flow<Boolean> = settingsLocalDataSource.shelfSwipeEnabled

    override suspend fun setShelfSwipeEnabled(enabled: Boolean) {
        settingsLocalDataSource.setShelfSwipeEnabled(enabled = enabled)
    }

    override val hideBooksWithoutDetail: Flow<Boolean> = settingsLocalDataSource.hideBooksWithoutDetail

    override suspend fun setHideBooksWithoutDetail(enabled: Boolean) {
        settingsLocalDataSource.setHideBooksWithoutDetail(enabled = enabled)
    }

    override val uiScale: Flow<UiScale> = settingsLocalDataSource.uiScale

    override suspend fun setUiScale(scale: UiScale) {
        settingsLocalDataSource.setUiScale(scale = scale)
    }

    override val lastUsedProgressUnit: Flow<ProgressUnit> = settingsLocalDataSource.lastUsedProgressUnit

    override suspend fun setLastUsedProgressUnit(unit: ProgressUnit) {
        settingsLocalDataSource.setLastUsedProgressUnit(unit = unit)
    }

    override val becauseYouReadGenre: Flow<String?> = settingsLocalDataSource.becauseYouReadGenre

    override suspend fun setBecauseYouReadGenre(genre: String?) {
        settingsLocalDataSource.setBecauseYouReadGenre(genre = genre)
    }

    override val usualCurrencyCode: Flow<String?> = settingsLocalDataSource.usualCurrencyCode

    override suspend fun setUsualCurrencyCode(code: String?) {
        settingsLocalDataSource.setUsualCurrencyCode(code = code)
    }

    override val askForMoodAfterProgress: Flow<Boolean> = settingsLocalDataSource.askForMoodAfterProgress

    override suspend fun setAskForMoodAfterProgress(enabled: Boolean) {
        settingsLocalDataSource.setAskForMoodAfterProgress(enabled = enabled)
    }

    override val confirmFinishedBooks: Flow<Boolean> = settingsLocalDataSource.confirmFinishedBooks

    override suspend fun setConfirmFinishedBooks(enabled: Boolean) {
        settingsLocalDataSource.setConfirmFinishedBooks(enabled = enabled)
    }

    override val keepDiagnosticLog: Flow<Boolean> = settingsLocalDataSource.keepDiagnosticLog

    override suspend fun setKeepDiagnosticLog(enabled: Boolean) {
        settingsLocalDataSource.setKeepDiagnosticLog(enabled = enabled)
    }
}

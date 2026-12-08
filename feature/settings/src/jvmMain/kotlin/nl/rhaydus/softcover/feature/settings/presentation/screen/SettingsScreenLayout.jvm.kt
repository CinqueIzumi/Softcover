package nl.rhaydus.softcover.feature.settings.presentation.screen

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.rhaydus.designsystem.layout.cappedContentWidth
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.divider.VerticalDivider
import nl.rhaydus.softcover.core.component.header.PageMasthead
import nl.rhaydus.softcover.core.component.layout.DesktopScrollPage
import nl.rhaydus.softcover.core.presentation.util.TabReselectScrollToTopEffect
import nl.rhaydus.softcover.feature.settings.presentation.action.CurrencySettingsAction
import nl.rhaydus.softcover.feature.settings.presentation.action.DocumentPageAction
import nl.rhaydus.softcover.feature.settings.presentation.action.LibraryVisibilityAction
import nl.rhaydus.softcover.feature.settings.presentation.action.OnSaveLibraryVisibilityAction
import nl.rhaydus.softcover.feature.settings.presentation.action.OnSettingsCategorySelectedAction
import nl.rhaydus.softcover.feature.settings.presentation.action.SettingsAction
import nl.rhaydus.softcover.feature.settings.presentation.screen.section.AboutPane
import nl.rhaydus.softcover.feature.settings.presentation.screen.section.DiagnosticLogSection
import nl.rhaydus.softcover.feature.settings.presentation.screen.section.LibraryVisibilitySaveBar
import nl.rhaydus.softcover.feature.settings.presentation.screen.section.SettingsCategorySidebar
import nl.rhaydus.softcover.feature.settings.presentation.state.CurrencySettingsUiState
import nl.rhaydus.softcover.feature.settings.presentation.state.DocumentPageUiState
import nl.rhaydus.softcover.feature.settings.presentation.state.LibraryVisibilitySettingsUiState
import nl.rhaydus.softcover.feature.settings.presentation.state.SettingsScreenUiState

internal actual val settingsUsesMasterDetail: Boolean = true

/**
 * Desktop Settings: a category source list beside a detail pane that swaps categories inline. Only
 * Profile, People and Hidden suggestions push a screen; the other `navigateTo*`
 * callbacks are unused here.
 */
@Composable
internal actual fun SettingsScreenLayout(
    state: SettingsScreenUiState,
    settingsRunAction: (SettingsAction) -> Unit,
    navigateToProfile: () -> Unit,
    navigateToAppearanceSettings: () -> Unit,
    navigateToLibraryVisibility: () -> Unit,
    navigateToPeople: () -> Unit,
    navigateToCurrency: () -> Unit,
    navigateToWidgets: () -> Unit,
    navigateToHiddenSuggestions: () -> Unit,
    navigateToReadingSettings: () -> Unit,
    navigateToAbout: () -> Unit,
    navigateToWhatsNew: () -> Unit,
    navigateToRoadmap: () -> Unit,
    libraryVisibilityState: LibraryVisibilitySettingsUiState,
    libraryVisibilityRunAction: (LibraryVisibilityAction) -> Unit,
    currencyState: CurrencySettingsUiState,
    currencyRunAction: (CurrencySettingsAction) -> Unit,
    roadmapState: DocumentPageUiState?,
    roadmapRunAction: ((DocumentPageAction) -> Unit)?,
    whatsNewState: DocumentPageUiState?,
    whatsNewRunAction: ((DocumentPageAction) -> Unit)?,
    onCreateListClick: () -> Unit,
    onStartAppUpdate: () -> Unit,
    openUrl: (String) -> Unit,
    debugSection: @Composable () -> Unit,
) {
    val selected = state.selectedCategory

    // Fresh per category, as the pages' own state was before it was hoisted for the reselect effect.
    val pageScrollState = remember(selected) { ScrollState(initial = 0) }

    TabReselectScrollToTopEffect(
        tab = SettingsTab,
        state = pageScrollState,
    )

    Row(modifier = Modifier.fillMaxSize()) {
        SettingsCategorySidebar(
            state = state,
            runAction = settingsRunAction,
            onProfileClick = navigateToProfile,
            onHiddenSuggestionsClick = navigateToHiddenSuggestions,
            onPeopleClick = navigateToPeople,
            modifier = Modifier
                .width(240.dp)
                .fillMaxHeight(),
        )

        VerticalDivider()

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            when (selected) {
                SettingsCategory.APPEARANCE -> DesktopScrollPage(
                    scrollState = pageScrollState,
                    masthead = { PageMasthead(model = state.appearancePaneMasthead) },
                ) {
                    AppearanceSettingsContent(
                        state = state,
                        runAction = settingsRunAction,
                        showUiScaleControl = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                SettingsCategory.LIBRARY_TABS -> DesktopScrollPage(
                    scrollState = pageScrollState,
                    bottomBar = {
                        LibraryVisibilitySaveBar(
                            isDirty = libraryVisibilityState.isDirty,
                            isSaving = libraryVisibilityState.isSaving,
                            onSave = { libraryVisibilityRunAction(OnSaveLibraryVisibilityAction()) },
                        )
                    },
                ) {
                    LibraryVisibilityContent(
                        state = libraryVisibilityState,
                        runAction = libraryVisibilityRunAction,
                        onCreateListClick = onCreateListClick,
                    )
                }

                SettingsCategory.CURRENCY -> CurrencySettingsContent(
                    state = currencyState,
                    runAction = currencyRunAction,
                    modifier = Modifier
                        .fillMaxSize()
                        .cappedContentWidth()
                        .padding(horizontal = Spacing.gutter),
                )

                SettingsCategory.READING -> DesktopScrollPage(
                    scrollState = pageScrollState,
                    masthead = { PageMasthead(model = state.readingPaneMasthead) },
                ) {
                    ReadingSettingsContent(
                        state = state,
                        runAction = settingsRunAction,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                SettingsCategory.ABOUT -> DesktopScrollPage(
                    scrollState = pageScrollState,
                    masthead = { PageMasthead(model = state.aboutPaneMasthead) },
                ) {
                    AboutContent(
                        versionLabel = state.versionLabel,
                        creditsHeader = state.aboutCreditsHeader,
                        sourceHeader = state.aboutSourceHeader,
                        contactHeader = state.aboutContactHeader,
                        openUrl = openUrl,
                        onWhatsNewClick = {
                            settingsRunAction(OnSettingsCategorySelectedAction(category = SettingsCategory.WHATS_NEW))
                        },
                        onRoadmapClick = {
                            settingsRunAction(OnSettingsCategorySelectedAction(category = SettingsCategory.ROADMAP))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(Spacing.section))

                    DiagnosticLogSection(
                        state = state,
                        runAction = settingsRunAction,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    AboutPane(
                        appUpdateCallout = state.appUpdateCallout,
                        onStartAppUpdate = onStartAppUpdate,
                        debugSection = debugSection,
                    )
                }

                SettingsCategory.WHATS_NEW -> if (whatsNewState != null && whatsNewRunAction != null) {
                    DesktopScrollPage(
                        scrollState = pageScrollState,
                        masthead = { PageMasthead(model = whatsNewState.masthead) },
                    ) {
                        DocumentPageContent(
                            state = whatsNewState,
                            runAction = whatsNewRunAction,
                            openUrl = openUrl,
                        )
                    }
                }

                SettingsCategory.ROADMAP -> if (roadmapState != null && roadmapRunAction != null) {
                    DesktopScrollPage(
                        scrollState = pageScrollState,
                        masthead = { PageMasthead(model = roadmapState.masthead) },
                    ) {
                        DocumentPageContent(
                            state = roadmapState,
                            runAction = roadmapRunAction,
                            openUrl = openUrl,
                        )
                    }
                }
            }
        }
    }
}

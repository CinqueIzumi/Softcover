package nl.rhaydus.softcover.feature.settings.presentation.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import nl.rhaydus.designsystem.layout.cappedContentWidth
import nl.rhaydus.designsystem.layout.rememberBottomBarPadding
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.designsystem.theme.StandardPreview
import nl.rhaydus.softcover.core.component.callout.Callout
import nl.rhaydus.softcover.core.component.header.PageMasthead
import nl.rhaydus.softcover.core.component.header.SectionHeader
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.core.designsystem.presentation.theme.SoftcoverTheme
import nl.rhaydus.softcover.core.domain.model.AppUpdateState
import nl.rhaydus.softcover.core.presentation.util.TabReselectScrollToTopEffect
import nl.rhaydus.softcover.feature.settings.presentation.action.CurrencySettingsAction
import nl.rhaydus.softcover.feature.settings.presentation.action.DocumentPageAction
import nl.rhaydus.softcover.feature.settings.presentation.action.LibraryVisibilityAction
import nl.rhaydus.softcover.feature.settings.presentation.action.SettingsAction
import nl.rhaydus.softcover.feature.settings.presentation.mapper.appUpdateCalloutFor
import nl.rhaydus.softcover.feature.settings.presentation.screen.section.DiagnosticLogSection
import nl.rhaydus.softcover.feature.settings.presentation.screen.section.SettingsMenuRow
import nl.rhaydus.softcover.feature.settings.presentation.screen.section.SettingsMenuRowTarget
import nl.rhaydus.softcover.feature.settings.presentation.screen.section.SettingsRowGroup
import nl.rhaydus.softcover.feature.settings.presentation.state.CurrencySettingsUiState
import nl.rhaydus.softcover.feature.settings.presentation.state.DocumentPageUiState
import nl.rhaydus.softcover.feature.settings.presentation.state.LibraryVisibilitySettingsUiState
import nl.rhaydus.softcover.feature.settings.presentation.state.SettingsScreenUiState

/**
 * Mobile keeps the master–detail off; each category is pushed as its own screen.
 */
internal actual val settingsUsesMasterDetail: Boolean = false

/**
 * The mobile Settings menu pushes its sub-pages, so the desktop-only master–detail parameters
 * ([settingsRunAction], [libraryVisibilityState], [libraryVisibilityRunAction], [currencyState], [currencyRunAction], [roadmapState],
 * [roadmapRunAction], [whatsNewState], [whatsNewRunAction],
 * [onCreateListClick], [openUrl]) are unused here — the toggles live on the pushed
 * [AppearanceSettingsScreen] / [ReadingSettingsScreen] / [LibraryVisibilitySettingsScreen] / [AboutScreen] / [DocumentPageScreen], each
 * with its own model (and, for About and Roadmap, their own `LocalUriHandler`). [state] now carries only
 * this menu's own page masthead — the app version moved off this list and onto [AboutScreen], its sole
 * home now, to avoid showing the version in two places. [navigateToRoadmap]
 * *is* used — this menu's own direct "Roadmap" shortcut, alongside the desktop sidebar's equivalent row
 * (`section/SettingsCategorySidebar.kt`'s `SettingsCategorySidebar`) — even though the same screen is also
 * reachable a second way, via the row [AboutContent] renders once you're already on About.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    val bottomBarPadding = rememberBottomBarPadding()
    val scrollState = rememberScrollState()

    TabReselectScrollToTopEffect(
        tab = SettingsTab,
        state = scrollState,
    )

    Scaffold(
        modifier = Modifier.testTag(SettingsTestTags.SETTINGS_SCREEN),
        contentWindowInsets = WindowInsets.statusBars,
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .imePadding()
                .cappedContentWidth()
                .padding(horizontal = Spacing.gutter),
        ) {
            Spacer(modifier = Modifier.height(Spacing.xs))

            PageMasthead(model = state.settingsPageMasthead)

            Spacer(modifier = Modifier.height(Spacing.xxxl))

            state.appUpdateCallout?.let { appUpdateCallout ->
                Callout(
                    model = appUpdateCallout,
                    onEvent = { event ->
                        handleAppUpdateCalloutEvent(
                            event = event,
                            onStartAppUpdate = onStartAppUpdate,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(Spacing.section))
            }

            SectionHeader(model = state.settingsMenuAccountHeader)

            Spacer(modifier = Modifier.height(Spacing.md))

            SettingsRowGroup {
                DividedRow {
                    SettingsMenuRow(
                        title = "Your profile",
                        gloss = "Your shelves, stats and reading year",
                        icon = SoftcoverIcon.Account,
                        target = SettingsMenuRowTarget.SubPage(onClick = navigateToProfile),
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.section))

            SectionHeader(model = state.settingsMenuPersonalisationHeader)

            Spacer(modifier = Modifier.height(Spacing.md))

            SettingsRowGroup {
                DividedRow {
                    SettingsMenuRow(
                        title = "Appearance",
                        gloss = "Theme, accent and text size",
                        icon = SoftcoverIcon.Palette,
                        target = SettingsMenuRowTarget.SubPage(onClick = navigateToAppearanceSettings),
                    )
                }

                DividedRow {
                    SettingsMenuRow(
                        title = "Library tabs",
                        gloss = "Which shelves show, and their order",
                        icon = SoftcoverIcon.Shelf,
                        target = SettingsMenuRowTarget.SubPage(onClick = navigateToLibraryVisibility),
                    )
                }

                if (state.widgetsSupported) {
                    DividedRow {
                        SettingsMenuRow(
                            title = "Widgets",
                            gloss = "Your shelves, on your home screen",
                            icon = SoftcoverIcon.ViewLayout,
                            target = SettingsMenuRowTarget.SubPage(onClick = navigateToWidgets),
                        )
                    }
                }

                DividedRow {
                    SettingsMenuRow(
                        title = "Hidden suggestions",
                        gloss = "Books you've asked us to stop recommending",
                        icon = SoftcoverIcon.FilterList,
                        target = SettingsMenuRowTarget.SubPage(onClick = navigateToHiddenSuggestions),
                    )
                }

                DividedRow {
                    SettingsMenuRow(
                        title = "Reading",
                        gloss = "Progress, moods and finishing a book",
                        icon = SoftcoverIcon.MenuBook,
                        target = SettingsMenuRowTarget.SubPage(onClick = navigateToReadingSettings),
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.section))

            SectionHeader(model = state.settingsMenuPrivateDataHeader)

            Spacer(modifier = Modifier.height(Spacing.md))

            SettingsRowGroup {
                DividedRow {
                    SettingsMenuRow(
                        title = "People",
                        gloss = "Who recommended you books",
                        icon = SoftcoverIcon.Group,
                        target = SettingsMenuRowTarget.SubPage(onClick = navigateToPeople),
                    )
                }

                DividedRow {
                    SettingsMenuRow(
                        title = "Currency",
                        gloss = state.currencyGloss,
                        icon = SoftcoverIcon.Euro,
                        target = SettingsMenuRowTarget.SubPage(onClick = navigateToCurrency),
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.section))

            DiagnosticLogSection(
                state = state,
                runAction = settingsRunAction,
            )

            Spacer(modifier = Modifier.height(Spacing.section))

            SectionHeader(model = state.settingsMenuAboutHeader)

            Spacer(modifier = Modifier.height(Spacing.md))

            SettingsRowGroup {
                DividedRow {
                    SettingsMenuRow(
                        title = "About Softcover",
                        gloss = "Credits, source, and how to reach us",
                        icon = SoftcoverIcon.Info,
                        target = SettingsMenuRowTarget.SubPage(onClick = navigateToAbout),
                    )
                }

                DividedRow {
                    SettingsMenuRow(
                        title = "What's new",
                        gloss = "What changed in each version.",
                        icon = SoftcoverIcon.LibraryBooks,
                        target = SettingsMenuRowTarget.SubPage(onClick = navigateToWhatsNew),
                    )
                }

                DividedRow {
                    SettingsMenuRow(
                        title = "Roadmap",
                        gloss = "What's coming next, in the order it's planned",
                        icon = SoftcoverIcon.Explore,
                        target = SettingsMenuRowTarget.SubPage(onClick = navigateToRoadmap),
                    )
                }
            }

            debugSection()

            Spacer(modifier = Modifier.height(Spacing.section + bottomBarPadding))
        }
    }
}

@StandardPreview
@Composable
private fun SettingsScreenPreview() {
    SoftcoverTheme {
        SettingsScreenLayout(
            state = SettingsScreenUiState(),
            settingsRunAction = {},
            navigateToProfile = {},
            navigateToAppearanceSettings = {},
            navigateToLibraryVisibility = {},
            navigateToPeople = {},
            navigateToCurrency = {},
            navigateToWidgets = {},
            navigateToHiddenSuggestions = {},
            navigateToReadingSettings = {},
            navigateToAbout = {},
            navigateToWhatsNew = {},
            navigateToRoadmap = {},
            libraryVisibilityState = LibraryVisibilitySettingsUiState(),
            libraryVisibilityRunAction = {},
            currencyState = CurrencySettingsUiState(),
            currencyRunAction = {},
            roadmapState = null,
            roadmapRunAction = null,
            whatsNewState = null,
            whatsNewRunAction = null,
            onCreateListClick = {},
            onStartAppUpdate = {},
            openUrl = {},
            debugSection = {},
        )
    }
}

@StandardPreview
@Composable
private fun SettingsScreenUpdateAvailablePreview() {
    SoftcoverTheme {
        SettingsScreenLayout(
            state = SettingsScreenUiState(appUpdateCallout = appUpdateCalloutFor(state = AppUpdateState.Available)),
            settingsRunAction = {},
            navigateToProfile = {},
            navigateToAppearanceSettings = {},
            navigateToLibraryVisibility = {},
            navigateToPeople = {},
            navigateToCurrency = {},
            navigateToWidgets = {},
            navigateToHiddenSuggestions = {},
            navigateToReadingSettings = {},
            navigateToAbout = {},
            navigateToWhatsNew = {},
            navigateToRoadmap = {},
            libraryVisibilityState = LibraryVisibilitySettingsUiState(),
            libraryVisibilityRunAction = {},
            currencyState = CurrencySettingsUiState(),
            currencyRunAction = {},
            roadmapState = null,
            roadmapRunAction = null,
            whatsNewState = null,
            whatsNewRunAction = null,
            onCreateListClick = {},
            onStartAppUpdate = {},
            openUrl = {},
            debugSection = {},
        )
    }
}

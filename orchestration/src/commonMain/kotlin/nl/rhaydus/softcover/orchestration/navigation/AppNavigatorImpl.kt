package nl.rhaydus.softcover.orchestration.navigation

import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.tab.Tab
import nl.rhaydus.softcover.core.presentation.navigation.AppNavigator
import nl.rhaydus.softcover.core.presentation.navigation.ScreenDestination
import nl.rhaydus.softcover.core.presentation.navigation.TabDestination
import nl.rhaydus.softcover.feature.book_detail.presentation.screen.BookDetailScreen
import nl.rhaydus.softcover.feature.explore.presentation.screen.ExploreTab
import nl.rhaydus.softcover.feature.explore.presentation.screen.HiddenSuggestionsScreen
import nl.rhaydus.softcover.feature.library.presentation.screen.LibraryTab
import nl.rhaydus.softcover.feature.profile.presentation.screen.PeopleScreen
import nl.rhaydus.softcover.feature.profile.presentation.screen.ProfileScreen
import nl.rhaydus.softcover.feature.reading.presentation.screen.ReadingTab
import nl.rhaydus.softcover.feature.scan.presentation.screen.BarcodeScannerScreen
import nl.rhaydus.softcover.feature.session.presentation.screen.FocusModeScreen
import nl.rhaydus.softcover.feature.settings.presentation.screen.LibraryVisibilitySettingsScreen
import nl.rhaydus.softcover.feature.settings.presentation.screen.SettingsTab

/**
 * Orchestration-tier resolution of [AppNavigator]. This is the single place that depends on every
 * feature's `Screen`/`Tab`, so the feature graph below it stays acyclic.
 */
internal class AppNavigatorImpl : AppNavigator {
    override fun screen(destination: ScreenDestination): Screen = when (destination) {
        is ScreenDestination.BookDetail -> BookDetailScreen(
            id = destination.id,
            initialCover = destination.initialCover,
            transitionSurface = destination.transitionSurface,
            showVerdictSheet = destination.showVerdictSheet,
        )

        is ScreenDestination.BarcodeScanner -> BarcodeScannerScreen(
            startInManualEntry = destination.startInManualEntry,
            prefilledIsbn = destination.prefilledIsbn,
            onResolved = destination.onResolved,
        )

        ScreenDestination.LibraryVisibilitySettings -> LibraryVisibilitySettingsScreen()

        ScreenDestination.FocusMode -> FocusModeScreen

        ScreenDestination.Profile -> ProfileScreen()

        ScreenDestination.HiddenSuggestions -> HiddenSuggestionsScreen()

        ScreenDestination.People -> PeopleScreen()
    }

    override fun tab(destination: TabDestination): Tab = when (destination) {
        TabDestination.READING -> ReadingTab
        TabDestination.LIBRARY -> LibraryTab
        TabDestination.EXPLORE -> ExploreTab
        TabDestination.SETTINGS -> SettingsTab
    }
}
